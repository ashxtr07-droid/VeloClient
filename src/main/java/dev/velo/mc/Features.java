package dev.velo.mc;

import dev.velo.core.Feature;
import dev.velo.core.Feature.Category;
import dev.velo.core.Feature.Kind;
import dev.velo.core.Registry;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Every entry here does something; lines are only computed while the feature is enabled. */
final class Features {
    private static final String[] NONE = new String[0];
    private final Registry reg;
    private final Minecraft mc = Minecraft.getInstance();

    // Session state, updated by tick()
    final long sessionStart = System.currentTimeMillis();
    private long stopwatchStart, timerEnd;
    double speed, vSpeed, maxSpeed, travelled;
    float lastDamage;
    long hurtAt, movedAt = System.currentTimeMillis();
    Vec3 last, deathPos, waypoint, spawn;
    String deathDim = "", waypointDim = "";
    private int deaths, leftClicks, rightClicks, hurtTaken;
    private float lastHealth = -1;
    private final long[] lClicks = new long[40], rClicks = new long[40];
    private boolean leftWas, rightWas;

    private Features(Registry reg) { this.reg = reg; }

    static Features register(Registry reg) {
        Features f = new Features(reg);
        f.hud();
        f.alerts();
        f.actions();
        f.toggles();
        Extras.register(reg, f);
        return f;
    }

    void tick() {
        LocalPlayer p = mc.player;
        if (p == null) { last = null; lastHealth = -1; return; }
        Vec3 now = p.position();
        if (spawn == null) spawn = now;
        if (last != null) {
            double dx = now.x - last.x, dz = now.z - last.z, h = Math.sqrt(dx * dx + dz * dz);
            if (h < 20) { // ignore teleports
                speed = h * 20;
                vSpeed = (now.y - last.y) * 20;
                travelled += h;
                maxSpeed = Math.max(maxSpeed, speed);
            }
        }
        if (last == null || now.distanceToSqr(last) > .0004) movedAt = System.currentTimeMillis();
        last = now;
        float hp = p.getHealth();
        if (lastHealth > 0 && hp <= 0) { deaths++; deathPos = now; deathDim = dim(); }
        if (lastHealth > 0 && hp < lastHealth) { hurtTaken++; lastDamage = lastHealth - hp; hurtAt = System.currentTimeMillis(); }
        lastHealth = hp;
    }

    /** Called each HUD frame so clicks faster than a tick are still seen. */
    void sampleClicks() {
        boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
        if (l && !leftWas) lClicks[leftClicks++ % 40] = System.currentTimeMillis();
        if (r && !rightWas) rClicks[rightClicks++ % 40] = System.currentTimeMillis();
        leftWas = l; rightWas = r;
    }

    int leftCps() { return cps(lClicks); }
    int rightCps() { return cps(rClicks); }

    private static int cps(long[] ring) {
        long cut = System.currentTimeMillis() - 1000;
        int n = 0;
        for (long t : ring) if (t > cut) n++;
        return n;
    }

