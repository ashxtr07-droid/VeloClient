package dev.velo.mc;

import dev.velo.core.Feature;
import dev.velo.core.Feature.Category;
import dev.velo.core.Feature.Kind;
import dev.velo.core.Registry;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Second feature pack: extra information, overlays, vanilla HUD hiding, presets. */
final class Extras {
    private static final String[] NONE = new String[0];
    private final Registry reg;
    private final Features f;
    private final Minecraft mc = Minecraft.getInstance();

    private Extras(Registry reg, Features f) { this.reg = reg; this.f = f; }

    static void register(Registry reg, Features f) {
        Extras e = new Extras(reg, f);
        e.info();
        e.overlays();
        e.hiders();
        e.settings();
        e.actions();
        reg.add(new Feature("noparticles", "No Particles", "Stops new particles from appearing.", Category.PERFORMANCE, Kind.TOGGLE));
        Widgets.register(reg);
        reg.add(new Feature("motionblur", "Motion Blur", "Smooths camera movement. Right-click to set strength. Costs some FPS.", Category.VISUALS, Kind.TOGGLE));
    }

    private int count(Predicate<ItemStack> test) {
        int n = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (test.test(inv.getItem(i))) n += inv.getItem(i).getCount();
        return n;
    }
    private void stock(String id, String name, String desc, String label, Item icon, Predicate<ItemStack> test) {
        f.info(id, name, desc, Category.PVP, () -> Features.one(label + ": " + count(test)));
        ItemStack shown = new ItemStack(icon);
        Visuals.ICONS.put(id, () -> shown);
    }

    private void info() {
        Category P = Category.PVP, G = Category.GAMEPLAY, U = Category.UTILITIES;
        stock("foodcount", "Food Count", "All edible items carried.", "Food", Items.COOKED_BEEF, s -> !s.isEmpty() && s.has(DataComponents.FOOD));
        stock("potions", "Potion Count", "Drinkable and throwable potions carried.", "Potions", Items.POTION, s -> s.is(Items.POTION) || s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION));
        stock("webs", "Cobweb Count", "Cobwebs carried.", "Webs", Items.COBWEB, s -> s.is(Items.COBWEB));
        stock("xpbottles", "XP Bottle Count", "Bottles o' Enchanting carried.", "XP bottles", Items.EXPERIENCE_BOTTLE, s -> s.is(Items.EXPERIENCE_BOTTLE));
        stock("waterbuckets", "Water Bucket Count", "Water buckets ready for clutches.", "Water", Items.WATER_BUCKET, s -> s.is(Items.WATER_BUCKET));
        stock("shields", "Shield Count", "Shields carried.", "Shields", Items.SHIELD, s -> s.is(Items.SHIELD));

