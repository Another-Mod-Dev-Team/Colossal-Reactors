package net.unfamily.colossal_reactors.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.unfamily.colossal_reactors.blockentity.ReactorBuilderBlockEntity;
import net.unfamily.colossal_reactors.blockentity.TurbineBuilderBlockEntity;
import net.unfamily.colossal_reactors.network.BuilderBuildLockPayload;
import org.jetbrains.annotations.Nullable;

/**
 * Global server lock: only one reactor/turbine builder may physically construct at a time.
 * An unloaded / unchunked holder does not block others. A holder that stops making progress
 * (typically waiting on buffer resources) yields the lock so another builder can start.
 */
public final class BuilderBuildLock {

    /**
     * No build-cursor/stage change for this long → resource-stalled (waiting on buffer).
     * Must not use integer %: large builds can stay on the same percent for many ticks while placing.
     */
    private static final int STALL_TICKS = 40;

    public record Snapshot(
            boolean active,
            BlockPos pos,
            ResourceKey<Level> dimension,
            boolean reactor,
            int progressPercent,
            int sizeW,
            int sizeH,
            int sizeD
    ) {
        public static Snapshot idle() {
            return new Snapshot(false, BlockPos.ZERO, Level.OVERWORLD, true, 0, 0, 0, 0);
        }
    }

    private static volatile @Nullable Holder holder;

    private record Holder(
            ResourceKey<Level> dimension,
            BlockPos pos,
            boolean reactor,
            int progressPercent,
            int sizeW,
            int sizeH,
            int sizeD,
            int activityFingerprint,
            long lastActivityGameTime
    ) {}

    private BuilderBuildLock() {}

    public static synchronized boolean tryAcquire(ServerLevel level, BlockPos pos, boolean reactor) {
        if (level == null || pos == null) {
            return false;
        }
        BlockPos key = pos.immutable();
        MinecraftServer server = level.getServer();
        clearIfHolderUnloaded(server);
        yieldIfStalled(server);

        Holder current = holder;
        if (current != null) {
            if (sameHolder(current, level.dimension(), key)) {
                refreshFromWorld(server);
                return true;
            }
            return false;
        }
        BlockEntity be = level.getBlockEntity(key);
        Snapshot sizes = readSizes(be, reactor);
        if (sizes == null) {
            return false;
        }
        long now = level.getGameTime();
        int fingerprint = readActivityFingerprint(be, reactor);
        holder = new Holder(
                level.dimension(), key, reactor, 0,
                sizes.sizeW(), sizes.sizeH(), sizes.sizeD(),
                fingerprint, now);
        broadcast(server);
        return true;
    }

