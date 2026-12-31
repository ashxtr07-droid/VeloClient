package dev.velo.mc;

import dev.velo.core.Feature;
import dev.velo.core.Layout;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;

/** First screen: drag, scroll to resize, shift-click to multi-select, hover arrow to minimise. */
final class HudEditorScreen extends BaseScreen {
    private final List<Hud.Rect> rects = new ArrayList<>();
    private final Set<Feature> selected = new LinkedHashSet<>();
    private Hud.Rect drag;
    private double offX, offY;
    private boolean moved;

    HudEditorScreen() { super("Customize HUD"); }

    @Override
    void draw(GuiGraphicsExtractor g, int mx, int my) {
        Theme t = Theme.current();
        g.fillGradient(0, 0, width, height, 0x60000814, 0x90081830);
        if (drag != null) {
            g.fill(width / 2, 0, width / 2 + 1, height, 0x507FDBFF);
            g.fill(0, height / 2, width, height / 2 + 1, 0x507FDBFF);
        }
        rects.clear();
        int index = 0;
        for (Feature f : VeloClient.registry.all()) {
            if (f.kind != Feature.Kind.HUD || !VeloClient.enabled(f)) continue;
            Hud.Rect r = Hud.element(g, f, index++, true);
            rects.add(r);
            boolean sel = selected.contains(f);
            if (sel || r.has(mx, my)) {
                int c = sel ? t.accent() : t.border();
                g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + 1, c);
                g.fill(r.x(), r.y() + r.h() - 1, r.x() + r.w(), r.y() + r.h(), c);
                g.fill(r.x(), r.y(), r.x() + 1, r.y() + r.h(), c);
                g.fill(r.x() + r.w() - 1, r.y(), r.x() + r.w(), r.y() + r.h(), c);
            }
        }
        t.card(g, width / 2 - 92, height / 2 - 46, 184, 86, t.panel(), t.border());
        g.centeredText(font, "\u2744 CUSTOMIZE HUD \u2744", width / 2, height / 2 - 39, t.accent());
        g.centeredText(font, "Profile " + VeloClient.layout.profile() + " \u2022 drag, scroll, shift-click", width / 2, height / 2 - 27, t.dim());
        t.card(g, width / 2 - 58, height / 2 - 15, 116, 30, 0x00000000, Hud.alpha(t.accent(), .45f));
        button(g, width / 2 - 55, height / 2 - 12, 110, 24, "\u2744 MAIN MENU", false, mx, my, () -> minecraft.gui.setScreen(new MenuScreen()));
        button(g, width / 2 - 55, height / 2 + 16, 53, 16, "Undo", false, mx, my, VeloClient.layout::undo);
        button(g, width / 2 + 2, height / 2 + 16, 53, 16, "Redo", false, mx, my, VeloClient.layout::redo);
        if (!selected.isEmpty()) toolbar(g, mx, my);
        // drawn last so the arrow is always on top and clickable
        for (Hud.Rect r : rects) {
            if (!r.has(mx, my) && !selected.contains(r.feature())) continue;
            Layout.Box b = box(r.feature());
            int ax = Math.min(r.x() + r.w(), width - 11);
            button(g, ax, r.y(), 11, 11, b.minimized() ? "+" : "-", false, mx, my, () -> edit(r.feature(), x -> x.minimized(!x.minimized())));
        }
    }

    private void toolbar(GuiGraphicsExtractor g, int mx, int my) {
        String[] labels = {"Size-", "Size+", "Fade", "Color", "Box", "Lock", "Left", "Top", "Reset", "Hide"};
        int w = Math.min(36, (width - 8) / labels.length), x = (width - w * labels.length) / 2, y = height - 22;
        for (int i = 0; i < labels.length; i++) {
            String a = labels[i];
            button(g, x + i * w, y, w - 1, 18, a, false, mx, my, () -> apply(a));
        }
    }

    private void apply(String action) {
        VeloClient.layout.checkpoint();
        Feature first = selected.iterator().next();
        for (Feature f : List.copyOf(selected)) {
            Layout.Box b = box(f);
            switch (action) {
                case "Size-" -> put(f, b.scale(b.scale() - .1f));
                case "Size+" -> put(f, b.scale(b.scale() + .1f));
                case "Fade" -> put(f, b.opacity(b.opacity() <= .3f ? 1 : b.opacity() - .2f));
                case "Color" -> put(f, b.color((b.color() + 1) % Theme.TEXT.length));
                case "Box" -> put(f, b.background(!b.background()));
                case "Lock" -> put(f, b.locked(!b.locked()));
                case "Left" -> put(f, b.at(box(first).x(), b.y()));
                case "Top" -> put(f, b.at(b.x(), box(first).y()));
                case "Reset" -> VeloClient.layout.reset(f.id);
                case "Hide" -> VeloClient.toggle(f);
                default -> { }
            }
        }
        if (action.equals("Hide")) selected.clear();
    }

    private Layout.Box box(Feature f) {
        int index = 0;
        for (Hud.Rect r : rects) { if (r.feature() == f) break; index++; }
        return Hud.box(f, index);
    }
    private void put(Feature f, Layout.Box b) { VeloClient.layout.put(f.id, b); }
    private void edit(Feature f, java.util.function.UnaryOperator<Layout.Box> change) {
        VeloClient.layout.checkpoint();
        put(f, change.apply(box(f)));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (click(e.x(), e.y())) return true;
        boolean shift = (e.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
        for (int i = rects.size() - 1; i >= 0; i--) {
            Hud.Rect r = rects.get(i);
            if (!r.has(e.x(), e.y())) continue;
            if (!shift) selected.clear();
            selected.add(r.feature());
            if (!box(r.feature()).locked()) {
                drag = r; moved = false;
                offX = e.x() - r.x(); offY = e.y() - r.y();
            }
            return true;
        }
        selected.clear();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (drag == null) return false;
        if (!moved) { VeloClient.layout.checkpoint(); moved = true; }
        int x = Layout.snap((int) (e.x() - offX), drag.w(), width, 5);
        int y = Layout.snap((int) (e.y() - offY), drag.h(), height, 5);
        put(drag.feature(), box(drag.feature()).at((float) x / width, (float) y / height));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        drag = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        for (Hud.Rect r : rects) {
            if (r.has(mx, my) && !box(r.feature()).locked()) {
                edit(r.feature(), b -> b.scale(b.scale() + (float) Math.signum(sy) * .1f));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (VeloClient.menuKey.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
