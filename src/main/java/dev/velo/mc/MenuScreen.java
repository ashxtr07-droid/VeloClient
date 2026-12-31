package dev.velo.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.velo.core.Feature;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

final class MenuScreen extends BaseScreen {
    private static final String[] TABS = {"All", "Favorites", "Recent", "PvP", "HUD", "Performance", "Visuals", "Utilities", "Gameplay", "Social", "Accessibility", "Settings", "Profiles"};
    private static final Item[] ICONS = {Items.SNOWBALL, Items.NETHER_STAR, Items.CLOCK, Items.DIAMOND_SWORD, Items.MAP, Items.REDSTONE,
            Items.SPYGLASS, Items.COMPASS, Items.IRON_PICKAXE, Items.WRITABLE_BOOK, Items.BELL, Items.COMPARATOR, Items.BOOKSHELF};
    private static String tab = "All";
    private final long opened = System.currentTimeMillis();
    private String search = "", message = "";
    private int scroll, columns = 1;
    private boolean binding;
    private record CardRect(int x, int y, int w, int h, Feature feature) {}
    private final List<CardRect> cards = new ArrayList<>();

    MenuScreen() { super("VeloClient"); }

    private static boolean motion() { return !VeloClient.config.getBool("reducemotion", false) && !Theme.current().flat(); }

    @Override
    void draw(GuiGraphicsExtractor g, int mx, int my) {
        cards.clear();
        Theme t = Theme.current();
        g.fillGradient(0, 0, width, height, t.background(), t.flat() ? t.background() : Hud.alpha(t.on(), .55f));
        if (motion()) snow(g);
        // header
        g.fill(0, 0, width, 24, t.panel());
        g.fill(0, 24, width, 25, t.accent());
        g.text(font, "\u2744 VELOCLIENT", 8, 8, t.accent());
        int boxX = 96, boxW = Math.max(60, width - boxX - 84);
        t.card(g, boxX, 4, boxW, 16, 0x60000000, search.isEmpty() ? t.border() : t.accent());
        g.text(font, search.isEmpty() ? "Search " + VeloClient.registry.all().size() + " features..." : search + "_", boxX + 6, 8, search.isEmpty() ? t.dim() : t.text());
        button(g, width - 78, 4, 72, 16, "Edit HUD", false, mx, my, () -> minecraft.gui.setScreen(new HudEditorScreen()));
        // sidebar
        boolean wide = width >= 360;
        int side = wide ? 104 : 26, row = Math.max(12, Math.min(20, (height - 30) / TABS.length));
        for (int i = 0; i < TABS.length; i++) {
            String s = TABS[i];
            int y = 28 + i * row;
            boolean active = s.equals(tab), hover = mx < side && my >= y && my < y + row;
            if (active || hover) t.card(g, 3, y, side - 6, row, active ? t.on() : t.panel(), active ? t.accent() : t.border());
            g.pose().pushMatrix();
            g.pose().translate(7, y + (row - 12) / 2f);
            g.pose().scale(.75f);
            g.item(new ItemStack(ICONS[i]), 0, 0);
            g.pose().popMatrix();
            if (wide) g.text(font, s, 24, y + (row - 8) / 2, active ? t.text() : t.dim());
            area(3, y, side - 6, row, () -> { tab = s; scroll = 0; search = ""; message = ""; });
        }
        if (tab.equals("Settings") && search.isEmpty()) settings(g, mx, my, side);
        else if (tab.equals("Profiles") && search.isEmpty()) profiles(g, mx, my, side);
        else grid(g, mx, my, side);
    }

    /** Twenty-four tiny flakes: a few fills per frame, no particle engine. */
    private void snow(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < 24; i++) {
            int x = (int) ((i * 97L + now / (90 + i % 5 * 20)) % Math.max(1, width));
            int y = (int) ((i * 53L + now / (35 + i % 7 * 6)) % Math.max(1, height));
            int size = i % 6 == 0 ? 2 : 1;
            g.fill(x, y, x + size, y + size, 0x50FFFFFF);
        }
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

