package dev.velo.core;

import java.util.*;

/** HUD element placement. Positions are fractions of the screen so they survive GUI scale changes. */
public final class Layout {
    public record Box(float x, float y, float scale, float opacity, int color, boolean minimized, boolean locked, boolean background) {
        public Box at(float nx, float ny) { return new Box(nx, ny, scale, opacity, color, minimized, locked, background); }
        public Box scale(float s) { return new Box(x, y, clamp(s, .5f, 3f), opacity, color, minimized, locked, background); }
        public Box opacity(float o) { return new Box(x, y, scale, clamp(o, .1f, 1f), color, minimized, locked, background); }
        public Box color(int c) { return new Box(x, y, scale, opacity, c, minimized, locked, background); }
        public Box minimized(boolean m) { return new Box(x, y, scale, opacity, color, m, locked, background); }
        public Box locked(boolean l) { return new Box(x, y, scale, opacity, color, minimized, l, background); }
        public Box background(boolean b) { return new Box(x, y, scale, opacity, color, minimized, locked, b); }
    }

    private final Config config;
    private final Map<String, Box> cache = new HashMap<>();
    private final Deque<Map<String, Box>> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private String profile;

    public Layout(Config config) { this.config = config; this.profile = config.get("profile", "1"); }

    public String profile() { return profile; }
    public void profile(String name) {
        profile = name; config.set("profile", name);
        cache.clear(); undo.clear(); redo.clear();
    }

    public Box get(String id, float defX, float defY) {
        Box b = cache.get(id);
        if (b == null) {
            String k = key(id);
            b = new Box(config.getFloat(k + "x", defX, 0, 1), config.getFloat(k + "y", defY, 0, 1),
                    config.getFloat(k + "s", 1, .5f, 3), config.getFloat(k + "o", 1, .1f, 1),
                    (int) config.getFloat(k + "c", 0, 0, 7), config.getBool(k + "m", false),
                    config.getBool(k + "l", false), config.getBool(k + "b", true));
            cache.put(id, b);
        }
        return b;
    }

    public void put(String id, Box b) {
        cache.put(id, b);
        String k = key(id);
        config.set(k + "x", b.x); config.set(k + "y", b.y); config.set(k + "s", b.scale);
        config.set(k + "o", b.opacity); config.set(k + "c", b.color); config.set(k + "m", b.minimized);
        config.set(k + "l", b.locked); config.set(k + "b", b.background);
    }

    /** Call once before a user edit. */
    public void checkpoint() {
        undo.push(new HashMap<>(cache));
        if (undo.size() > 50) undo.removeLast();
        redo.clear();
    }
    public void undo() { swap(undo, redo); }
    public void redo() { swap(redo, undo); }
    private void swap(Deque<Map<String, Box>> from, Deque<Map<String, Box>> to) {
        if (from.isEmpty()) return;
        to.push(new HashMap<>(cache));
        from.pop().forEach(this::put);
    }

    public void reset(String id) {
        cache.remove(id);
        for (String s : new String[] {"x", "y", "s", "o", "c", "m", "l", "b"}) config.remove(key(id) + s);
    }
    private String key(String id) { return "layout." + profile + "." + id + "."; }

    /** Snaps a pixel position to the edges or centre of the screen. */
    public static int snap(int pos, int size, int screen, int distance) {
        int max = Math.max(0, screen - size);
        if (pos <= distance) return 0;
        if (pos >= max - distance) return max;
        int centre = max / 2;
        return Math.abs(pos - centre) <= distance ? centre : pos;
    }
    static float clamp(float v, float min, float max) { return Math.max(min, Math.min(max, v)); }
}