    public static synchronized void release(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null || holder == null) {
            return;
        }
        if (sameHolder(holder, level.dimension(), pos.immutable())) {
            holder = null;
            broadcast(level.getServer());
        }
    }

    /** True if another loaded, non-stalled builder currently holds the global lock. */
    public static synchronized boolean isBlocked(ServerLevel level, BlockPos selfPos) {
        if (level == null || selfPos == null) {
            return false;
        }
        MinecraftServer server = level.getServer();
        clearIfHolderUnloaded(server);
        yieldIfStalled(server);
        Holder current = holder;
        if (current == null) {
            return false;
        }
        return !sameHolder(current, level.dimension(), selfPos.immutable());
    }

    public static synchronized boolean isHolder(ServerLevel level, BlockPos pos) {
        Holder current = holder;
        return current != null && level != null && pos != null
                && sameHolder(current, level.dimension(), pos.immutable());
    }

    public static synchronized Snapshot snapshot() {
        Holder current = holder;
        if (current == null) {
            return Snapshot.idle();
        }
        return new Snapshot(
                true,
                current.pos(),
                current.dimension(),
                current.reactor(),
                current.progressPercent(),
                current.sizeW(),
                current.sizeH(),
                current.sizeD());
    }

    /** Refresh %/size from the loaded holder BE and broadcast when values change. */
    public static synchronized void refreshFromWorld(MinecraftServer server) {
        if (server == null || holder == null) {
            return;
        }
        Holder current = holder;
        ServerLevel level = server.getLevel(current.dimension());
        if (level == null || !level.isLoaded(current.pos())) {
            holder = null;
            broadcast(server);
            return;
        }
        BlockEntity be = level.getBlockEntity(current.pos());
        if (!isBuildingBe(be, current.reactor())) {
            holder = null;
            broadcast(server);
            return;
        }
        Snapshot sizes = readSizes(be, current.reactor());
        int percent = readProgress(be, current.reactor());
        if (sizes == null) {
            holder = null;
            broadcast(server);
            return;
        }
        long now = level.getGameTime();
        int fingerprint = readActivityFingerprint(be, current.reactor());
        long lastActivity = fingerprint != current.activityFingerprint()
                ? now
                : current.lastActivityGameTime();
        Holder updated = new Holder(
                current.dimension(),
                current.pos(),
                current.reactor(),
                percent,
                sizes.sizeW(),
                sizes.sizeH(),
                sizes.sizeD(),
                fingerprint,
                lastActivity);
        if (!sameStats(current, updated)) {
            holder = updated;
            broadcast(server);
        } else {
            holder = updated;
        }
    }

    /**
     * Periodic maintenance: drop unloaded / resource-stalled holders.
     */
    public static synchronized void serverTick(MinecraftServer server) {
        if (server == null) {
            return;
        }
        clearIfHolderUnloaded(server);
        if (holder != null) {
            refreshFromWorld(server);
            yieldIfStalled(server);
        }
    }

    /**
     * Called from builder serverTick when {@code building} is true: re-acquire if free,
     * or stop if another loaded builder holds the lock.
     */
    public static synchronized boolean ensureBuildingAllowed(ServerLevel level, BlockPos pos, boolean reactor) {
        if (level == null || pos == null) {
            return false;
        }
        BlockPos key = pos.immutable();
        MinecraftServer server = level.getServer();
        clearIfHolderUnloaded(server);
        yieldIfStalled(server);
        Holder current = holder;
        if (current != null && sameHolder(current, level.dimension(), key)) {
            return true;
        }
        if (current == null) {
            return tryAcquire(level, key, reactor);
        }
        return false;
    }

    public static void sendToPlayer(ServerPlayer player) {
        if (player == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, BuilderBuildLockPayload.fromSnapshot(snapshot()));
    }

    private static void broadcast(MinecraftServer server) {
        if (server == null) {
            return;
        }
        BuilderBuildLockPayload packet = BuilderBuildLockPayload.fromSnapshot(snapshot());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, packet);
        }
    }

    private static void clearIfHolderUnloaded(MinecraftServer server) {
        Holder current = holder;
        if (current == null || server == null) {
            return;
        }
        ServerLevel level = server.getLevel(current.dimension());
        if (level == null || !level.isLoaded(current.pos())) {
            holder = null;
            broadcast(server);
            return;
        }
        BlockEntity be = level.getBlockEntity(current.pos());
        if (!isBuildingBe(be, current.reactor())) {
            holder = null;
            broadcast(server);
        }
    }

    /**
     * If the holder has not advanced build % for {@link #STALL_TICKS}, free the lock and pause
     * that builder (keeps progress visible) so another can start.
     */
    private static void yieldIfStalled(MinecraftServer server) {
        Holder current = holder;
        if (current == null || server == null) {
            return;
        }
        ServerLevel level = server.getLevel(current.dimension());
        if (level == null || !level.isLoaded(current.pos())) {
            return;
        }
        if (level.getGameTime() - current.lastActivityGameTime() < STALL_TICKS) {
            return;
        }
        holder = null;
        broadcast(server);
        BlockEntity be = level.getBlockEntity(current.pos());
        if (current.reactor() && be instanceof ReactorBuilderBlockEntity reactor && reactor.isBuilding()) {
            reactor.stopBuild(false);
        } else if (!current.reactor() && be instanceof TurbineBuilderBlockEntity turbine && turbine.isBuilding()) {
            turbine.stopBuild(false);
        }
    }

    private static boolean sameHolder(Holder h, ResourceKey<Level> dimension, BlockPos pos) {
        return h.dimension().equals(dimension) && h.pos().equals(pos);
    }

    private static boolean sameStats(Holder a, Holder b) {
        return a.progressPercent() == b.progressPercent()
                && a.sizeW() == b.sizeW()
                && a.sizeH() == b.sizeH()
                && a.sizeD() == b.sizeD()
                && a.reactor() == b.reactor();
    }

    private static boolean isBuildingBe(@Nullable BlockEntity be, boolean reactor) {
        if (reactor) {
            return be instanceof ReactorBuilderBlockEntity r && r.isBuilding();
        }
        return be instanceof TurbineBuilderBlockEntity t && t.isBuilding();
    }

    private static int readProgress(@Nullable BlockEntity be, boolean reactor) {
        if (reactor && be instanceof ReactorBuilderBlockEntity r) {
            return r.getBuildProgressPercent();
        }
        if (!reactor && be instanceof TurbineBuilderBlockEntity t) {
            return t.getBuildProgressPercent();
        }
        return 0;
    }

    /** Stage + cursors: advances while placing/scanning; frozen while waiting on buffer items. */
    private static int readActivityFingerprint(@Nullable BlockEntity be, boolean reactor) {
        if (reactor && be instanceof ReactorBuilderBlockEntity r) {
            int h = r.getBuildStage();
            h = 31 * h + r.getBuildFrameX();
            h = 31 * h + r.getBuildFrameY();
            h = 31 * h + r.getBuildFrameZ();
            h = 31 * h + r.getBuildRodCtrlRx();
            h = 31 * h + r.getBuildRodCtrlRz();
            h = 31 * h + r.getBuildRodLx();
            h = 31 * h + r.getBuildRodLy();
            h = 31 * h + r.getBuildRodLz();
            h = 31 * h + r.getBuildLiquidLx();
            h = 31 * h + r.getBuildLiquidLy();
            h = 31 * h + r.getBuildLiquidLz();
            h = 31 * h + r.getBuildHeatLx();
            h = 31 * h + r.getBuildHeatLy();
            h = 31 * h + r.getBuildHeatLz();
            return h;
        }
        if (!reactor && be instanceof TurbineBuilderBlockEntity t) {
            int h = t.getBuildStage();
            h = 31 * h + t.getBuildFrameX();
            h = 31 * h + t.getBuildFrameY();
            h = 31 * h + t.getBuildFrameZ();
            h = 31 * h + t.getBuildRodCtrlRx();
            h = 31 * h + t.getBuildRodCtrlRz();
            h = 31 * h + t.getBuildRodLx();
            h = 31 * h + t.getBuildRodLy();
            h = 31 * h + t.getBuildRodLz();
            h = 31 * h + t.getBuildLiquidLx();
            h = 31 * h + t.getBuildLiquidLy();
            h = 31 * h + t.getBuildLiquidLz();
            h = 31 * h + t.getBuildHeatLx();
            h = 31 * h + t.getBuildHeatLy();
            h = 31 * h + t.getBuildHeatLz();
            return h;
        }
        return 0;
    }

    private static @Nullable Snapshot readSizes(@Nullable BlockEntity be, boolean reactor) {
        if (reactor && be instanceof ReactorBuilderBlockEntity r) {
            int w = r.getSizeLeft() + r.getSizeRight() + 1;
            int h = r.getSizeHeight() + 1;
            int d = r.getSizeDepth() + 1;
            return new Snapshot(true, r.getBlockPos(), Level.OVERWORLD, true, r.getBuildProgressPercent(), w, h, d);
        }
        if (!reactor && be instanceof TurbineBuilderBlockEntity t) {
            int w = t.getSizeLeft() + t.getSizeRight() + 1;
            int h = t.getSizeHeight() + 1;
            int d = t.getSizeDepth() + 1;
            return new Snapshot(true, t.getBlockPos(), Level.OVERWORLD, false, t.getBuildProgressPercent(), w, h, d);
        }
        return null;
    }
}
