package dev.velo.mc;

import dev.velo.core.Feature;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Card artwork: vanilla item icons, so no textures of our own. */
final class Icons {
    private static final Map<String, ItemStack> CACHE = new HashMap<>();

    private Icons() {}

    static ItemStack of(Feature f) {
        return CACHE.computeIfAbsent(f.id, id -> {
            var own = Visuals.ICONS.get(id);
            ItemStack stack = own == null ? ItemStack.EMPTY : own.get();
            // gear slots change with what you wear, so they use a fixed picture here
            return new ItemStack(switch (id) {
                case "fps", "fpsboost" -> Items.FIREWORK_ROCKET;
                case "keys", "cps" -> Items.LEVER;
                case "coords", "waypoint", "setwaypoint", "guide" -> Items.FILLED_MAP;
                case "direction", "compass" -> Items.COMPASS;
                case "effects" -> Items.POTION;
                case "motionblur" -> Items.ENDER_EYE;
                case "zoom" -> Items.SPYGLASS;
                case "noparticles" -> Items.BLAZE_POWDER;
                case "helmet" -> Items.DIAMOND_HELMET;
                case "chest", "armorpanel", "armorpts" -> Items.DIAMOND_CHESTPLATE;
                case "legs" -> Items.DIAMOND_LEGGINGS;
                case "boots" -> Items.DIAMOND_BOOTS;
                case "health", "warnhp", "lowhpedge" -> Items.GOLDEN_APPLE;
                default -> stack.isEmpty() ? fallback(f.category) : stack.getItem();
            });
        });
    }

    private static Item fallback(Feature.Category c) {
        return switch (c) {
            case PVP -> Items.DIAMOND_SWORD;
            case HUD -> Items.ITEM_FRAME;
            case PERFORMANCE -> Items.REDSTONE;
            case VISUALS -> Items.PAINTING;
            case UTILITIES -> Items.CLOCK;
            case GAMEPLAY -> Items.IRON_PICKAXE;
            case SOCIAL -> Items.WRITABLE_BOOK;
            case ACCESSIBILITY -> Items.BELL;
        };
    }
}
