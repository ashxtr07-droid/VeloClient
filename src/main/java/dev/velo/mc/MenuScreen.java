package dev.velo.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.velo.core.Feature;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

final class MenuScreen extends BaseScreen {
    private static final String[] TABS = {"All", "Favorites", "Recent", "PvP", "HUD", "Performance", "Visuals", "Utilities", "Gameplay", "Social", "Accessibility", "Settings", "Profiles"};
    private static String tab = "All";
    private String search = "", message = "";
    private int scroll;
    private boolean binding;

    MenuScreen() { super("VeloClient"); }

    @Override
    void draw(GuiGraphicsExtractor g, int mx, int my) {
        Theme t = Theme.current();
        g.fill(0, 0, width, height, t.background());
        int side = 84, row = Math.max(12, Math.min(18, (height - 8) / TABS.length));
        for (int i = 0; i < TABS.length; i++) {
            String s = TABS[i];
            button(g, 4, 4 + i * row, side - 8, row - 1, s, s.equals(tab), mx, my, () -> { tab = s; scroll = 0; message = ""; });
        }
        g.text(font, search.isEmpty() ? "Type to search..." : "Search: " + search + "_", side + 4, 8, t.accent());
        button(g, width - 74, 3, 70, 16, "Edit HUD", false, mx, my, () -> minecraft.gui.setScreen(new HudEditorScreen()));
        if (tab.equals("Settings") && search.isEmpty()) settings(g, mx, my, side);
        else if (tab.equals("Profiles") && search.isEmpty()) profiles(g, mx, my, side);
        else list(g, mx, my, side);
    }

    private List<Feature> visible() {
        if (!search.isEmpty()) return VeloClient.registry.query(null, search);
        if (tab.equals("All")) return VeloClient.registry.query(null, "");
        if (tab.equals("Favorites")) return VeloClient.registry.query(null, "").stream().filter(f -> VeloClient.config.getBool("fav." + f.id, false)).toList();
        if (tab.equals("Recent")) {
            List<Feature> out = new ArrayList<>();
            for (String id : VeloClient.config.get("recent", "").split(",")) if (VeloClient.registry.get(id) != null) out.add(VeloClient.registry.get(id));
            return out;
        }
        return VeloClient.registry.query(Feature.Category.valueOf(tab.toUpperCase(java.util.Locale.ROOT)), "");
    }

    private void list(GuiGraphicsExtractor g, int mx, int my, int side) {
        Theme t = Theme.current();
        List<Feature> items = visible();
        int rowH = 26, top = 24, rows = Math.max(1, (height - top - 4) / rowH);
        scroll = Math.max(0, Math.min(scroll, items.size() - rows));
        int w = width - side - 6;
        for (int i = 0; i < rows && i + scroll < items.size(); i++) {
            Feature f = items.get(i + scroll);
            int y = top + i * rowH;
            boolean on = f.kind != Feature.Kind.ACTION && VeloClient.enabled(f);
            boolean fav = VeloClient.config.getBool("fav." + f.id, false);
            panel(g, side, y, w, rowH - 2, t.panel(), on ? t.accent() : t.border());
            g.text(font, f.name, side + 6, y + 3, t.text());
            g.text(font, font.plainSubstrByWidth(f.description, w - 76), side + 6, y + 14, t.dim());
            button(g, side + w - 66, y + 4, 18, 16, fav ? "\u2605" : "\u2606", false, mx, my, () -> { VeloClient.config.set("fav." + f.id, !fav); });
            button(g, side + w - 46, y + 4, 42, 16, f.kind == Feature.Kind.ACTION ? "Run" : on ? "ON" : "OFF", on, mx, my, () -> VeloClient.toggle(f));
        }
        if (items.isEmpty()) g.text(font, "Nothing here yet.", side + 6, top + 6, t.dim());
    }

    private void settings(GuiGraphicsExtractor g, int mx, int my, int side) {
        Theme t = Theme.current();
        int w = Math.min(220, width - side - 8);
        String key = binding ? "Press a key (Esc cancels)" : "Menu key: " + VeloClient.menuKey.getTranslatedKeyMessage().getString();
        button(g, side, 26, w, 18, key, binding, mx, my, () -> binding = true);
        button(g, side, 48, w, 18, "Reset menu key to Right Alt", false, mx, my, () -> bind(GLFW.GLFW_KEY_RIGHT_ALT));
        button(g, side, 70, w, 18, "Theme: " + t.name(), false, mx, my, () -> VeloClient.config.set("theme", ((int) VeloClient.config.getFloat("theme", 0, 0, Theme.ALL.length - 1) + 1) % Theme.ALL.length));
        g.text(font, "Also rebindable in Options > Controls.", side, 94, t.dim());
    }

    private void profiles(GuiGraphicsExtractor g, int mx, int my, int side) {
        Theme t = Theme.current();
        int w = Math.min(220, width - side - 8);
        for (int i = 1; i <= 3; i++) {
            String n = String.valueOf(i);
            button(g, side, 4 + i * 22, w, 18, "HUD layout profile " + n, n.equals(VeloClient.layout.profile()), mx, my, () -> VeloClient.layout.profile(n));
        }
        button(g, side, 92, w, 18, "Export all settings to clipboard", false, mx, my, () -> { minecraft.keyboardHandler.setClipboard(VeloClient.config.export()); message = "Copied."; });
        button(g, side, 114, w, 18, "Import settings from clipboard", false, mx, my, () -> {
            boolean ok = VeloClient.config.importText(minecraft.keyboardHandler.getClipboard());
            if (ok) VeloClient.layout.profile(VeloClient.config.get("profile", "1"));
            message = ok ? "Imported." : "Clipboard is not a VeloClient export.";
        });
        g.text(font, message, side, 138, t.dim());
    }

    private void bind(int code) {
        VeloClient.menuKey.setKey(InputConstants.Type.KEYSYM.getOrCreate(code));
        KeyMapping.resetMapping();
        minecraft.options.save();
        binding = false;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (binding) {
            if (e.key() == GLFW.GLFW_KEY_ESCAPE) binding = false;
            else bind(e.key());
            return true;
        }
        if (e.key() == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; return true; }
        if (VeloClient.menuKey.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (binding || search.length() >= 24) return false;
        search += e.codepointAsString();
        scroll = 0;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll -= (int) Math.signum(sy);
        return true;
    }
}
