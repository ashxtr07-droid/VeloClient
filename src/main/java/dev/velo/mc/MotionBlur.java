package dev.velo.mc;

import net.minecraft.client.Minecraft;

public final class MotionBlur {
    static final int[] PERCENT = {20, 35, 50, 65, 80};
    private MotionBlur() {}

    static int strength() { return (int) VeloClient.config.getFloat("blur.strength", 2, 1, PERCENT.length); }

    /** 0 means off; otherwise which post effect to run. */
    public static int level() {
        if (VeloClient.config == null || Minecraft.getInstance().player == null) return 0;
        var f = VeloClient.registry.get("motionblur");
        return f != null && VeloClient.enabled(f) ? strength() : 0;
    }
}
