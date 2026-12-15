package net.unfamily.colossal_reactors.block;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * Screen state: OFF (invalid, player must click), VALIDATING (boot texture),
 * ON (valid and running), IDLE (valid but redstone-gated off — off texture, still formed).
 */
public enum ControllerState implements StringRepresentable {
    OFF("off"),
    VALIDATING("validating"),
    ON("on"),
    IDLE("idle");

    private final String name;

    ControllerState(String name) {
        this.name = name;
    }

    /** Formed multiblock (running or redstone-gated idle). */
    public boolean isFormed() {
        return this == ON || this == IDLE;
    }

    @Override
    @NotNull
    public String getSerializedName() {
        return name;
    }
}
