package dev.velo.mc;

/** Flat colors only: no blur, shaders or textures. */
record Theme(String name, int background, int panel, int border, int accent, int on, int text, int dim) {
    static final Theme[] ALL = {
            new Theme("Frost", 0xC00B1426, 0xF0132240, 0xFF5B7FB0, 0xFF7FDBFF, 0xFF3FB8E0, 0xFFF2F8FF, 0xFFA9BDD8),
            new Theme("Aurora", 0xC0100E26, 0xF01D1A40, 0xFF7A72B8, 0xFFC3B5FF, 0xFF8B7BE8, 0xFFF6F4FF, 0xFFBDB6DC),
            new Theme("Glacier", 0xC0081C22, 0xF00F2E36, 0xFF4F9CA8, 0xFF9FF3EA, 0xFF2FB9AA, 0xFFF0FFFD, 0xFFA5CCCC),
            new Theme("Silver", 0xC015171C, 0xF022262E, 0xFF8C96A8, 0xFFDDE6F2, 0xFF7C8BA5, 0xFFFFFFFF, 0xFFB9C0CC),
            new Theme("Low Resource", 0xFF000000, 0xFF151515, 0xFF666666, 0xFFFFFFFF, 0xFF2E7D32, 0xFFFFFFFF, 0xFFBBBBBB),
    };
    /** HUD text colors selectable per element; index 0 follows the theme. */
    static final int[] TEXT = {0, 0xFFFFFFFF, 0xFF7FDBFF, 0xFFC3B5FF, 0xFFC7D0DC, 0xFF8DF5A3, 0xFFFFD86B, 0xFFFF8080};

    static Theme current() {
        int i = (int) VeloClient.config.getFloat("theme", 0, 0, ALL.length - 1);
        return ALL[i];
    }
}
