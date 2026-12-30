package dev.velo.core;

import java.util.function.Supplier;

/** One toggleable feature. HUD features supply lines; an empty array means "draw nothing". */
public final class Feature {
    public enum Category { PVP, HUD, PERFORMANCE, VISUALS, UTILITIES, GAMEPLAY, SOCIAL, ACCESSIBILITY }
    public enum Kind { HUD, TOGGLE, ACTION }

    public final String id, name, description;
    public final Category category;
    public final Kind kind;
    public Supplier<String[]> lines;
    public Runnable onEnable, onDisable, action, onTick;

    public Feature(String id, String name, String description, Category category, Kind kind) {
        this.id = id; this.name = name; this.description = description;
        this.category = category; this.kind = kind;
    }
}
