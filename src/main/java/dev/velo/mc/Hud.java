package dev.velo.mc;

import dev.velo.core.Feature;
import dev.velo.core.Layout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class Hud {
    record Rect(Feature feature, int x, int y, int w, int h) {
        boolean has(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }

    /** Draws enabled elements; in the editor, hidden-when-empty ones show their name so they can be moved. */
    static void draw(GuiGraphicsExtractor g, boolean editing) {
        int index = 0;
        for (Feature f : VeloClient.registry.all()) {
            if (f.kind != Feature.Kind.HUD || !VeloClient.enabled(f)) continue;
            element(g, f, index++, editing);
        }
    }

    static Layout.Box box(Feature f, int index) {
        return VeloClient.layout.get(f.id, .01f + (index / 14 % 3) * .33f, .02f + (index % 14) * .065f);
    }

    static Rect element(GuiGraphicsExtractor g, Feature f, int index, boolean editing) {
        String[] lines = f.lines.get();
        if (lines.length == 0) {
            if (!editing) return null;
            lines = new String[] {f.name};
        }
        Layout.Box b = box(f, index);
        Font font = Minecraft.getInstance().font;
        Theme t = Theme.current();
        int count = b.minimized() ? 1 : lines.length;
        int w = 0;
        for (int i = 0; i < count; i++) w = Math.max(w, font.width(lines[i]));
        w += 8;
        int h = count * 10 + 6;
        int sw = Math.round(w * b.scale()), sh = Math.round(h * b.scale());
        int x = Math.min(Math.round(b.x() * g.guiWidth()), Math.max(0, g.guiWidth() - sw));
        int y = Math.min(Math.round(b.y() * g.guiHeight()), Math.max(0, g.guiHeight() - sh));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(b.scale());
        if (b.background()) g.fill(0, 0, w, h, alpha(t.panel(), b.opacity() * .75f));
        int color = alpha(b.color() == 0 ? t.text() : Theme.TEXT[b.color()], b.opacity());
        for (int i = 0; i < count; i++) g.text(font, lines[i], 4, 4 + i * 10, color);
        g.pose().popMatrix();
        return new Rect(f, x, y, sw, sh);
    }

    static int alpha(int argb, float a) { return (argb & 0xFFFFFF) | (Math.round((argb >>> 24) * a) << 24); }
}
