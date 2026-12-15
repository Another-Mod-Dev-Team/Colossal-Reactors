package net.unfamily.colossal_reactors.block;

import net.minecraft.util.StringRepresentable;

/**
 * Turbine controller visuals: OFF (invalid), VALIDATING (boot), ON (running),
 * IDLE (valid but redstone-gated — off texture, still formed).
 */
public enum TurbineVisualState implements StringRepresentable {
    OFF("off"),
    VALIDATING("validating"),
    ON("on"),
    IDLE("idle");

    private final String name;

    TurbineVisualState(String name) {
        this.name = name;
    }

    /** Formed multiblock (running or redstone-gated idle). */
    public boolean isFormed() {
        return this == ON || this == IDLE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
