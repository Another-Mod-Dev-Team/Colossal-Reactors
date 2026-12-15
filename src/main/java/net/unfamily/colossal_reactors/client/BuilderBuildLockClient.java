package net.unfamily.colossal_reactors.client;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.unfamily.colossal_reactors.network.BuilderBuildLockPayload;
import org.jetbrains.annotations.Nullable;

/** Client mirror of the global builder construction lock. */
public final class BuilderBuildLockClient {

    private static volatile boolean active;
    private static volatile BlockPos pos = BlockPos.ZERO;
    private static volatile boolean reactor = true;
    private static volatile int progressPercent;
    private static volatile int sizeW;
    private static volatile int sizeH;
    private static volatile int sizeD;

    private BuilderBuildLockClient() {}

    public static void apply(BuilderBuildLockPayload packet) {
        if (packet == null || !packet.active()) {
            clear();
            return;
        }
        active = true;
        pos = packet.pos().immutable();
        reactor = packet.reactor();
        progressPercent = packet.progressPercent();
        sizeW = packet.sizeW();
        sizeH = packet.sizeH();
        sizeD = packet.sizeD();
    }

    public static void clear() {
        active = false;
        pos = BlockPos.ZERO;
        reactor = true;
        progressPercent = 0;
        sizeW = 0;
        sizeH = 0;
        sizeD = 0;
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean isHeldBy(BlockPos builderPos) {
        return active && builderPos != null && pos.equals(builderPos.immutable());
    }

    /** Another builder holds the lock (this one cannot start Build). */
    public static boolean blocks(BlockPos selfPos) {
        return active && selfPos != null && !pos.equals(selfPos.immutable());
    }

    public static Component busyTooltip() {
        String typeKey = reactor
                ? "gui.colossal_reactors.builder.build.busy.type.reactor"
                : "gui.colossal_reactors.builder.build.busy.type.turbine";
        return Component.translatable(
                "gui.colossal_reactors.builder.build.busy",
                Component.translatable(typeKey),
                progressPercent,
                sizeW,
                sizeH,
                sizeD);
    }

    public static @Nullable BlockPos holderPos() {
        return active ? pos : null;
    }
}