    // ---- HUD information ----
    void info(String id, String name, String desc, Category cat, Supplier<String[]> lines) {
        Feature f = reg.add(new Feature(id, name, desc, cat, Kind.HUD));
        f.lines = () -> mc.player == null || mc.level == null ? NONE : lines.get();
    }
    static String[] one(String s) { return new String[] {s}; }
    static String fmt(String f, Object... a) { return String.format(Locale.ROOT, f, a); }
    private static String clock(long ms) { long s = ms / 1000; return fmt("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60); }
    String dim() { return mc.level.dimension().identifier().getPath(); }
    BlockPos pos() { return mc.player.blockPosition(); }

    private void hud() {
        Category H = Category.HUD, P = Category.PVP, G = Category.GAMEPLAY, S = Category.SOCIAL, F = Category.PERFORMANCE;
        // Performance
        info("fps", "FPS Counter", "Frames per second.", F, () -> one("FPS: " + mc.getFps()));
        info("memory", "Memory Usage", "Java heap in use; minimise to hide the limit.", F, () -> {
            Runtime r = Runtime.getRuntime();
            return new String[] {"RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB", "Limit: " + r.maxMemory() / 1048576 + " MB"};
        });
        // Position and world
        info("coords", "Coordinates", "Your block position.", H, () -> one(fmt("XYZ: %d %d %d", pos().getX(), pos().getY(), pos().getZ())));
        info("netherconv", "Nether Converter", "Matching position in the other dimension.", G, () -> {
            boolean nether = dim().equals("the_nether");
            double k = nether ? 8 : .125;
            return one(fmt("%s: %d %d", nether ? "Overworld" : "Nether", (int) Math.floor(pos().getX() * k), (int) Math.floor(pos().getZ() * k)));
        });
        info("chunk", "Chunk Position", "Current chunk and position inside it.", H, () -> new String[] {
                fmt("Chunk: %d %d", pos().getX() >> 4, pos().getZ() >> 4), fmt("In chunk: %d %d", pos().getX() & 15, pos().getZ() & 15)});
        info("direction", "Facing Direction", "Cardinal direction and axis.", H, () -> {
            String d = mc.player.getDirection().getName();
            String axis = d.equals("north") ? "-Z" : d.equals("south") ? "+Z" : d.equals("east") ? "+X" : "-X";
            return one("Facing: " + d + " (" + axis + ")");
        });
        info("angle", "Yaw and Pitch", "Exact look angles.", G, () -> one(fmt("Yaw %.1f  Pitch %.1f", ((mc.player.getYRot() % 360) + 540) % 360 - 180, mc.player.getXRot())));
        info("compass", "Compass Bar", "Scrolling heading strip.", H, () -> {
            String tape = "S . . SW . . W . . NW . . N . . NE . . E . . SE . . ";
            int i = (int) (((mc.player.getYRot() % 360) + 360) % 360 / 360 * tape.length());
            return one((tape + tape).substring(i + tape.length() - 10, i + tape.length() + 11));
        });
        info("biome", "Biome", "Biome at your feet.", H, () -> one("Biome: " + mc.level.getBiome(pos()).unwrapKey().map(k -> k.identifier().getPath().replace('_', ' ')).orElse("unknown")));
        info("dimension", "Dimension", "Current dimension.", H, () -> one("Dimension: " + dim().replace('_', ' ')));
        info("blocklight", "Block Light", "Light from torches and other blocks.", G, () -> one("Block light: " + mc.level.getBrightness(LightLayer.BLOCK, pos())));
        info("skylight", "Sky Light", "Skylight reaching your position.", G, () -> one("Sky light: " + mc.level.getBrightness(LightLayer.SKY, pos())));
        info("spawnrisk", "Spawn Light Warning", "Warns when block light is zero where you stand.", G, () -> mc.level.getBrightness(LightLayer.BLOCK, pos()) == 0 ? one("Monsters can spawn here in the dark") : NONE);
        info("sealevel", "Height vs Sea Level", "Blocks above or below sea level.", G, () -> one(fmt("Sea level %+d", pos().getY() - mc.level.getSeaLevel())));
        info("worldage", "World Day", "Days elapsed in this world by game time.", G, () -> one("Day " + mc.level.getGameTime() / 24000));
        info("home", "Session Start Distance", "Distance from where this session began.", G, () -> spawn == null ? NONE : one(fmt("From start: %.0f m", mc.player.position().distanceTo(spawn))));
        // Movement
        info("speed", "Speedometer", "Horizontal speed.", H, () -> one(fmt("Speed: %.2f m/s", speed)));
        info("vspeed", "Vertical Speed", "Climb or fall rate.", G, () -> one(fmt("Vertical: %+.2f m/s", vSpeed)));
        info("maxspeed", "Top Speed", "Fastest speed this session.", G, () -> one(fmt("Top: %.2f m/s", maxSpeed)));
        info("travel", "Distance Travelled", "Horizontal distance this session.", G, () -> one(fmt("Travelled: %.0f m", travelled)));
        info("fall", "Fall Distance", "Height fallen so far.", G, () -> mc.player.fallDistance > 2 ? one(fmt("Falling: %.0f", (double) mc.player.fallDistance)) : NONE);
        info("vehicle", "Mount Status", "Name and health of what you ride.", G, () -> {
            Entity v = mc.player.getVehicle();
            if (v == null) return NONE;
            String s = v.getName().getString();
            return one(v instanceof LivingEntity le ? fmt("%s: %.0f HP", s, le.getHealth()) : "Riding: " + s);
        });
        // Body
        info("health", "Health Numbers", "Exact health and absorption.", P, () -> one(fmt("HP: %.1f / %.0f (+%.0f)", mc.player.getHealth(), mc.player.getMaxHealth(), mc.player.getAbsorptionAmount())));
        info("armorpts", "Armor Points", "Total armor value.", P, () -> one("Armor: " + mc.player.getArmorValue()));
        info("hunger", "Hunger and Saturation", "Food level with hidden saturation.", P, () -> one(fmt("Food: %d  Sat: %.1f", mc.player.getFoodData().getFoodLevel(), mc.player.getFoodData().getSaturationLevel())));
        info("air", "Air Supply", "Seconds of breath while it is draining.", G, () -> mc.player.getAirSupply() < mc.player.getMaxAirSupply() ? one("Air: " + Math.max(0, mc.player.getAirSupply() / 20) + "s") : NONE);
        info("xp", "Experience Progress", "Level and progress to the next.", G, () -> one(fmt("Level %d (%.0f%%)", mc.player.experienceLevel, mc.player.experienceProgress * 100)));
        info("effects", "Effect Timers", "Active effects with time left.", P, () -> mc.player.getActiveEffects().stream().map(this::effect).sorted().toArray(String[]::new));
        info("hits", "Damage Taken Counter", "Times your health dropped this session.", P, () -> one("Hits taken: " + hurtTaken));
        // Equipment
        gear("helmet", "Helmet Durability", EquipmentSlot.HEAD);
        gear("chest", "Chestplate Durability", EquipmentSlot.CHEST);
        gear("legs", "Leggings Durability", EquipmentSlot.LEGS);
        gear("boots", "Boots Durability", EquipmentSlot.FEET);
        gear("mainhand", "Held Item Info", EquipmentSlot.MAINHAND);
        gear("offhand", "Offhand Item Info", EquipmentSlot.OFFHAND);
        bar("health", () -> mc.player.getHealth() / mc.player.getMaxHealth());
        bar("hunger", () -> mc.player.getFoodData().getFoodLevel() / 20.0);
        bar("xp", () -> mc.player.experienceProgress);
        for (var e : new Object[][] {{"helmet", EquipmentSlot.HEAD}, {"chest", EquipmentSlot.CHEST}, {"legs", EquipmentSlot.LEGS}, {"boots", EquipmentSlot.FEET}, {"mainhand", EquipmentSlot.MAINHAND}, {"offhand", EquipmentSlot.OFFHAND}}) {
            EquipmentSlot slot = (EquipmentSlot) e[1];
            bar((String) e[0], () -> {
                ItemStack s = mc.player.getItemBySlot(slot);
                return s.isDamageableItem() ? 1 - (double) s.getDamageValue() / s.getMaxDamage() : -1;
            });
            Visuals.ICONS.put((String) e[0], () -> mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(slot));
        }
        count("totems", "Totem Count", "Totems of Undying carried.", "Totems", Items.TOTEM_OF_UNDYING);
        count("gapples", "Golden Apple Count", "Golden apples carried.", "Gapples", Items.GOLDEN_APPLE);
        count("pearls", "Ender Pearl Count", "Ender pearls carried.", "Pearls", Items.ENDER_PEARL);
        count("arrows", "Arrow Count", "Normal arrows carried.", "Arrows", Items.ARROW);
        count("crystals", "End Crystal Count", "End crystals carried.", "Crystals", Items.END_CRYSTAL);
        count("obsidian", "Obsidian Count", "Obsidian carried.", "Obsidian", Items.OBSIDIAN);
        count("rockets", "Firework Count", "Firework rockets carried.", "Rockets", Items.FIREWORK_ROCKET);
        count("torches", "Torch Count", "Torches carried.", "Torches", Items.TORCH);
        info("freeslots", "Free Inventory Slots", "Empty slots in your main inventory.", Category.UTILITIES, () -> one("Free slots: " + free()));
        info("heldtotal", "Held Item Total", "All of the held item across your inventory.", Category.UTILITIES, () -> {
            ItemStack h = mc.player.getMainHandItem();
            return h.isEmpty() ? NONE : one(h.getHoverName().getString() + " total: " + total(h.getItem()));
        });
        // Input
        info("cps", "Click Speed", "Your left and right clicks per second.", P, () -> one("CPS: " + cps(lClicks) + " | " + cps(rClicks)));
        info("keys", "Keystrokes", "Shows movement and mouse keys held.", P, () -> new String[] {
                "     " + key(mc.options.keyUp.isDown(), "W"),
                key(mc.options.keyLeft.isDown(), "A") + key(mc.options.keyDown.isDown(), "S") + key(mc.options.keyRight.isDown(), "D"),
                key(mc.options.keyAttack.isDown(), "LMB") + key(mc.options.keyUse.isDown(), "RMB"),
                key(mc.options.keyJump.isDown(), "SPACE")});
        info("movestate", "Movement State", "Sprinting, sneaking, swimming or gliding.", P, () -> one(
                mc.player.isFallFlying() ? "Gliding" : mc.player.isSwimming() ? "Swimming" : mc.player.isSprinting() ? "Sprinting" : mc.player.isShiftKeyDown() ? "Sneaking" : "Walking"));
        // Targets
        info("target", "Target Info", "Name of the entity under your crosshair.", P, () -> mc.hitResult instanceof EntityHitResult e ? one("Target: " + e.getEntity().getName().getString()) : NONE);
        info("targethp", "Target Health", "Health of the living entity you look at.", P, () -> mc.hitResult instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity le ? one(fmt("Target HP: %.1f / %.0f", le.getHealth(), le.getMaxHealth())) : NONE);
        info("block", "Block Info", "Block under your crosshair and its position.", G, () -> {
            if (!(mc.hitResult instanceof BlockHitResult b) || b.getType() == HitResult.Type.MISS) return NONE;
            BlockPos at = b.getBlockPos();
            return new String[] {mc.level.getBlockState(at).getBlock().getName().getString(), fmt("at %d %d %d", at.getX(), at.getY(), at.getZ())};
        });
        // Server and social
        info("ping", "Ping", "Latency reported by the server.", S, () -> {
            PlayerInfo i = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
            return i == null ? NONE : one("Ping: " + i.getLatency() + " ms");
        });
        info("server", "Server Address", "Address of the server you are on.", S, () -> one("Server: " + (mc.getCurrentServer() == null ? "singleplayer" : mc.getCurrentServer().ip)));
        info("players", "Player Count", "Players in the server list.", S, () -> mc.getConnection() == null ? NONE : one("Online: " + mc.getConnection().getOnlinePlayers().size()));
        // Time
        time("clock", "Real Time Clock", "HH:mm");
        time("date", "Calendar Date", "EEE d MMM yyyy");
        info("session", "Session Timer", "Time since the game started.", Category.UTILITIES, () -> one("Session: " + clock(System.currentTimeMillis() - sessionStart)));
        info("playreminder", "Break Reminder", "Suggests a break after each hour.", Category.ACCESSIBILITY, () -> {
            long m = (System.currentTimeMillis() - sessionStart) / 60000;
            return m >= 60 && m % 60 < 2 ? one("You have played " + m / 60 + "h. Take a short break.") : NONE;
        });
        info("stopwatch", "Stopwatch", "Shows while running; use Start/Stop Stopwatch.", Category.UTILITIES, () -> stopwatchStart == 0 ? NONE : one("Stopwatch: " + clock(System.currentTimeMillis() - stopwatchStart)));
        info("countdown", "Countdown Timer", "Shows after you start a 5 minute timer.", Category.UTILITIES, () -> {
            if (timerEnd == 0) return NONE;
            long left = timerEnd - System.currentTimeMillis();
            return one(left > 0 ? "Timer: " + clock(left) : "Timer finished");
        });
        info("deathcount", "Death Counter", "Deaths this session.", G, () -> one("Deaths: " + deaths));
        info("deathpoint", "Death Waypoint", "Where you last died and how far it is.", G, () -> point("Death", deathPos, deathDim));
        info("waypoint", "Quick Waypoint", "Shows the point saved with Set Waypoint.", G, () -> point("Waypoint", waypoint, waypointDim));
    }

    private static String key(boolean down, String label) { return down ? "[" + label + "] " : " " + label + "  "; }

    private String[] point(String label, Vec3 at, String d) {
        if (at == null) return NONE;
        String where = fmt("%s: %.0f %.0f %.0f", label, at.x, at.y, at.z);
        return new String[] {where, d.equals(dim()) ? fmt("%.0f m away", mc.player.position().distanceTo(at)) : "in " + d.replace('_', ' ')};
    }

    private String effect(MobEffectInstance e) {
        String n = e.getEffect().value().getDisplayName().getString();
        String t = e.isInfiniteDuration() ? "--" : fmt("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
        return n + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "") + " " + t;
    }

    private void gear(String id, String name, EquipmentSlot slot) {
        info(id, name, name + " as remaining uses or stack size.", Category.PVP, () -> {
            ItemStack s = mc.player.getItemBySlot(slot);
            if (s.isEmpty()) return NONE;
            String n = s.getHoverName().getString();
            if (s.isDamageableItem()) return one(n + ": " + (s.getMaxDamage() - s.getDamageValue()) + "/" + s.getMaxDamage());
            return one(n + " x" + s.getCount());
        });
    }

    void bar(String id, java.util.function.DoubleSupplier value) {
        reg.get(id).bar = () -> mc.player == null ? -1 : value.getAsDouble();
    }
    int total(Item item) {
        int n = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }
    private int free() {
        int n = 0;
        for (int i = 0; i < 36; i++) if (mc.player.getInventory().getItem(i).isEmpty()) n++;
        return n;
    }
    void count(String id, String name, String desc, String label, Item item) {
        info(id, name, desc, Category.PVP, () -> one(label + ": " + total(item)));
        ItemStack shown = new ItemStack(item);
        Visuals.ICONS.put(id, () -> shown);
    }
    private void time(String id, String name, String pattern) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern(pattern);
        info(id, name, "Your computer's local " + (pattern.startsWith("EEE") ? "date." : "time."), Category.UTILITIES, () -> one(LocalDateTime.now().format(f)));
    }

    // ---- Warnings ----
    private void alert(String id, String name, String desc, Supplier<String> text) {
        info(id, name, desc, Category.ACCESSIBILITY, () -> { String s = text.get(); return s == null ? NONE : one("! " + s); });
    }
    private void alerts() {
        alert("warnhp", "Low Health Warning", "Warns below 4 hearts.", () -> mc.player.getHealth() <= 8 ? "Low health" : null);
        alert("warnfood", "Low Food Warning", "Warns when you can no longer sprint.", () -> mc.player.getFoodData().getFoodLevel() <= 6 ? "Eat something" : null);
        alert("warnair", "Low Air Warning", "Warns under 5 seconds of breath.", () -> mc.player.getAirSupply() < 100 ? "Low air" : null);
        alert("warndur", "Low Durability Warning", "Warns when worn or held gear is below 10%.", () -> {
            for (EquipmentSlot e : EquipmentSlot.values()) {
                ItemStack s = mc.player.getItemBySlot(e);
                if (s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() < s.getMaxDamage() / 10) return s.getHoverName().getString() + " is nearly broken";
            }
            return null;
        });
        alert("warntotem", "No Offhand Totem", "Warns when your offhand has no totem.", () -> mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? null : "No totem in offhand");
        alert("warnfull", "Inventory Full Warning", "Warns when no slot is free.", () -> free() == 0 ? "Inventory full" : null);
        alert("warnarrow", "Low Arrow Warning", "Warns when holding a bow with few arrows.", () -> mc.player.getMainHandItem().is(Items.BOW) && total(Items.ARROW) < 8 ? "Few arrows" : null);
        alert("warnfire", "Burning Warning", "Text cue while you are on fire.", () -> mc.player.isOnFire() ? "You are on fire" : null);
        alert("warnfreeze", "Freezing Warning", "Text cue in powder snow.", () -> mc.player.isFullyFrozen() ? "Freezing" : null);
        alert("warnvoid", "Void Warning", "Warns near the bottom of the world.", () -> pos().getY() < mc.level.getMinY() + 5 ? "Near the void" : null);
    }

    // ---- One-shot actions ----
    void action(String id, String name, String desc, Category c, Runnable run) {
        reg.add(new Feature(id, name, desc, c, Kind.ACTION)).action = () -> { if (mc.player != null) run.run(); };
    }
    void say(String s) { mc.player.sendOverlayMessage(Component.literal(s)); }
    private void copy(String s) { mc.keyboardHandler.setClipboard(s); say("Copied: " + s); }
    private void actions() {
        Category U = Category.UTILITIES, S = Category.SOCIAL;
        action("copycoords", "Copy Coordinates", "Copy your position to the clipboard.", S, () -> copy(fmt("%d %d %d", pos().getX(), pos().getY(), pos().getZ())));
        action("copytp", "Copy Teleport Command", "Copy a /tp command for this spot.", U, () -> copy(fmt("/tp @s %d %d %d", pos().getX(), pos().getY(), pos().getZ())));
        action("copyserver", "Copy Server Address", "Copy the current server address.", S, () -> { if (mc.getCurrentServer() != null) copy(mc.getCurrentServer().ip); });
        action("copytarget", "Copy Target Name", "Copy the name of what you look at.", S, () -> { if (mc.hitResult instanceof EntityHitResult e) copy(e.getEntity().getName().getString()); });
        action("setwaypoint", "Set Waypoint", "Save this spot for Quick Waypoint.", U, () -> { waypoint = mc.player.position(); waypointDim = dim(); say("Waypoint saved"); });
        action("clearwaypoint", "Clear Waypoint", "Remove the saved waypoint.", U, () -> { waypoint = null; say("Waypoint cleared"); });
        action("stopwatchtoggle", "Start/Stop Stopwatch", "Toggle the stopwatch.", U, () -> stopwatchStart = stopwatchStart == 0 ? System.currentTimeMillis() : 0);
        action("timer5", "5 Minute Countdown", "Start, or cancel, a 5 minute timer.", U, () -> timerEnd = timerEnd == 0 ? System.currentTimeMillis() + 300_000 : 0);
        action("resetstats", "Reset Session Stats", "Clear speed, distance, hit and death counters.", U, () -> { maxSpeed = travelled = 0; deaths = hurtTaken = 0; say("Stats reset"); });
    }

    // ---- Shortcuts for vanilla settings; the old value is restored on disable ----
    <T> void option(String id, String name, String desc, Category c, Supplier<OptionInstance<T>> opt, T value) {
        Feature f = reg.add(new Feature(id, name, desc, c, Kind.TOGGLE));
        Object[] old = new Object[1];
        f.onEnable = () -> {
            OptionInstance<T> o = opt.get();
            old[0] = o.get();
            VeloClient.config.set("prev." + id, old[0]);
            o.set(value);
        };
        f.onDisable = () -> {
            String saved = VeloClient.config.get("prev." + id, null);
            if (saved == null) return;
            OptionInstance<T> o = opt.get();
            o.set(parse(saved, value));
        };
    }
    @SuppressWarnings("unchecked")
    private static <T> T parse(String s, T sample) {
        if (sample instanceof Integer) return (T) Integer.valueOf(s);
        if (sample instanceof Double) return (T) Double.valueOf(s);
        return (T) Boolean.valueOf(s);
    }
    /** One switch over the vanilla video settings that cost the most. Old values are restored when off. */
    private void boost() {
        Feature f = reg.add(new Feature("fpsboost", "FPS Boost", "Lowers costly video settings and hides particles. Restores them when off.", Category.PERFORMANCE, Kind.TOGGLE));
        f.onEnable = () -> {
            var o = mc.options;
            lower("rd", o.renderDistance(), Math.min(6, o.renderDistance().get()));
            lower("sim", o.simulationDistance(), 5);
            lower("shadow", o.entityShadows(), false);
            lower("vsync", o.enableVsync(), false);
            lower("limit", o.framerateLimit(), 260);
            lower("ao", o.ambientOcclusion(), false);
            lower("blend", o.biomeBlendRadius(), 0);
            lower("entdist", o.entityDistanceScaling(), 0.5);
            lower("menublur", o.menuBackgroundBlurriness(), 0);
            choose("particles", o.particles(), "MINIMAL");
            choose("clouds", o.cloudStatus(), "OFF");
        };
        f.onDisable = () -> {
            var o = mc.options;
            restore("rd", o.renderDistance(), 12);
            restore("sim", o.simulationDistance(), 12);
            restore("shadow", o.entityShadows(), true);
            restore("vsync", o.enableVsync(), true);
            restore("limit", o.framerateLimit(), 120);
            restore("ao", o.ambientOcclusion(), true);
            restore("blend", o.biomeBlendRadius(), 2);
            restore("entdist", o.entityDistanceScaling(), 1.0);
            restore("menublur", o.menuBackgroundBlurriness(), 5);
            restoreChoice("particles", o.particles());
            restoreChoice("clouds", o.cloudStatus());
        };
    }
    private <T> void lower(String key, OptionInstance<T> o, T value) {
        VeloClient.config.set("boost." + key, o.get());
        o.set(value);
    }
    private <T> void restore(String key, OptionInstance<T> o, T sample) {
        String saved = VeloClient.config.get("boost." + key, null);
        if (saved != null) o.set(parse(saved, sample));
    }
    private <E extends Enum<E>> void choose(String key, OptionInstance<E> o, String name) {
        E now = o.get();
        VeloClient.config.set("boost." + key, now.name());
        for (E e : now.getDeclaringClass().getEnumConstants()) if (e.name().equals(name)) o.set(e);
    }
    private <E extends Enum<E>> void restoreChoice(String key, OptionInstance<E> o) {
        String saved = VeloClient.config.get("boost." + key, "");
        for (E e : o.get().getDeclaringClass().getEnumConstants()) if (e.name().equals(saved)) o.set(e);
    }

    private void toggles() {
        boost();
        Category F = Category.PERFORMANCE, V = Category.VISUALS, G = Category.GAMEPLAY, A = Category.ACCESSIBILITY;
        option("lowrender", "Short Render Distance", "Sets render distance to 6 chunks.", F, () -> mc.options.renderDistance(), 6);
        option("lowsim", "Short Simulation Distance", "Sets simulation distance to 5 chunks.", F, () -> mc.options.simulationDistance(), 5);
        option("noshadows", "No Entity Shadows", "Turns entity shadows off.", F, () -> mc.options.entityShadows(), false);
        option("novsync", "VSync Off", "Turns VSync off.", F, () -> mc.options.enableVsync(), false);
        option("cap60", "60 FPS Cap", "Limits frame rate to save power and heat.", F, () -> mc.options.framerateLimit(), 60);
        option("nobob", "Steady Camera", "Turns view bobbing off.", V, () -> mc.options.bobView(), false);
        option("nofovfx", "Fixed FOV", "Stops speed effects changing your view.", V, () -> mc.options.fovEffectScale(), 0.0);
        option("nodistort", "No Screen Distortion", "Removes nausea and portal warping.", A, () -> mc.options.screenEffectScale(), 0.0);
        option("nodark", "No Darkness Pulse", "Stops the darkness effect pulsing.", A, () -> mc.options.darknessEffectScale(), 0.0);
        option("togglesprint", "Toggle Sprint", "Vanilla toggle mode for sprint.", G, () -> mc.options.toggleSprint(), true);
        option("togglesneak", "Toggle Sneak", "Vanilla toggle mode for sneak.", G, () -> mc.options.toggleCrouch(), true);
    }
}
