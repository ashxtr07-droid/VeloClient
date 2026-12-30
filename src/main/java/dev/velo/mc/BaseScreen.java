package dev.velo.mc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Tiny immediate-mode buttons: rebuilt while drawing, hit-tested on click. */
abstract class BaseScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private final List<Hit> hits = new ArrayList<>();

    BaseScreen(String title) { super(Component.literal(title)); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        draw(g, mouseX, mouseY);
    }

    abstract void draw(GuiGraphicsExtractor g, int mx, int my);

    void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
        // one-pixel corner cut gives a soft rounded look for four fills
        g.fill(x + 1, y, x + w - 1, y + h, edge);
        g.fill(x, y + 1, x + w, y + h - 1, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean active, int mx, int my, Runnable run) {
        Theme t = Theme.current();
        boolean hover = mx >= x && my >= y && mx < x + w && my < y + h;
        panel(g, x, y, w, h, active ? t.on() : t.panel(), hover ? t.accent() : t.border());
        String s = font.width(label) > w - 4 ? font.plainSubstrByWidth(label, w - 8) + ".." : label;
        g.text(font, s, x + (w - font.width(s)) / 2, y + (h - 8) / 2, t.text());
        hits.add(new Hit(x, y, w, h, run));
    }

    boolean click(double mx, double my) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit b = hits.get(i);
            if (mx >= b.x && my >= b.y && mx < b.x + b.w && my < b.y + b.h) { b.run.run(); return true; }
        }
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        return click(e.x(), e.y()) || super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void removed() { VeloClient.config.save(); }
}
