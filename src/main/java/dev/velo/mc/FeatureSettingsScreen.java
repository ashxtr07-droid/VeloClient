package dev.velo.mc;

import dev.velo.core.Feature;
import dev.velo.core.Layout;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class FeatureSettingsScreen extends BaseScreen {
    private final Feature feature;

    FeatureSettingsScreen(Feature feature) {
        super(feature.name);
        this.feature = feature;
    }

    static boolean has(Feature f) { return f.kind == Feature.Kind.HUD || f.id.equals("motionblur"); }

    private void edit(UnaryOperator<Layout.Box> change) {
        VeloClient.layout.checkpoint();
        VeloClient.layout.put(feature.id, change.apply(box()));
    }
    private Layout.Box box() { return VeloClient.layout.get(feature.id, .01f, .02f); }

    @Override
    void draw(GuiGraphicsExtractor g, int mx, int my) {
        Theme t = Theme.current();
        g.fill(0, 0, width, height, t.background());
        int w = 210, x = (width - w) / 2, y = Math.max(8, height / 2 - 90);
        t.card(g, x - 10, y - 6, w + 20, 180, t.panel(), t.accent());
        g.centeredText(font, "\u2744 " + feature.name, width / 2, y + 2, t.accent());
        int row = y + 18;
        button(g, x, row, w, 18, VeloClient.enabled(feature) ? "Enabled" : "Disabled", VeloClient.enabled(feature), mx, my, () -> VeloClient.toggle(feature));
        row += 22;
        if (feature.id.equals("motionblur")) {
            int s = MotionBlur.strength();
            button(g, x, row, 40, 18, "-", false, mx, my, () -> VeloClient.config.set("blur.strength", Math.max(1, s - 1)));
            g.centeredText(font, "Strength " + MotionBlur.PERCENT[s - 1] + "%", width / 2, row + 5, t.text());
            button(g, x + w - 40, row, 40, 18, "+", false, mx, my, () -> VeloClient.config.set("blur.strength", Math.min(MotionBlur.PERCENT.length, s + 1)));
            row += 22;
        } else {
            Layout.Box b = box();
            row = stepper(g, x, row, w, mx, my, "Size " + Math.round(b.scale() * 100) + "%", v -> v.scale(v.scale() - .1f), v -> v.scale(v.scale() + .1f));
            row = stepper(g, x, row, w, mx, my, "Opacity " + Math.round(b.opacity() * 100) + "%", v -> v.opacity(v.opacity() - .1f), v -> v.opacity(v.opacity() + .1f));
            if (feature.id.equals("keys")) {
                button(g, x, row, w, 18, "Colors: " + Widgets.KEY_STYLES[Widgets.keyStyle()], false, mx, my,
                        () -> VeloClient.config.set("keys.style", (Widgets.keyStyle() + 1) % Widgets.KEY_STYLES.length));
                row += 22;
            } else {
                button(g, x, row, w, 18, "Next text color", false, mx, my, () -> edit(v -> v.color((v.color() + 1) % Theme.TEXT.length)));
                row += 22;
                button(g, x, row, w, 18, "Background: " + (b.background() ? "ON" : "OFF"), false, mx, my, () -> edit(v -> v.background(!v.background())));
                row += 22;
            }
            button(g, x, row, w, 18, "Reset", false, mx, my, () -> VeloClient.layout.reset(feature.id));
            row += 22;
        }
        button(g, x, y + 150, w, 18, "Back", false, mx, my, () -> minecraft.gui.setScreen(new MenuScreen()));
    }

    private int stepper(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, String label, UnaryOperator<Layout.Box> less, UnaryOperator<Layout.Box> more) {
        button(g, x, y, 40, 18, "-", false, mx, my, () -> edit(less));
        g.centeredText(font, label, x + w / 2, y + 5, Theme.current().text());
        button(g, x + w - 40, y, 40, 18, "+", false, mx, my, () -> edit(more));
        return y + 22;
    }
}
