package dev.velo.mc;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Game-side drawing data, kept out of the pure core. */
final class Visuals {
    record Panel(java.util.function.IntSupplier width, java.util.function.IntSupplier height, boolean card, Consumer<GuiGraphicsExtractor> draw) {}
    /** Item shown beside a HUD element. */
    static final Map<String, Supplier<ItemStack>> ICONS = new HashMap<>();
    /** HUD elements that draw items instead of text. */
    static final Map<String, Panel> PANELS = new HashMap<>();
    /** Full-screen or crosshair overlays. */
    static final Map<String, Consumer<GuiGraphicsExtractor>> OVERLAYS = new HashMap<>();
}
