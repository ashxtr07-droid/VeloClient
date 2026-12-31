package dev.velo.mc;

import dev.velo.core.Registry;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Custom-drawn keystrokes and potion effect cards. */
final class Widgets {
    static final String[] KEY_STYLES = {"Aurora", "Ice", "White"};
    private static final int[][] KEY_COLORS = {
            // W, A, S, D, LMB, RMB, space
            {0xFF19D3C5, 0xFF14D8D8, 0xFF22D6A0, 0xFF35DC6A, 0xFF3BDB55, 0xFFD8E04A, 0xFF9BDD4A},
            {0xFF9FE8FF, 0xFF9FE8FF, 0xFF9FE8FF, 0xFF9FE8FF, 0xFF9FE8FF, 0xFF9FE8FF, 0xFF9FE8FF},
            {0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF},
    };

    private Widgets() {}

    static int keyStyle() { return (int) VeloClient.config.getFloat("keys.style", 0, 0, KEY_STYLES.length - 1); }

    static void register(Registry reg) {
        Visuals.PANELS.put("keys", new Visuals.Panel(() -> 82, () -> 96, false, Widgets::keystrokes));
        Visuals.PANELS.put("effects", new Visuals.Panel(Widgets::effectsWidth, () -> effects().size() * 25 - 2, false, Widgets::drawEffects));
    }

    private static void keystrokes(GuiGraphicsExtractor g) {
        var o = Minecraft.getInstance().options;
        int[] c = KEY_COLORS[keyStyle()];
        key(g, 28, 0, 26, 26, o.keyUp, "W", c[0]);
        key(g, 0, 28, 26, 26, o.keyLeft, "A", c[1]);
        key(g, 28, 28, 26, 26, o.keyDown, "S", c[2]);
        key(g, 56, 28, 26, 26, o.keyRight, "D", c[3]);
        mouse(g, 0, o.keyAttack, "LMB", VeloClient.features.leftCps(), c[4]);
        mouse(g, 42, o.keyUse, "RMB", VeloClient.features.rightCps(), c[5]);
        boolean jump = o.keyJump.isDown();
        g.fill(0, 84, 82, 96, jump ? 0xC0E8F6FF : 0xA0101418);
        g.fill(26, 89, 56, 91, jump ? 0xFF101418 : c[6]);
    }

    private static void key(GuiGraphicsExtractor g, int x, int y, int w, int h, KeyMapping key, String label, int color) {
        boolean down = key.isDown();
        g.fill(x, y, x + w, y + h, down ? 0xC0E8F6FF : 0xA0101418);
        big(g, label, x + w / 2, y + 7, down ? 0xFF101418 : color);
    }

    private static void mouse(GuiGraphicsExtractor g, int x, KeyMapping key, String label, int cps, int color) {
        boolean down = key.isDown();
        int text = down ? 0xFF101418 : color;
        g.fill(x, 56, x + 40, 82, down ? 0xC0E8F6FF : 0xA0101418);
        big(g, label, x + 20, 59, text);
        Font font = Minecraft.getInstance().font;
        String s = cps + " CPS";
        g.pose().pushMatrix();
        g.pose().translate(x + 20, 73);
        g.pose().scale(.75f);
        g.text(font, s, -font.width(s) / 2, 0, text);
        g.pose().popMatrix();
    }

    private static void big(GuiGraphicsExtractor g, String s, int cx, int y, int color) {
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(1.4f);
        g.text(font, s, -font.width(s) / 2, 0, color);
        g.pose().popMatrix();
    }

    private static List<MobEffectInstance> cached = List.of();
    private static long cachedAt;

    private static List<MobEffectInstance> effects() {
        long now = System.currentTimeMillis();
        if (now - cachedAt >= 100) {
            cachedAt = now;
            cached = readEffects();
        }
        return cached;
    }
    private static List<MobEffectInstance> readEffects() {
        var p = Minecraft.getInstance().player;
        return p == null ? List.of() : p.getActiveEffects().stream().sorted((a, b) -> name(a).compareTo(name(b))).toList();
    }
    private static String name(MobEffectInstance e) {
        String n = e.getEffect().value().getDisplayName().getString();
        return e.getAmplifier() > 0 ? n + " " + (e.getAmplifier() + 1) : n;
    }
    private static String time(MobEffectInstance e) {
        if (e.isInfiniteDuration()) return "\u221e";
        int s = e.getDuration() / 20;
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }
    private static int effectsWidth() {
        Font font = Minecraft.getInstance().font;
        int w = 0;
        for (MobEffectInstance e : effects()) w = Math.max(w, Math.max(font.width(name(e)), font.width(time(e))) + 34);
        return w == 0 ? 0 : Math.max(w, 80);
    }

    private static Item icon(MobEffectInstance e) {
        String id = e.getEffect().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        return switch (id) {
            case "strength" -> Items.DIAMOND_SWORD;
            case "weakness" -> Items.WOODEN_SWORD;
            case "speed" -> Items.SUGAR;
            case "slowness" -> Items.SOUL_SAND;
            case "haste" -> Items.GOLDEN_PICKAXE;
            case "mining_fatigue" -> Items.PRISMARINE_SHARD;
            case "regeneration" -> Items.GHAST_TEAR;
            case "resistance" -> Items.SHIELD;
            case "fire_resistance" -> Items.MAGMA_CREAM;
            case "water_breathing" -> Items.PUFFERFISH;
            case "night_vision" -> Items.GOLDEN_CARROT;
            case "invisibility" -> Items.FERMENTED_SPIDER_EYE;
            case "jump_boost" -> Items.RABBIT_FOOT;
            case "slow_falling" -> Items.FEATHER;
            case "absorption" -> Items.GOLDEN_APPLE;
            case "saturation" -> Items.COOKED_BEEF;
            case "hunger" -> Items.ROTTEN_FLESH;
            case "poison" -> Items.SPIDER_EYE;
            case "wither" -> Items.WITHER_SKELETON_SKULL;
            case "blindness" -> Items.INK_SAC;
            case "darkness" -> Items.SCULK;
            case "health_boost" -> Items.APPLE;
            case "luck" -> Items.EMERALD;
            default -> Items.POTION;
        };
    }

    private static void drawEffects(GuiGraphicsExtractor g) {
        Font font = Minecraft.getInstance().font;
        Theme t = Theme.current();
        int w = effectsWidth(), y = 0;
        for (MobEffectInstance e : effects()) {
            int color = 0xFF000000 | e.getEffect().value().getColor();
            t.card(g, 0, y, w, 23, Hud.alpha(t.panel(), .75f), Hud.alpha(t.panel(), .4f));
            g.fill(1, y + 4, 3, y + 19, color);
            g.item(new ItemStack(icon(e)), 7, y + 3);
            g.text(font, name(e), 28, y + 3, t.text());
            boolean ending = !e.isInfiniteDuration() && e.getDuration() < 200;
            g.text(font, time(e), 28, y + 13, ending ? 0xFFFF6B6B : t.accent());
            y += 25;
        }
    }
}