        f.info("cooldown", "Attack Cooldown", "Charge of your next melee hit.", P, () -> {
            float c = mc.player.getAttackStrengthScale(0);
            return c >= 1 ? Features.one("Attack: ready") : Features.one("Attack: " + Math.round(c * 100) + "%");
        });
        f.bar("cooldown", () -> mc.player.getAttackStrengthScale(0));
        f.info("blocking", "Shield Status", "Shows while you are blocking.", P, () -> mc.player.isBlocking() ? Features.one("Blocking") : NONE);
        f.info("itemcooldown", "Item Cooldown", "Shows when the held item is cooling down.", P, () ->
                mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem()) ? Features.one("Item on cooldown") : NONE);
        f.info("lastdamage", "Last Damage Taken", "Size of your most recent hit.", P, () ->
                f.lastDamage <= 0 ? NONE : Features.one(Features.fmt("Last hit: -%.1f HP", f.lastDamage)));
        f.info("enchants", "Held Enchantments", "Enchantments on the held item.", P, () ->
                mc.player.getMainHandItem().getEnchantments().entrySet().stream()
                        .map(e -> Enchantment.getFullname(e.getKey(), e.getIntValue()).getString()).sorted().toArray(String[]::new));
        f.info("falldamage", "Fall Damage Estimate", "Rough damage if you land now, before armor and effects.", G, () -> {
            int d = (int) Math.ceil(mc.player.fallDistance - 3);
            return d > 0 && !mc.player.isFallFlying() ? Features.one("Fall damage: about " + d) : NONE;
        });
        f.info("flight", "Elytra Flight Data", "Pitch and glide ratio while gliding.", G, () -> !mc.player.isFallFlying() ? NONE : new String[] {
                Features.fmt("Pitch: %.0f", mc.player.getXRot()),
                f.vSpeed < -.1 ? Features.fmt("Glide: %.1f : 1", f.speed / -f.vSpeed) : "Glide: climbing"});
        f.info("elytra", "Elytra Durability", "Remaining elytra uses.", G, () -> {
            ItemStack s = mc.player.getItemBySlot(EquipmentSlot.CHEST);
            return s.is(Items.ELYTRA) ? Features.one("Elytra: " + (s.getMaxDamage() - s.getDamageValue())) : NONE;
        });
        Visuals.ICONS.put("elytra", () -> new ItemStack(Items.ELYTRA));
        f.info("avgspeed", "Average Speed", "Mean speed over the session.", G, () -> {
            double s = (System.currentTimeMillis() - f.sessionStart) / 1000.0;
            return Features.one(Features.fmt("Average: %.2f m/s", f.travelled / Math.max(1, s)));
        });
        f.info("guide", "Waypoint Arrow", "Which way to turn toward your waypoint.", G, () -> {
            if (f.waypoint == null || !f.waypointDim.equals(f.dim())) return NONE;
            Vec3 p = mc.player.position();
            double want = Math.toDegrees(Math.atan2(-(f.waypoint.x - p.x), f.waypoint.z - p.z));
            double turn = ((want - mc.player.getYRot()) % 360 + 540) % 360 - 180;
            String arrow = Math.abs(turn) < 15 ? "\u2191 ahead" : Math.abs(turn) > 150 ? "\u2193 behind" : turn > 0 ? "\u2192 right" : "\u2190 left";
            return Features.one("Waypoint " + arrow);
        });
        f.info("eta", "Waypoint ETA", "Travel time to the waypoint at your current speed.", G, () -> {
            if (f.waypoint == null || !f.waypointDim.equals(f.dim()) || f.speed < .5) return NONE;
            return Features.one(Features.fmt("ETA: %.0fs", mc.player.position().distanceTo(f.waypoint) / f.speed));
        });
        f.info("weather", "Weather", "Clear, rain or thunder.", G, () ->
                Features.one("Weather: " + (mc.level.isThundering() ? "thunder" : mc.level.isRaining() ? "rain" : "clear")));
        f.info("reachlook", "Look Distance", "Distance to the block you are looking at.", G, () ->
                mc.hitResult instanceof BlockHitResult b && b.getType() != HitResult.Type.MISS
                        ? Features.one(Features.fmt("Looking: %.1f m", mc.player.getEyePosition().distanceTo(b.getLocation()))) : NONE);
        f.info("afk", "Idle Timer", "Time since you last moved.", U, () -> {
            long s = (System.currentTimeMillis() - f.movedAt) / 1000;
            return s < 10 ? NONE : Features.one(Features.fmt("Idle: %d:%02d", s / 60, s % 60));
        });

        f.info("invpreview", "Inventory Preview", "Your main inventory, always visible.", U, () -> Features.one("Inventory"));
        Visuals.PANELS.put("invpreview", new Visuals.Panel(() -> 166, () -> 58, true, g -> {
            for (int i = 0; i < 27; i++) {
                ItemStack s = mc.player.getInventory().getItem(i + 9);
                int x = 3 + i % 9 * 18, y = 3 + i / 9 * 18;
                g.fill(x, y, x + 16, y + 16, 0x30FFFFFF);
                g.item(s, x, y);
                g.itemDecorations(mc.font, s, x, y);
            }
        }));
        f.info("armorpanel", "Armor Overview", "Armor and hands as icons with durability.", P, () -> Features.one("Armor"));
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
        Visuals.PANELS.put("armorpanel", new Visuals.Panel(() -> 112, () -> 22, true, g -> {
            for (int i = 0; i < slots.length; i++) {
                ItemStack s = mc.player.getItemBySlot(slots[i]);
                g.item(s, 3 + i * 18, 3);
                g.itemDecorations(mc.font, s, 3 + i * 18, 3);
            }
        }));
    }

    // ---- Overlays ----
    private void overlay(String id, String name, String desc, Category c, Consumer<GuiGraphicsExtractor> draw) {
        reg.add(new Feature(id, name, desc, c, Kind.TOGGLE));
        Visuals.OVERLAYS.put(id, draw);
    }
    private static int accent() { return Theme.current().accent(); }
    private static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) { g.fill(x, y, x + w, y + h, c); }

    private void overlays() {
        Category V = Category.VISUALS, P = Category.PVP, A = Category.ACCESSIBILITY;
        overlay("xhairdot", "Dot Crosshair", "Adds a small accent dot at the centre.", V, g ->
                rect(g, g.guiWidth() / 2 - 1, g.guiHeight() / 2 - 1, 2, 2, accent()));
        overlay("xhairplus", "Gap Crosshair", "Four short lines around the centre.", V, g -> {
            int x = g.guiWidth() / 2, y = g.guiHeight() / 2, c = accent();
            rect(g, x - 7, y, 4, 1, c); rect(g, x + 4, y, 4, 1, c); rect(g, x, y - 7, 1, 4, c); rect(g, x, y + 4, 1, 4, c);
        });
        overlay("xhairbox", "Corner Crosshair", "Frost corner brackets around the centre.", V, g -> {
            int x = g.guiWidth() / 2, y = g.guiHeight() / 2, c = accent();
            for (int sx : new int[] {-1, 1}) for (int sy : new int[] {-1, 1}) {
                rect(g, x + sx * 6 - (sx > 0 ? 2 : 0), y + sy * 6, 3, 1, c);
                rect(g, x + sx * 6, y + sy * 6 - (sy > 0 ? 2 : 0), 1, 3, c);
            }
        });
        overlay("cooldownbar", "Cooldown Bar", "Attack charge bar under the crosshair.", P, g -> {
            float v = mc.player.getAttackStrengthScale(0);
            if (v >= 1) return;
            int x = g.guiWidth() / 2 - 10, y = g.guiHeight() / 2 + 12;
            rect(g, x, y, 20, 2, 0x80000000);
            rect(g, x, y, Math.round(20 * v), 2, accent());
        });
        overlay("targetbar", "Target Health Bar", "Health bar of the mob or player you look at.", P, g -> {
            if (!(mc.hitResult instanceof EntityHitResult e) || !(e.getEntity() instanceof LivingEntity le)) return;
            float v = Math.max(0, Math.min(1, le.getHealth() / le.getMaxHealth()));
            int x = g.guiWidth() / 2 - 30, y = g.guiHeight() / 2 - 20;
            rect(g, x - 1, y - 1, 62, 5, 0xA0000000);
            rect(g, x, y, Math.round(60 * v), 3, v > .5f ? 0xFF6EE7A0 : v > .25f ? 0xFFFFD166 : 0xFFFF6B6B);
        });
        overlay("lowhpedge", "Low Health Edge", "Red screen edges below 4 hearts.", A, g -> {
            if (mc.player.getHealth() <= 8) edges(g, 0x90FF3040);
        });
        overlay("hurtedge", "Damage Flash Edge", "Brief screen-edge cue when you take damage.", A, g -> {
            if (System.currentTimeMillis() - f.hurtAt < 250) edges(g, 0x70FFFFFF);
        });
        overlay("centerlines", "Centre Guides", "Faint lines through the screen centre.", V, g -> {
            rect(g, g.guiWidth() / 2, 0, 1, g.guiHeight(), 0x30FFFFFF);
            rect(g, 0, g.guiHeight() / 2, g.guiWidth(), 1, 0x30FFFFFF);
        });
        overlay("thirds", "Photo Grid", "Rule-of-thirds grid for composing screenshots.", V, g -> {
            for (int i = 1; i < 3; i++) {
                rect(g, g.guiWidth() * i / 3, 0, 1, g.guiHeight(), 0x40FFFFFF);
                rect(g, 0, g.guiHeight() * i / 3, g.guiWidth(), 1, 0x40FFFFFF);
            }
        });
        overlay("cinema", "Cinematic Bars", "Letterbox bars for recordings.", V, g -> {
            int h = g.guiHeight() / 10;
            rect(g, 0, 0, g.guiWidth(), h, 0xFF000000);
            rect(g, 0, g.guiHeight() - h, g.guiWidth(), h, 0xFF000000);
        });
        overlay("dimmer", "Screen Dimmer", "Darkens the view for late-night play.", A, g ->
                rect(g, 0, 0, g.guiWidth(), g.guiHeight(), 0x40000000));
    }
    private static void edges(GuiGraphicsExtractor g, int color) {
        int w = g.guiWidth(), h = g.guiHeight(), clear = color & 0xFFFFFF;
        g.fillGradient(0, 0, w, 24, color, clear);
        g.fillGradient(0, h - 24, w, h, clear, color);
    }

    // ---- Hide parts of the vanilla HUD (Fabric API, no mixins) ----
    private void hide(String id, String name, Identifier element) {
        Feature feature = reg.add(new Feature(id, name, "Removes this part of the vanilla HUD while on.", Category.VISUALS, Kind.TOGGLE));
        HudElementRegistry.replaceElement(element, original -> (g, delta) -> {
            if (!VeloClient.enabled(feature)) original.extractRenderState(g, delta);
        });
    }
    private void hiders() {
        hide("hidecrosshair", "Hide Vanilla Crosshair", VanillaHudElements.CROSSHAIR);
        hide("hidescoreboard", "Hide Scoreboard", VanillaHudElements.SCOREBOARD);
        hide("hidebossbar", "Hide Boss Bars", VanillaHudElements.BOSS_BAR);
        hide("hidetitles", "Hide Big Titles", VanillaHudElements.TITLE_AND_SUBTITLE);
        hide("hideeffects", "Hide Effect Icons", VanillaHudElements.MOB_EFFECTS);
        hide("hideitemname", "Hide Item Name Popup", VanillaHudElements.HELD_ITEM_TOOLTIP);
        hide("hidechat", "Hide Chat Overlay", VanillaHudElements.CHAT);
    }

    private void settings() {
        Category V = Category.VISUALS, A = Category.ACCESSIBILITY, G = Category.GAMEPLAY;
        f.option("noautojump", "No Auto-Jump", "Turns auto-jump off.", G, () -> mc.options.autoJump(), false);
        f.option("rawmouse", "Raw Mouse Input", "Ignores system mouse acceleration.", G, () -> mc.options.rawMouseInput(), true);
        f.option("subtitles", "Sound Subtitles", "Shows captions for sounds.", A, () -> mc.options.showSubtitles(), true);
        f.option("notilt", "No Hurt Tilt", "Stops the camera tilting when hit.", A, () -> mc.options.damageTiltStrength(), 0.0);
        f.option("noflash", "No Lightning Flash", "Hides bright lightning flashes.", A, () -> mc.options.hideLightningFlash(), true);
        f.option("calmglint", "Calm Enchant Glint", "Stops the enchantment shimmer moving.", V, () -> mc.options.glintSpeed(), 0.0);
        f.option("fadedchat", "See-Through Chat", "Makes chat text half transparent.", V, () -> mc.options.chatOpacity(), 0.5);
        f.option("smallchat", "Compact Chat", "Shrinks chat to three quarters.", V, () -> mc.options.chatScale(), 0.75);
    }

    // ---- Actions ----
    private void preset(String id, String name, String desc, String... ids) {
        f.action(id, name, desc, Category.UTILITIES, () -> {
            VeloClient.layout.checkpoint();
            for (Feature x : reg.all()) {
                if (x.kind != Kind.HUD) continue;
                boolean on = java.util.Arrays.asList(ids).contains(x.id);
                VeloClient.config.set("on." + x.id, on);
            }
            VeloClient.config.save();
            f.say(name + " applied");
        });
    }
    private void send(String text) {
        if (mc.getConnection() != null) mc.getConnection().sendChat(text);
    }
    private void actions() {
        Category S = Category.SOCIAL;
        preset("presetpvp", "PvP HUD Preset", "Show only combat HUD elements.", "fps", "ping", "cps", "keys", "armorpanel", "totems", "gapples", "pearls", "effects", "cooldown");
        preset("presetsurvival", "Survival HUD Preset", "Show only exploring HUD elements.", "fps", "coords", "direction", "biome", "armorpanel", "warnhp", "warnfood", "warndur", "deathpoint", "waypoint");
        preset("presetclean", "Minimal HUD Preset", "Show only FPS and coordinates.", "fps", "coords");
        f.action("sharecoords", "Share Coordinates", "Sends your position to chat when you press Run.", S, () ->
                send(Features.fmt("I am at %d %d %d (%s)", f.pos().getX(), f.pos().getY(), f.pos().getZ(), f.dim())));
        f.action("sharedeath", "Share Death Point", "Sends your last death position to chat.", S, () -> {
            if (f.deathPos == null) f.say("No death recorded");
            else send(Features.fmt("I died at %.0f %.0f %.0f", f.deathPos.x, f.deathPos.y, f.deathPos.z));
        });
        f.action("deathwaypoint", "Waypoint To Death", "Points your waypoint at your last death.", Category.UTILITIES, () -> {
            if (f.deathPos == null) { f.say("No death recorded"); return; }
            f.waypoint = f.deathPos; f.waypointDim = f.deathDim; f.say("Waypoint set to death point");
        });
    }
}
