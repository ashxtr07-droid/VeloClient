package dev.velo.mc;

public final class Particles {
    private Particles() {}

    public static boolean hidden() {
        if (VeloClient.config == null) return false;
        return VeloClient.config.getBool("on.fpsboost", false) || VeloClient.config.getBool("on.noparticles", false);
    }
}
