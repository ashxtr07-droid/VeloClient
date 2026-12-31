package dev.velo.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.velo.core.Config;
import dev.velo.core.Feature;
import dev.velo.core.Layout;
import dev.velo.core.Registry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class VeloClient implements ClientModInitializer {
    static final Registry registry = new Registry();
    static Config config;
    static Layout layout;
    static KeyMapping menuKey;
    static Features features;
    static KeyMapping zoomKey;

    @Override
    public void onInitializeClient() {
        config = new Config(FabricLoader.getInstance().getConfigDir().resolve("veloclient.properties"));
        layout = new Layout(config);
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("veloclient", "main"));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.veloclient.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_ALT, category));
        zoomKey = key(category, "zoom", GLFW.GLFW_KEY_C);
        KeyMapping waypointKey = key(category, "waypoint", InputConstants.UNKNOWN.getValue());
        KeyMapping copyKey = key(category, "copycoords", InputConstants.UNKNOWN.getValue());
        KeyMapping watchKey = key(category, "stopwatch", InputConstants.UNKNOWN.getValue());
        features = Features.register(registry);
        Feature zoom = registry.add(new Feature("zoom", "Zoom", "Hold the zoom key (C) to narrow your view.", Feature.Category.UTILITIES, Feature.Kind.TOGGLE));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            zoom(mc, enabled(zoom) && zoomKey.isDown() && mc.gui.screen() == null);
            while (waypointKey.consumeClick()) toggle(registry.get("setwaypoint"));
            while (copyKey.consumeClick()) toggle(registry.get("copycoords"));
            while (watchKey.consumeClick()) toggle(registry.get("stopwatchtoggle"));
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("veloclient", "hud"), (g, delta) -> {
            features.sampleClicks();
            if (Minecraft.getInstance().gui.screen() instanceof HudEditorScreen) return;
            Hud.draw(g, false);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            features.tick();
            while (menuKey.consumeClick()) {
                if (mc.gui.screen() == null) mc.gui.setScreen(new HudEditorScreen());
            }
        });
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> zoom(mc, false));
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { zoom(mc, false); config.save(); });
    }

    private static KeyMapping key(KeyMapping.Category category, String name, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.veloclient." + name, InputConstants.Type.KEYSYM, code, category));
    }

    /** Narrows the FOV setting while held. The old value is stored so a crash cannot leave it stuck. */
    private static void zoom(Minecraft mc, boolean on) {
        String saved = config.get("zoomfov", "");
        if (on && saved.isEmpty()) {
            config.set("zoomfov", mc.options.fov().get());
            config.save();
            mc.options.fov().set(30);
        } else if (!on && !saved.isEmpty()) {
            mc.options.fov().set((int) config.getFloat("zoomfov", 70, 30, 110));
            config.set("zoomfov", "");
        }
    }

    static boolean enabled(Feature f) { return config.getBool("on." + f.id, f.id.equals("fps") || f.id.equals("coords") || f.id.equals("zoom")); }

    static void toggle(Feature f) {
        recent(f);
        Hud.invalidate();
        if (f.kind == Feature.Kind.ACTION) { if (f.action != null) f.action.run(); return; }
        boolean now = !enabled(f);
        config.set("on." + f.id, now);
        Runnable r = now ? f.onEnable : f.onDisable;
        if (r != null) {
            r.run();
            Minecraft.getInstance().options.save();
        }
        config.save();
    }

    static void recent(Feature f) {
        StringBuilder s = new StringBuilder(f.id);
        int n = 1;
        for (String id : config.get("recent", "").split(",")) if (!id.isEmpty() && !id.equals(f.id) && n++ < 10) s.append(',').append(id);
        config.set("recent", s);
    }
}
