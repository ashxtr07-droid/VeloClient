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
    private Feature tip;
    private String search = "", message = "";
    private int scroll, columns = 1;
    private boolean binding;
    private record CardRect(int x, int y, int w, int h, Feature feature) {}
    private final List<CardRect> cards = new ArrayList<>();

    MenuScreen() { super("VeloClient"); }


    @Override
    void draw(GuiGraphicsExtractor g, int mx, int my) {
        cards.clear();
        Theme t = Theme.current();
        g.fill(0, 0, width, height, 0x90000000);
        int pw = Math.min(width - 12, 452), ph = height - 12;
        int px = (width - pw) / 2, py = 6;
        t.card(g, px, py, pw, ph, 0xF00B0D11, 0xFF1C212B);
        // title bar
        g.text(font, "\u2744 VELOCLIENT", px + 10, py + 9, t.accent());
        int right = px + pw - 6;
        button(g, right - 16, py + 5, 16, 16, "x", false, mx, my, this::onClose);
        button(g, right - 66, py + 5, 46, 16, "Edit HUD", false, mx, my, () -> minecraft.gui.setScreen(new HudEditorScreen()));
        button(g, right - 120, py + 5, 50, 16, "Settings", tab.equals("Settings"), mx, my, () -> select("Settings"));
        button(g, right - 170, py + 5, 46, 16, "Profiles", tab.equals("Profiles"), mx, my, () -> select("Profiles"));
        // category pills, wrapping when the window is narrow
        int x = px + 8, y = py + 26;
        for (int i = 0; i < TABS.length - 2; i++) {
            String name = TABS[i];
            int w = font.width(name) + 12;
            if (x + w > px + pw - 8) { x = px + 8; y += 15; }
            button(g, x, y, w, 13, name, name.equals(tab), mx, my, () -> select(name));
            x += w + 3;
        }
        y += 17;
        t.card(g, px + 8, y, pw - 16, 15, 0xFF14171D, search.isEmpty() ? 0xFF1C212B : t.accent());
        g.text(font, search.isEmpty() ? "Search " + VeloClient.registry.all().size() + " features..." : search + "_", px + 14, y + 4, search.isEmpty() ? t.dim() : t.text());
        y += 19;
        if (tab.equals("Settings") && search.isEmpty()) settings(g, mx, my, px + 8, y);
        else if (tab.equals("Profiles") && search.isEmpty()) profiles(g, mx, my, px + 8, y);
        else grid(g, mx, my, px + 8, y, pw - 16, py + ph - 6 - y);
    }

    private void select(String name) { tab = name; scroll = 0; search = ""; message = ""; }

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

    private void grid(GuiGraphicsExtractor g, int mx, int my, int left, int top, int area, int space) {
        Theme t = Theme.current();
        List<Feature> items = visible();
        columns = Math.max(2, Math.min(4, area / 102));
        int cardW = (area - 6 - (columns - 1) * 4) / columns;
        int cardH = space >= 160 ? 76 : 62;
        int rows = Math.max(1, (space + 4) / (cardH + 4));
        int totalRows = (items.size() + columns - 1) / columns;
        scroll = Math.max(0, Math.min(scroll, totalRows - rows));
        for (int i = scroll * columns; i < items.size() && i < (scroll + rows) * columns; i++) {
            Feature f = items.get(i);
            int n = i - scroll * columns;
            int x = left + n % columns * (cardW + 4), y = top + n / columns * (cardH + 4);
            boolean action = f.kind == Feature.Kind.ACTION;
            boolean on = !action && VeloClient.enabled(f);
            boolean fav = VeloClient.config.getBool("fav." + f.id, false);
            boolean settings = FeatureSettingsScreen.has(f);
            boolean hover = mx >= x && my >= y && mx < x + cardW && my < y + cardH;
            t.card(g, x, y, cardW, cardH, hover ? 0xFF1A1F28 : 0xFF12151B, hover ? t.accent() : 0xFF1E232D);
            cards.add(new CardRect(x, y, cardW, cardH, f));
            g.text(font, font.plainSubstrByWidth(f.name, cardW - 22), x + 6, y + 6, on || action ? t.text() : t.dim());
            g.text(font, "\u2665", x + cardW - 12, y + 6, fav ? 0xFFFF5C7A : 0xFF4A505C);
            area(x + cardW - 16, y + 2, 14, 14, () -> VeloClient.config.set("fav." + f.id, !fav));
            // big icon in the middle
            float scale = cardH >= 76 ? 2f : 1.25f;
            g.pose().pushMatrix();
            g.pose().translate(x + cardW / 2f - 8 * scale, y + 17);
            g.pose().scale(scale);
            g.item(Icons.of(f), 0, 0);
            g.pose().popMatrix();
            int by = y + cardH - 18;
            t.card(g, x + 4, by, 15, 14, 0xFF1C212B, 0xFF1C212B);
            g.text(font, "\u2699", x + 8, by + 3, settings ? t.text() : 0xFF4A505C);
            if (settings) area(x + 4, by, 15, 14, () -> open(f));
            int bw = cardW - 27;
            t.card(g, x + 22, by, bw, 14, action ? 0xFF16344A : on ? 0xFF17461F : 0xFF1C212B, action ? t.on() : on ? 0xFF2E8B3D : 0xFF1C212B);
            String label = action ? "Run" : on ? "Enabled" : "Disabled";
            g.text(font, label, x + 22 + (bw - font.width(label)) / 2, by + 3, action ? t.text() : on ? 0xFF6EE787 : t.dim());
            area(x + 22, by, bw, 14, () -> VeloClient.toggle(f));
            if (hover) tip = f;
        }
        if (items.isEmpty()) g.text(font, "Nothing here yet.", left + 2, top + 6, t.dim());
        if (totalRows > rows) {
            int barH = Math.max(12, space * rows / totalRows);
            int y = top + (space - barH) * scroll / (totalRows - rows);
            g.fill(left + area - 3, y, left + area - 1, y + barH, t.accent());
        }
        if (tip != null) g.setTooltipForNextFrame(font, font.split(net.minecraft.network.chat.Component.literal(tip.description), 160), mx, my);
        tip = null;
    }

    private void open(Feature f) { minecraft.gui.setScreen(new FeatureSettingsScreen(f)); }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean doubleClick) {
        if (e.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            for (CardRect c : cards) {
                if (e.x() >= c.x() && e.y() >= c.y() && e.x() < c.x() + c.w() && e.y() < c.y() + c.h() && FeatureSettingsScreen.has(c.feature())) {
                    open(c.feature());
                    return true;
                }
            }
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    private void settings(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
        Theme t = Theme.current();
        String key = binding ? "Press a key (Esc cancels)" : "Menu key: " + VeloClient.menuKey.getTranslatedKeyMessage().getString();
        button(g, x, y, 230, 18, key, binding, mx, my, () -> binding = true);
        button(g, x, y + 22, 230, 18, "Reset menu key to Right Alt", false, mx, my, () -> bind(GLFW.GLFW_KEY_RIGHT_ALT));
        button(g, x, y + 44, 230, 18, "Theme: " + t.name(), false, mx, my, () -> VeloClient.config.set("theme", ((int) VeloClient.config.getFloat("theme", 0, 0, Theme.ALL.length - 1) + 1) % Theme.ALL.length));
        g.text(font, "Other keys: Options > Controls.", x, y + 68, t.dim());
    }

    private void profiles(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
        for (int i = 1; i <= 3; i++) {
            String n = String.valueOf(i);
            button(g, x, y + (i - 1) * 19, 230, 16, "HUD layout profile " + n, n.equals(VeloClient.layout.profile()), mx, my, () -> VeloClient.layout.profile(n));
        }
        button(g, x, y + 61, 230, 16, "Export settings to clipboard", false, mx, my, () -> { minecraft.keyboardHandler.setClipboard(VeloClient.config.export()); message = "Copied."; });
        button(g, x, y + 80, 230, 16, "Import settings from clipboard", false, mx, my, () -> {
            boolean ok = VeloClient.config.importText(minecraft.keyboardHandler.getClipboard());
            if (ok) VeloClient.layout.profile(VeloClient.config.get("profile", "1"));
            message = ok ? "Imported." : "Clipboard is not a VeloClient export.";
        });
        g.text(font, message, x, y + 100, Theme.current().dim());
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