    private void grid(GuiGraphicsExtractor g, int mx, int my, int side) {
        Theme t = Theme.current();
        List<Feature> items = visible();
        int area = width - side - 10;
        columns = Math.max(1, Math.min(3, area / 150));
        int cardW = (area - (columns - 1) * 4) / columns, cardH = 44, top = 30;
        int rows = Math.max(1, (height - top - 4) / (cardH + 4));
        int totalRows = (items.size() + columns - 1) / columns;
        scroll = Math.max(0, Math.min(scroll, totalRows - rows));
        int slide = motion() ? Math.max(0, (int) (10 - (System.currentTimeMillis() - opened) / 14)) : 0;
        Feature tip = null;
        for (int i = scroll * columns; i < items.size() && i < (scroll + rows) * columns; i++) {
            Feature f = items.get(i);
            int n = i - scroll * columns;
            int x = side + n % columns * (cardW + 4), y = top + n / columns * (cardH + 4) + slide;
            boolean action = f.kind == Feature.Kind.ACTION;
            boolean on = !action && VeloClient.enabled(f);
            boolean fav = VeloClient.config.getBool("fav." + f.id, false);
            boolean hover = mx >= x && my >= y && mx < x + cardW && my < y + cardH;
            t.card(g, x, y, cardW, cardH, t.panel(), hover ? t.accent() : on ? t.on() : t.border());
            cards.add(new CardRect(x, y, cardW, cardH, f));
            if (on) g.fill(x + 1, y + 4, x + 3, y + cardH - 4, t.accent());
            g.text(font, font.plainSubstrByWidth(f.name, cardW - 26), x + 7, y + 6, t.text());
            g.text(font, font.plainSubstrByWidth(f.description, cardW - 12), x + 7, y + 18, t.dim());
            boolean settings = FeatureSettingsScreen.has(f);
            g.text(font, settings ? "\u2699 right-click" : f.category.name(), x + 7, y + 31, Hud.alpha(t.accent(), .6f));
            if (settings) area(x + 4, y + 28, Math.max(20, cardW - 50), 14, () -> open(f));
            g.text(font, fav ? "\u2605" : "\u2606", x + cardW - 14, y + 6, fav ? 0xFFFFD86B : t.dim());
            area(x + cardW - 18, y + 2, 16, 16, () -> VeloClient.config.set("fav." + f.id, !fav));
            if (action) button(g, x + cardW - 40, y + cardH - 17, 34, 13, "Run", false, mx, my, () -> VeloClient.toggle(f));
            else toggle(g, x + cardW - 32, y + cardH - 16, on, () -> VeloClient.toggle(f));
            if (hover && font.width(f.description) > cardW - 12) tip = f;
        }
        if (items.isEmpty()) g.text(font, "Nothing here yet.", side + 6, top + 8, t.dim());
        if (totalRows > rows) {
            int trackH = height - top - 4, barH = Math.max(12, trackH * rows / totalRows);
            int y = top + (trackH - barH) * scroll / (totalRows - rows);
            g.fill(width - 4, y, width - 2, y + barH, t.accent());
        }
        if (tip != null) g.setTooltipForNextFrame(font, net.minecraft.network.chat.Component.literal(tip.description), mx, my);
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

    private void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, Runnable run) {
        Theme t = Theme.current();
        t.card(g, x, y, 26, 12, on ? t.on() : 0x80000000, on ? t.accent() : t.border());
        int knob = on ? x + 15 : x + 2;
        g.fill(knob, y + 2, knob + 9, y + 10, on ? t.text() : t.dim());
        area(x, y, 26, 12, run);
    }

    private void settings(GuiGraphicsExtractor g, int mx, int my, int side) {
        Theme t = Theme.current();
        int w = Math.min(230, width - side - 8);
        String key = binding ? "Press a key (Esc cancels)" : "Menu key: " + VeloClient.menuKey.getTranslatedKeyMessage().getString();
        button(g, side, 32, w, 20, key, binding, mx, my, () -> binding = true);
        button(g, side, 56, w, 20, "Reset menu key to Right Alt", false, mx, my, () -> bind(GLFW.GLFW_KEY_RIGHT_ALT));
        button(g, side, 80, w, 20, "Theme: " + t.name(), false, mx, my, () -> VeloClient.config.set("theme", ((int) VeloClient.config.getFloat("theme", 0, 0, Theme.ALL.length - 1) + 1) % Theme.ALL.length));
        boolean reduced = VeloClient.config.getBool("reducemotion", false);
        button(g, side, 104, w, 20, "Animations: " + (reduced ? "OFF" : "ON"), false, mx, my, () -> VeloClient.config.set("reducemotion", !reduced));
        g.text(font, "Other keys: Options > Controls.", side, 130, t.dim());
    }

    private void profiles(GuiGraphicsExtractor g, int mx, int my, int side) {
        Theme t = Theme.current();
        int w = Math.min(230, width - side - 8);
        for (int i = 1; i <= 3; i++) {
            String n = String.valueOf(i);
            button(g, side, 8 + i * 24, w, 20, "HUD layout profile " + n, n.equals(VeloClient.layout.profile()), mx, my, () -> VeloClient.layout.profile(n));
        }
        button(g, side, 108, w, 20, "Export settings to clipboard", false, mx, my, () -> { minecraft.keyboardHandler.setClipboard(VeloClient.config.export()); message = "Copied."; });
        button(g, side, 132, w, 20, "Import settings from clipboard", false, mx, my, () -> {
            boolean ok = VeloClient.config.importText(minecraft.keyboardHandler.getClipboard());
            if (ok) VeloClient.layout.profile(VeloClient.config.get("profile", "1"));
            message = ok ? "Imported." : "Clipboard is not a VeloClient export.";
        });
        g.text(font, message, side, 158, t.dim());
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
