package dev.velo.mc;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Gradients and flat fills only: no blur, shaders or textures. */
record Theme(String name, int background, int panel, int border, int accent, int on, int text, int dim) {
    static final Theme[] ALL = {
            new Theme("Black Ice", 0xD0000000, 0xE80C0E12, 0xFF262C36, 0xFF8FDCFF, 0xFF2B8FC4, 0xFFFFFFFF, 0xFF8C96A6),
            new Theme("Frost", 0xD0081020, 0xE8132442, 0xFF34507C, 0xFF7FDBFF, 0xFF2FA8D8, 0xFFF2F8FF, 0xFF93ABCB),
            new Theme("Aurora", 0xD00D0B22, 0xE81D1942, 0xFF4B4488, 0xFFC3B5FF, 0xFF7D69E0, 0xFFF6F4FF, 0xFFAEA6D2),
            new Theme("Glacier", 0xD005181E, 0xE80E2E36, 0xFF2C6470, 0xFF8FF5E8, 0xFF1FA697, 0xFFF0FFFD, 0xFF93BFC0),
            new Theme("Silver", 0xD0101216, 0xE8232730, 0xFF4E5666, 0xFFE4ECF7, 0xFF66789A, 0xFFFFFFFF, 0xFFAAB2C0),
            new Theme("Low Resource", 0xFF000000, 0xFF151515, 0xFF666666, 0xFFFFFFFF, 0xFF2E7D32, 0xFFFFFFFF, 0xFFBBBBBB),
            new Theme("Midnight Ice", 0xE0020610, 0xF00A1326, 0xFF1F3A66, 0xFF4DA8FF, 0xFF1F6FD6, 0xFFE8F1FF, 0xFF7F93B5),
            new Theme("Sakura Frost", 0xD01C0E1C, 0xE8351C36, 0xFF70436C, 0xFFFFB3D9, 0xFFD45C9C, 0xFFFFF2F9, 0xFFCBA4BD),
    };
    static final int[] TEXT = {0, 0xFFFFFFFF, 0xFF7FDBFF, 0xFFC3B5FF, 0xFFC7D0DC, 0xFF8DF5A3, 0xFFFFD86B, 0xFFFF8080};

    static Theme current() {
        int i = (int) VeloClient.config.getFloat("theme", 0, 0, ALL.length - 1);
        return ALL[i];
    }

    boolean flat() { return name.equals("Low Resource"); }

    /** Rounded panel with a soft top highlight. */
    void card(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
        g.fill(x + 2, y, x + w - 2, y + 1, edge);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, edge);
        g.fill(x, y + 2, x + 1, y + h - 2, edge);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, edge);
        g.fill(x + 1, y + 1, x + 2, y + 2, edge);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, edge);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, edge);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, edge);
        g.fill(x + 2, y + 1, x + w - 2, y + h - 1, fill);
        g.fill(x + 1, y + 2, x + 2, y + h - 2, fill);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, fill);
        if (!flat()) g.fillGradient(x + 2, y + 1, x + w - 2, y + h / 2, 0x18FFFFFF, 0x00FFFFFF);
    }
}
