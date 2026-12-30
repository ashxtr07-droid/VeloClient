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

    @Override
    public void onInitializeClient() {
        config = new Config(FabricLoader.getInstance().getConfigDir().resolve("veloclient.properties"));
        layout = new Layout(config);
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("veloclient", "main"));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.veloclient.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_ALT, category));
        features = Features.register(registry);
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
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> config.save());
    }

    static boolean enabled(Feature f) { return config.getBool("on." + f.id, f.id.equals("fps") || f.id.equals("coords")); }

    static void toggle(Feature f) {
        recent(f);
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
