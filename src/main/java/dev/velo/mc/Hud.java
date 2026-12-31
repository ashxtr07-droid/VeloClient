package dev.velo.mc;

import dev.velo.core.Feature;
import dev.velo.core.Layout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

final class Hud {
    record Rect(Feature feature, int x, int y, int w, int h) {
        boolean has(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }

    private static final java.util.List<Feature> ACTIVE = new java.util.ArrayList<>();
    private static final java.util.List<java.util.function.Consumer<GuiGraphicsExtractor>> ACTIVE_OVERLAYS = new java.util.ArrayList<>();
    private static final java.util.Map<Feature, String[]> LINES = new java.util.HashMap<>();
    private static long refreshedAt;

    static void invalidate() { refreshedAt = 0; }

    private static void refresh() {
        long now = System.currentTimeMillis();
        if (now - refreshedAt < 100) return;
        refreshedAt = now;
        ACTIVE.clear();
        ACTIVE_OVERLAYS.clear();
        LINES.clear();
        for (Feature f : VeloClient.registry.all()) {
            if (f.kind == Feature.Kind.HUD && VeloClient.enabled(f)) ACTIVE.add(f);
        }
        Visuals.OVERLAYS.forEach((id, overlay) -> {
            if (VeloClient.enabled(VeloClient.registry.get(id))) ACTIVE_OVERLAYS.add(overlay);
        });
    }

    /** Draws enabled elements; in the editor, hidden-when-empty ones show their name so they can be moved. */
    static void draw(GuiGraphicsExtractor g, boolean editing) {
        refresh();
        if (!editing && Minecraft.getInstance().player != null) {
            for (var overlay : ACTIVE_OVERLAYS) overlay.accept(g);
        }
        for (int i = 0; i < ACTIVE.size(); i++) element(g, ACTIVE.get(i), i, editing);
    }

    static Layout.Box box(Feature f, int index) {
        return VeloClient.layout.get(f.id, .01f + (index / 14 % 3) * .33f, .02f + (index % 14) * .065f);
    }

    static Rect element(GuiGraphicsExtractor g, Feature f, int index, boolean editing) {
        String[] lines = LINES.computeIfAbsent(f, k -> k.lines.get());
        if (lines.length == 0) {
            if (!editing) return null;
            lines = new String[] {f.name};
        }
        Layout.Box b = box(f, index);
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        Theme t = Theme.current();
        boolean live = mc.player != null;
        Visuals.Panel custom = live && !b.minimized() ? Visuals.PANELS.get(f.id) : null;
        if (custom != null && custom.width().getAsInt() == 0) custom = null;
        ItemStack icon = ItemStack.EMPTY;
        if (live && Visuals.ICONS.containsKey(f.id)) icon = Visuals.ICONS.get(f.id).get();
        double bar = live && f.bar != null && !b.minimized() ? f.bar.getAsDouble() : -1;
        int count = b.minimized() ? 1 : lines.length;
        int left = icon.isEmpty() ? 6 : 24;
        int w = 0;
        for (int i = 0; i < count; i++) w = Math.max(w, font.width(lines[i]));
        w += left + 5;
        int h = Math.max(count * 10 + 6, icon.isEmpty() ? 0 : 20) + (bar >= 0 ? 4 : 0);
        if (custom != null) { w = custom.width().getAsInt(); h = custom.height().getAsInt(); }
        int sw = Math.round(w * b.scale()), sh = Math.round(h * b.scale());
        int x = Math.min(Math.round(b.x() * g.guiWidth()), Math.max(0, g.guiWidth() - sw));
        int y = Math.min(Math.round(b.y() * g.guiHeight()), Math.max(0, g.guiHeight() - sh));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(b.scale());
        // flat dark box with a thin ice line along the bottom
        if (b.background() && (custom == null || custom.card())) {
            t.card(g, 0, 0, w, h, alpha(t.panel(), b.opacity() * .7f), alpha(t.panel(), b.opacity() * .35f));
            g.fill(4, h - 1, w - 4, h, alpha(t.accent(), b.opacity() * .7f));
        }
        if (custom != null) {
            custom.draw().accept(g);
        } else {
            int color = alpha(b.color() == 0 ? t.text() : Theme.TEXT[b.color()], b.opacity());
            if (!icon.isEmpty()) g.item(icon, 5, (h - 16) / 2);
            for (int i = 0; i < count; i++) {
                int colon = b.color() == 0 ? lines[i].indexOf(": ") : -1;
                if (colon < 0) {
                    g.text(font, lines[i], left, 4 + i * 10, color);
                } else {
                    String label = lines[i].substring(0, colon + 2);
                    g.text(font, label, left, 4 + i * 10, alpha(t.accent(), b.opacity()));
                    g.text(font, lines[i].substring(colon + 2), left + font.width(label), 4 + i * 10, color);
                }
            }
            if (bar >= 0) {
                int full = w - 10;
                g.fill(5, h - 5, 5 + full, h - 3, alpha(0x80000000, b.opacity()));
                g.fill(5, h - 5, 5 + (int) Math.round(full * Math.min(1, bar)), h - 3, alpha(bar < .25 ? 0xFFFF6B6B : t.accent(), b.opacity()));
            }
        }
        g.pose().popMatrix();
        return new Rect(f, x, y, sw, sh);
    }

    static int alpha(int argb, float a) { return (argb & 0xFFFFFF) | (Math.round((argb >>> 24) * a) << 24); }
}
