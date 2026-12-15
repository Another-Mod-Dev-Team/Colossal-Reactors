package net.unfamily.colossal_reactors.preview;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.unfamily.colossal_reactors.block.ModBlocks;
import net.unfamily.colossal_reactors.block.ReactorBuilderBlock;
import net.unfamily.colossal_reactors.block.TurbineBuilderBlock;
import net.unfamily.colossal_reactors.blockentity.ReactorBuilderBlockEntity;
import net.unfamily.colossal_reactors.blockentity.TurbineBuilderBlockEntity;
import net.unfamily.colossal_reactors.heatsink.HeatSinkLoader;
import net.unfamily.colossal_reactors.reactor.ReactorValidation;
import net.unfamily.colossal_reactors.reactor.RodPatternLogic;
import net.unfamily.colossal_reactors.tags.ModBlockTags;
import net.unfamily.colossal_reactors.turbine.ElecCoilLoader;
import net.unfamily.colossal_reactors.turbine.TurbineBladePlacement;
import net.unfamily.colossal_reactors.turbine.TurbineRodControllerLayout;
import net.unfamily.colossal_reactors.turbine.TurbineRodPatternLogic;
import net.unfamily.colossal_reactors.turbine.TurbineRotorLayout;
import net.unfamily.colossal_reactors.turbine.TurbineValidation;

import java.util.List;

/**
 * Shared reactor/turbine footprint marker rules for client reconcile.
 * Occupied overlays are per-cell; rods/blades/controllers/closure use {@link BoxSink}
 * structure boxes (not per-cell cubes). Outer shell uses InsetAreaBorderRenderer —
 * this logic no longer emits {@link #COLOR_FRAME_EDGE}.
 * <p>
 * Full per-cell baseline emission ({@link #forEachReactorMarker} /
 * {@link #forEachTurbineMarker}) is retained for diagnostics only — website designs make
 * that path extremely expensive (blade rings × columns × rod extent).
 */
public final class BuilderPreviewMarkerLogic {

    public static final int COLOR_OCCUPIED = 0xE0FF0000;
    public static final int COLOR_ROD = 0xE0FFFF00;
    public static final int COLOR_ROD_CONTROLLER = 0xE0FFFFFF;
    /** Legacy magenta edge (shell now via InsetAreaBorder); kept for priority / old packets. */
    public static final int COLOR_FRAME_EDGE = 0x80FF00FF;
    public static final int COLOR_CLOSURE_DECK = 0xE070D8FF;
    /** Planned turbine blade cells (orange). */
    public static final int COLOR_BLADE = 0xE0FF9A3C;

    @FunctionalInterface
    public interface MarkerSink {
        void accept(BlockPos worldPos, int color);
    }

    /** Inclusive AABB marker (min/max block corners). */
    @FunctionalInterface
    public interface BoxSink {
        void accept(BlockPos minInclusive, BlockPos maxInclusive, int color);
    }

    private BuilderPreviewMarkerLogic() {}

    /**
     * Occupied blockers only — used by client layer cache. Skips rod/blade baselines
     * (those come from structure boxes).
     */
    public static void forEachReactorOccupiedMarker(Level level, ReactorBuilderBlockEntity builder,
                                                    BlockPos builderPos, MarkerSink sink) {
        BlockState state = level.getBlockState(builderPos);
        if (!(state.getBlock() instanceof ReactorBuilderBlock)) {
            return;
        }
        Direction facing = state.getValue(ReactorBuilderBlock.FACING);
        AABB aabb = ReactorBuilderBlockEntity.getReactorVolumeAABB(
                builderPos, facing,
                builder.getSizeLeft(), builder.getSizeRight(),
                builder.getSizeHeight(), builder.getSizeDepth());

        int minX = (int) Math.floor(aabb.minX);
        int minY = (int) Math.floor(aabb.minY);
        int minZ = (int) Math.floor(aabb.minZ);
        int maxX = (int) Math.floor(aabb.maxX - 1e-6);
        int maxY = (int) Math.floor(aabb.maxY - 1e-6);
        int maxZ = (int) Math.floor(aabb.maxZ - 1e-6);

        int pattern = builder.getRodPattern();
        int patternMode = builder.getPatternMode();
        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        int d = maxZ - minZ + 1;
        int rw = RodPatternLogic.rodSpaceWidth(w, patternMode);
        int rd = RodPatternLogic.rodSpaceDepth(d, patternMode);
        int insetXZ = RodPatternLogic.rodSpaceInsetXZ(patternMode);
        boolean expansionRodAtCenter = (pattern == RodPatternLogic.PATTERN_EXPANSION)
                ? RodPatternLogic.getExpansionRodAtCenterForPreview(rw, rd)
                : false;

        int rodControllerY = minY + h - 1;
        for (int rx = 0; rx < rw; rx++) {
            for (int rz = 0; rz < rd; rz++) {
                if (!isReactorRodColumn(builder, rx, rz, rw, rd, pattern, expansionRodAtCenter)) {
                    continue;
                }
                BlockPos ctrlPos = new BlockPos(minX + insetXZ + rx, rodControllerY, minZ + insetXZ + rz);
                BlockState ctrlState = level.getBlockState(ctrlPos);
                if (hasSolidBlock(ctrlState) && !ctrlState.is(ModBlocks.ROD_CONTROLLER.get())) {
                    sink.accept(ctrlPos, COLOR_OCCUPIED);
                }
            }
        }

        RegistryAccess registryAccess = level.registryAccess();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState blockState = level.getBlockState(pos);
                    int lx = x - minX;
                    int ly = y - minY;
                    int lz = z - minZ;
                    boolean onBorder = (x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ);
                    boolean hasBlock = hasSolidBlock(blockState);

                    if (onBorder) {
                        boolean validFrame = ReactorValidation.isShellBlock(blockState)
                                || (blockState.is(ModBlocks.ROD_CONTROLLER.get()) && y == maxY
                                && isReactorRodColumn(builder, x - minX - insetXZ, z - minZ - insetXZ, rw, rd, pattern, expansionRodAtCenter));
                        if (hasBlock && !validFrame) {
                            sink.accept(pos, COLOR_OCCUPIED);
                        }
                    } else {
                        boolean isRodPos = (lx >= insetXZ && lx < w - insetXZ && ly >= 1 && ly < h - 1 && lz >= insetXZ && lz < d - insetXZ)
                                && isReactorRodColumn(builder, lx - insetXZ, lz - insetXZ, rw, rd, pattern, expansionRodAtCenter);
                        if (isRodPos) {
                            if (hasBlock && !blockState.is(ModBlocks.REACTOR_ROD.get())) {
                                sink.accept(pos, COLOR_OCCUPIED);
                            }
                        } else if (hasBlock && !HeatSinkLoader.isHeatSinkBlock(blockState, registryAccess)) {
                            sink.accept(pos, COLOR_OCCUPIED);
                        }
                    }
                }
            }
        }
    }

    /** Diagnostics: full per-cell rods + occupied (expensive on website designs). */
    public static void forEachReactorMarker(Level level, ReactorBuilderBlockEntity builder, BlockPos builderPos,
                                            MarkerSink sink) {
        BlockState state = level.getBlockState(builderPos);
        if (!(state.getBlock() instanceof ReactorBuilderBlock)) {
            return;
        }
        Direction facing = state.getValue(ReactorBuilderBlock.FACING);
        AABB aabb = ReactorBuilderBlockEntity.getReactorVolumeAABB(
                builderPos, facing,
                builder.getSizeLeft(), builder.getSizeRight(),
                builder.getSizeHeight(), builder.getSizeDepth());

        int minX = (int) Math.floor(aabb.minX);
        int minY = (int) Math.floor(aabb.minY);
        int minZ = (int) Math.floor(aabb.minZ);
        int maxX = (int) Math.floor(aabb.maxX - 1e-6);
        int maxY = (int) Math.floor(aabb.maxY - 1e-6);
        int maxZ = (int) Math.floor(aabb.maxZ - 1e-6);

        int pattern = builder.getRodPattern();
        int patternMode = builder.getPatternMode();
        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        int d = maxZ - minZ + 1;
        int rw = RodPatternLogic.rodSpaceWidth(w, patternMode);
        int rd = RodPatternLogic.rodSpaceDepth(d, patternMode);
        int insetXZ = RodPatternLogic.rodSpaceInsetXZ(patternMode);
        boolean expansionRodAtCenter = (pattern == RodPatternLogic.PATTERN_EXPANSION)
                ? RodPatternLogic.getExpansionRodAtCenterForPreview(rw, rd)
                : false;

        for (int lx = insetXZ; lx < w - insetXZ; lx++) {
            for (int ly = 1; ly < h - 1; ly++) {
                for (int lz = insetXZ; lz < d - insetXZ; lz++) {
                    int rx = lx - insetXZ;
                    int rz = lz - insetXZ;
                    if (isReactorRodColumn(builder, rx, rz, rw, rd, pattern, expansionRodAtCenter)) {
                        sink.accept(new BlockPos(minX + lx, minY + ly, minZ + lz), COLOR_ROD);
                    }
                }
            }
        }

        int rodControllerY = minY + h - 1;
        for (int rx = 0; rx < rw; rx++) {
            for (int rz = 0; rz < rd; rz++) {
                if (isReactorRodColumn(builder, rx, rz, rw, rd, pattern, expansionRodAtCenter)) {
                    BlockPos ctrlPos = new BlockPos(minX + insetXZ + rx, rodControllerY, minZ + insetXZ + rz);
                    emitReactorRodController(level, sink, ctrlPos);
                }
            }
        }

        forEachReactorOccupiedMarker(level, builder, builderPos, sink);
    }

    private static void emitReactorRodController(Level level, MarkerSink sink, BlockPos ctrlPos) {
        BlockState blockState = level.getBlockState(ctrlPos);
        if (hasSolidBlock(blockState) && !blockState.is(ModBlocks.ROD_CONTROLLER.get())) {
            sink.accept(ctrlPos, COLOR_OCCUPIED);
        }
        sink.accept(ctrlPos, COLOR_ROD_CONTROLLER);
    }

    /**
     * Occupied blockers only — used by client layer cache. Skips rod/blade/closure baselines
     * (those come from structure boxes).
     */
    public static void forEachTurbineOccupiedMarker(Level level, TurbineBuilderBlockEntity builder,
                                                    BlockPos builderPos, MarkerSink sink) {
        BlockState state = level.getBlockState(builderPos);
        if (!(state.getBlock() instanceof TurbineBuilderBlock)) {
            return;
        }
        Direction facing = state.getValue(TurbineBuilderBlock.FACING);
        AABB aabb = TurbineBuilderBlockEntity.getTurbineVolumeAABB(
                builderPos, facing,
                builder.getSizeLeft(), builder.getSizeRight(),
                builder.getSizeHeight(), builder.getSizeDepth());

        int minX = (int) Math.floor(aabb.minX);
        int minY = (int) Math.floor(aabb.minY);
        int minZ = (int) Math.floor(aabb.minZ);
        int maxX = (int) Math.floor(aabb.maxX - 1e-6);
        int maxY = (int) Math.floor(aabb.maxY - 1e-6);
        int maxZ = (int) Math.floor(aabb.maxZ - 1e-6);
        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        int d = maxZ - minZ + 1;
        int coilLayers = builder.getAppliedCoilLayerCount();
        var growthAxis = builder.getPlacementAxis();
        TurbineRotorLayout layout = TurbineRotorLayout.from(
                minX, minY, minZ, maxX, maxY, maxZ, w, h, d, coilLayers, growthAxis);
        int rw = layout.crossSizeA();
        int rd = layout.crossSizeB();
        int pattern = builder.getRodPattern();
        RegistryAccess registryAccess = level.registryAccess();
        java.util.function.BiPredicate<Integer, Integer> websiteRodOverride =
                pattern == TurbineRodPatternLogic.PATTERN_WEBSITE && builder.hasValidWebsiteDesign()
                        ? builder::websiteIsRodColumn
                        : null;
        List<TurbineRodControllerLayout.Center> rodCtrlCenters =
                TurbineRodPatternLogic.rodColumns(rw, rd, pattern, websiteRodOverride);
        boolean[][] rodMask = buildTurbineRodMask(rw, rd, rodCtrlCenters);
        java.util.HashSet<Long> controllerCells = new java.util.HashSet<>(rodCtrlCenters.size() * 2);
        for (TurbineRodControllerLayout.Center center : rodCtrlCenters) {
            BlockPos ctrlPos = layout.controllerPos(center);
            controllerCells.add(ctrlPos.asLong());
            BlockState ctrlState = level.getBlockState(ctrlPos);
            if (hasSolidBlock(ctrlState) && !ctrlState.is(ModBlocks.TURBINE_ROD_CONTROLLER.get())) {
                sink.accept(ctrlPos, COLOR_OCCUPIED);
            }
        }

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (controllerCells.contains(pos.asLong())) {
                        continue;
                    }
                    BlockState blockState = level.getBlockState(pos);
                    boolean onBorder = (x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ);
                    boolean hasBlock = hasSolidBlock(blockState);

                    if (onBorder) {
                        if (layout.isOpenEndCapWorld(x, y, z) && builder.isOpenTop() && blockState.isAir()) {
                            continue;
                        }
                        boolean validFrame = TurbineValidation.isShellBlock(blockState)
                                || (blockState.is(ModBlocks.TURBINE_ROD_CONTROLLER.get())
                                && controllerCells.contains(BlockPos.asLong(x, y, z)));
                        if (hasBlock && !validFrame) {
                            sink.accept(pos, COLOR_OCCUPIED);
                        }
                    } else if (layout.isInRodZone(x, y, z)) {
                        int rx = layout.crossAFromWorld(x, y, z);
                        int rz = layout.crossBFromWorld(x, y, z);
                        boolean isRodCol = rx >= 0 && rx < rw && rz >= 0 && rz < rd && rodMask[rx][rz];
                        if (isRodCol) {
                            if (hasBlock && !blockState.is(ModBlocks.TURBINE_ROD.get())
                                    && !blockState.is(ModBlocks.TURBINE_BLADE.get())) {
                                sink.accept(pos, COLOR_OCCUPIED);
                            }
                        } else if (hasBlock && !blockState.is(ModBlocks.TURBINE_BLADE.get())
                                && !blockState.is(ModBlockTags.TURBINE_SHELL_CASINGS)
                                && !blockState.is(ModBlockTags.TURBINE_SHELL_GLASSES)) {
                            sink.accept(pos, COLOR_OCCUPIED);
                        }
                    } else if (layout.isClosureDeckWorld(x, y, z)) {
                        if (hasBlock && !blockState.is(ModBlockTags.TURBINE_SHELL_CASINGS)
                                && !blockState.is(ModBlockTags.TURBINE_SHELL_GLASSES)
                                && !blockState.isAir()) {
                            sink.accept(pos, COLOR_OCCUPIED);
                        }
                    } else if (layout.isCoilZoneWorld(x, y, z)) {
                        if (hasBlock && !ElecCoilLoader.isCoilBlock(blockState, registryAccess)
                                && !blockState.is(ModBlockTags.TURBINE_SHELL_CASINGS)
                                && !blockState.is(ModBlockTags.TURBINE_SHELL_GLASSES)) {
                            sink.accept(pos, COLOR_OCCUPIED);
                        }
                    } else if (hasBlock && !blockState.is(ModBlockTags.TURBINE_SHELL_CASINGS)
                            && !blockState.is(ModBlockTags.TURBINE_SHELL_GLASSES)) {
                        sink.accept(pos, COLOR_OCCUPIED);
                    }
                }
            }
        }
    }

    private static boolean[][] buildTurbineRodMask(
            int rw, int rd, List<TurbineRodControllerLayout.Center> rodCtrlCenters) {
        boolean[][] mask = new boolean[Math.max(0, rw)][Math.max(0, rd)];
        for (TurbineRodControllerLayout.Center col : rodCtrlCenters) {
            if (col.rx() >= 0 && col.rx() < rw && col.rz() >= 0 && col.rz() < rd) {
                mask[col.rx()][col.rz()] = true;
            }
        }
        return mask;
    }

    /** Diagnostics: full per-cell rods/blades + occupied (expensive on website designs). */
    public static void forEachTurbineMarker(Level level, TurbineBuilderBlockEntity builder, BlockPos builderPos,
                                            MarkerSink sink) {
        BlockState state = level.getBlockState(builderPos);
        if (!(state.getBlock() instanceof TurbineBuilderBlock)) {
            return;
        }
        Direction facing = state.getValue(TurbineBuilderBlock.FACING);
        AABB aabb = TurbineBuilderBlockEntity.getTurbineVolumeAABB(
                builderPos, facing,
                builder.getSizeLeft(), builder.getSizeRight(),
                builder.getSizeHeight(), builder.getSizeDepth());

        int minX = (int) Math.floor(aabb.minX);
        int minY = (int) Math.floor(aabb.minY);
        int minZ = (int) Math.floor(aabb.minZ);
        int maxX = (int) Math.floor(aabb.maxX - 1e-6);
        int maxY = (int) Math.floor(aabb.maxY - 1e-6);
        int maxZ = (int) Math.floor(aabb.maxZ - 1e-6);
        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        int d = maxZ - minZ + 1;
        int inset = 1;
        int coilLayers = builder.getAppliedCoilLayerCount();
        var growthAxis = builder.getPlacementAxis();
        TurbineRotorLayout layout = TurbineRotorLayout.from(
                minX, minY, minZ, maxX, maxY, maxZ, w, h, d, coilLayers, growthAxis);
        int rw = layout.crossSizeA();
        int rd = layout.crossSizeB();
        int pattern = builder.getRodPattern();
        java.util.function.BiPredicate<Integer, Integer> websiteRodOverride =
                pattern == TurbineRodPatternLogic.PATTERN_WEBSITE && builder.hasValidWebsiteDesign()
                        ? builder::websiteIsRodColumn
                        : null;
        List<TurbineRodControllerLayout.Center> rodCtrlCenters =
                TurbineRodPatternLogic.rodColumns(rw, rd, pattern, websiteRodOverride);

        for (int lx = inset; lx < w - inset; lx++) {
            for (int ly = inset; ly < h - inset; ly++) {
                for (int lz = inset; lz < d - inset; lz++) {
                    int wx = minX + lx;
                    int wy = minY + ly;
                    int wz = minZ + lz;
                    if (!layout.isInRodZone(wx, wy, wz)) {
                        continue;
                    }
                    int rx = layout.crossAFromWorld(wx, wy, wz);
                    int rz = layout.crossBFromWorld(wx, wy, wz);
                    if (rx < 0 || rx >= rw || rz < 0 || rz >= rd) {
                        continue;
                    }
                    if (isTurbineRodColumn(builder, rx, rz, rw, rd, pattern)) {
                        sink.accept(new BlockPos(wx, wy, wz), COLOR_ROD);
                    }
                }
            }
        }

        emitPlannedBlades(builder, layout, pattern, rodCtrlCenters, websiteRodOverride, sink);

        forEachTurbineOccupiedMarker(level, builder, builderPos, (pos, color) -> {
            if (color == COLOR_OCCUPIED) {
                sink.accept(pos, color);
            }
        });

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (!layout.isClosureDeckWorld(x, y, z)) {
                        continue;
                    }
                    sink.accept(new BlockPos(x, y, z), COLOR_CLOSURE_DECK);
                }
            }
        }

        for (TurbineRodControllerLayout.Center center : rodCtrlCenters) {
            emitTurbineRodController(level, sink, layout.controllerPos(center));
        }
    }

    /**
     * Emits long rod / blade / controller boxes for client preview (not per-cell cubes).
     */
    public static void forEachReactorStructureBoxes(Level level, ReactorBuilderBlockEntity builder,
                                                    BlockPos builderPos, BoxSink sink) {
        BlockState state = level.getBlockState(builderPos);
        if (!(state.getBlock() instanceof ReactorBuilderBlock)) {
            return;
        }
        Direction facing = state.getValue(ReactorBuilderBlock.FACING);
        AABB aabb = ReactorBuilderBlockEntity.getReactorVolumeAABB(
                builderPos, facing,
                builder.getSizeLeft(), builder.getSizeRight(),
                builder.getSizeHeight(), builder.getSizeDepth());

        int minX = (int) Math.floor(aabb.minX);
        int minY = (int) Math.floor(aabb.minY);
        int minZ = (int) Math.floor(aabb.minZ);
        int maxX = (int) Math.floor(aabb.maxX - 1e-6);
        int maxY = (int) Math.floor(aabb.maxY - 1e-6);
        int maxZ = (int) Math.floor(aabb.maxZ - 1e-6);

        int pattern = builder.getRodPattern();
        int patternMode = builder.getPatternMode();
        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        int d = maxZ - minZ + 1;
        int rw = RodPatternLogic.rodSpaceWidth(w, patternMode);
        int rd = RodPatternLogic.rodSpaceDepth(d, patternMode);
        int insetXZ = RodPatternLogic.rodSpaceInsetXZ(patternMode);
        boolean expansionRodAtCenter = (pattern == RodPatternLogic.PATTERN_EXPANSION)
                ? RodPatternLogic.getExpansionRodAtCenterForPreview(rw, rd)
                : false;

        int rodY0 = minY + 1;
        int rodY1 = minY + h - 2;
        if (rodY1 < rodY0) {
            return;
        }
        int rodControllerY = minY + h - 1;
        for (int rx = 0; rx < rw; rx++) {
            for (int rz = 0; rz < rd; rz++) {
                if (!isReactorRodColumn(builder, rx, rz, rw, rd, pattern, expansionRodAtCenter)) {
                    continue;
                }
                int wx = minX + insetXZ + rx;
                int wz = minZ + insetXZ + rz;
                sink.accept(new BlockPos(wx, rodY0, wz), new BlockPos(wx, rodY1, wz), COLOR_ROD);
                BlockPos ctrl = new BlockPos(wx, rodControllerY, wz);
                sink.accept(ctrl, ctrl, COLOR_ROD_CONTROLLER);
            }
        }
    }

    /**
     * Emits long turbine rod / blade / controller boxes for client preview.
     */
    public static void forEachTurbineStructureBoxes(Level level, TurbineBuilderBlockEntity builder,
                                                    BlockPos builderPos, BoxSink sink) {
        BlockState state = level.getBlockState(builderPos);
        if (!(state.getBlock() instanceof TurbineBuilderBlock)) {
            return;
        }
        Direction facing = state.getValue(TurbineBuilderBlock.FACING);
        AABB aabb = TurbineBuilderBlockEntity.getTurbineVolumeAABB(
                builderPos, facing,
                builder.getSizeLeft(), builder.getSizeRight(),
                builder.getSizeHeight(), builder.getSizeDepth());

        int minX = (int) Math.floor(aabb.minX);
        int minY = (int) Math.floor(aabb.minY);
        int minZ = (int) Math.floor(aabb.minZ);
        int maxX = (int) Math.floor(aabb.maxX - 1e-6);
        int maxY = (int) Math.floor(aabb.maxY - 1e-6);
        int maxZ = (int) Math.floor(aabb.maxZ - 1e-6);
        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        int d = maxZ - minZ + 1;
        int coilLayers = builder.getAppliedCoilLayerCount();
        var growthAxis = builder.getPlacementAxis();
        TurbineRotorLayout layout = TurbineRotorLayout.from(
                minX, minY, minZ, maxX, maxY, maxZ, w, h, d, coilLayers, growthAxis);
        int rw = layout.crossSizeA();
        int rd = layout.crossSizeB();
        int pattern = builder.getRodPattern();
        java.util.function.BiPredicate<Integer, Integer> websiteRodOverride =
                pattern == TurbineRodPatternLogic.PATTERN_WEBSITE && builder.hasValidWebsiteDesign()
                        ? builder::websiteIsRodColumn
                        : null;
        List<TurbineRodControllerLayout.Center> rodCtrlCenters =
                TurbineRodPatternLogic.rodColumns(rw, rd, pattern, websiteRodOverride);

        if (layout.rodExtent() > 0) {
            for (TurbineRodControllerLayout.Center col : rodCtrlCenters) {
                BlockPos a = layout.rodPos(0, col.rx(), col.rz());
                BlockPos b = layout.rodPos(layout.rodExtent() - 1, col.rx(), col.rz());
                sink.accept(minCorner(a, b), maxCorner(a, b), COLOR_ROD);
                BlockPos ctrl = layout.controllerPos(col);
                sink.accept(ctrl, ctrl, COLOR_ROD_CONTROLLER);
            }
        }

        if (rw > 0 && rd > 0) {
            BlockPos c0 = layout.rodPos(layout.closureInteriorIndex(), 0, 0);
            BlockPos c1 = layout.rodPos(layout.closureInteriorIndex(), rw - 1, rd - 1);
            sink.accept(minCorner(c0, c1), maxCorner(c0, c1), COLOR_CLOSURE_DECK);
        }

        emitPlannedBladeBoxes(builder, layout, pattern, rodCtrlCenters, sink);
    }

    private static void emitPlannedBladeBoxes(
            TurbineBuilderBlockEntity builder,
            TurbineRotorLayout layout,
            int pattern,
            List<TurbineRodControllerLayout.Center> rodCtrlCenters,
            BoxSink sink) {
        if (rodCtrlCenters.isEmpty() || layout.rodExtent() <= 0) {
            return;
        }
        boolean websiteClimb = pattern == TurbineRodPatternLogic.PATTERN_WEBSITE
                && builder.hasValidWebsiteDesign()
                && builder.isWebsiteClimbProfile();
        int growth = TurbineRodPatternLogic.resolveBladeGrowth(pattern, builder.getBladeVariant(), websiteClimb);
        int rw = layout.crossSizeA();
        int rd = layout.crossSizeB();
        int ringCap = TurbineRodPatternLogic.designBladeRingCap(
                pattern, rw, rd, builder.getWebsiteBladeRingCap());
        Direction rodAxis = layout.growthAxis();
        List<Direction> laterals = TurbineBladePlacement.lateralDirections(rodAxis);
        int extent = layout.rodExtent();
        // Merge equal-ring runs along the rod axis — website designs otherwise emit
        // O(extent × columns × 4) boxes and freeze the client.
        for (TurbineRodControllerLayout.Center col : rodCtrlCenters) {
            for (Direction lateral : laterals) {
                int t = 0;
                while (t < extent) {
                    int ring = TurbineBladePlacement.effectiveTargetBladeRing(
                            layout, t, growth, col.rx(), col.rz(), List.of(), ringCap);
                    if (ring <= 0) {
                        t++;
                        continue;
                    }
                    int t0 = t;
                    while (t + 1 < extent) {
                        int nextRing = TurbineBladePlacement.effectiveTargetBladeRing(
                                layout, t + 1, growth, col.rx(), col.rz(), List.of(), ringCap);
                        if (nextRing != ring) {
                            break;
                        }
                        t++;
                    }
                    BlockPos near0 = layout.rodPos(t0, col.rx(), col.rz()).relative(lateral, 1);
                    BlockPos far1 = layout.rodPos(t, col.rx(), col.rz()).relative(lateral, ring);
                    sink.accept(minCorner(near0, far1), maxCorner(near0, far1), COLOR_BLADE);
                    t++;
                }
            }
        }
    }

    private static BlockPos minCorner(BlockPos a, BlockPos b) {
        return new BlockPos(
                Math.min(a.getX(), b.getX()),
                Math.min(a.getY(), b.getY()),
                Math.min(a.getZ(), b.getZ()));
    }

    private static BlockPos maxCorner(BlockPos a, BlockPos b) {
        return new BlockPos(
                Math.max(a.getX(), b.getX()),
                Math.max(a.getY(), b.getY()),
                Math.max(a.getZ(), b.getZ()));
    }

    private static void emitPlannedBlades(
            TurbineBuilderBlockEntity builder,
            TurbineRotorLayout layout,
            int pattern,
            List<TurbineRodControllerLayout.Center> rodCtrlCenters,
            java.util.function.BiPredicate<Integer, Integer> websiteRodOverride,
            MarkerSink sink) {
        if (rodCtrlCenters.isEmpty() || layout.rodExtent() <= 0) {
            return;
        }
        boolean websiteClimb = pattern == TurbineRodPatternLogic.PATTERN_WEBSITE
                && builder.hasValidWebsiteDesign()
                && builder.isWebsiteClimbProfile();
        int growth = TurbineRodPatternLogic.resolveBladeGrowth(pattern, builder.getBladeVariant(), websiteClimb);
        int rw = layout.crossSizeA();
        int rd = layout.crossSizeB();
        int ringCap = TurbineRodPatternLogic.designBladeRingCap(
                pattern, rw, rd, builder.getWebsiteBladeRingCap());
        Direction rodAxis = layout.growthAxis();
        List<Direction> laterals = TurbineBladePlacement.lateralDirections(rodAxis);
        for (int t = 0; t < layout.rodExtent(); t++) {
            for (TurbineRodControllerLayout.Center col : rodCtrlCenters) {
                int ring = TurbineBladePlacement.effectiveTargetBladeRing(
                        layout, t, growth, col.rx(), col.rz(), List.of(), ringCap);
                if (ring <= 0) {
                    continue;
                }
                BlockPos rodPos = layout.rodPos(t, col.rx(), col.rz());
                for (Direction lateral : laterals) {
                    for (int r = 1; r <= ring; r++) {
                        sink.accept(rodPos.relative(lateral, r), COLOR_BLADE);
                    }
                }
            }
        }
    }

    private static boolean isAnyRodControllerCell(
            TurbineRotorLayout layout, List<TurbineRodControllerLayout.Center> centers,
            int x, int y, int z) {
        for (TurbineRodControllerLayout.Center center : centers) {
            if (layout.isRodControllerAt(x, y, z, center)) {
                return true;
            }
        }
        return false;
    }

    private static void emitTurbineRodController(Level level, MarkerSink sink, BlockPos ctrlPos) {
        BlockState blockState = level.getBlockState(ctrlPos);
        if (hasSolidBlock(blockState) && !blockState.is(ModBlocks.TURBINE_ROD_CONTROLLER.get())) {
            sink.accept(ctrlPos, COLOR_OCCUPIED);
        }
        sink.accept(ctrlPos, COLOR_ROD_CONTROLLER);
    }

    /**
     * Anything that is not air occupies build space (blocks, fluids, replaceable foliage, etc.).
     */
    private static boolean hasSolidBlock(BlockState state) {
        return !state.isAir();
    }

    private static boolean isReactorRodColumn(ReactorBuilderBlockEntity builder, int rx, int rz, int rw, int rd,
                                              int pattern, boolean expansionRodAtCenter) {
        if (rx < 0 || rz < 0 || rx >= rw || rz >= rd) {
            return false;
        }
        if (pattern == RodPatternLogic.PATTERN_WEBSITE) {
            return builder.hasValidWebsiteDesign() && builder.websiteIsRodColumn(rx, rz);
        }
        return RodPatternLogic.isRodColumnForPreview(rx, rz, rw, rd, pattern, expansionRodAtCenter);
    }

    private static boolean isTurbineRodColumn(TurbineBuilderBlockEntity builder, int rx, int rz, int rw, int rd, int pattern) {
        java.util.function.BiPredicate<Integer, Integer> override = null;
        if (pattern == TurbineRodPatternLogic.PATTERN_WEBSITE && builder.hasValidWebsiteDesign()) {
            override = builder::websiteIsRodColumn;
        }
        return TurbineRodPatternLogic.isRodColumn(rx, rz, rw, rd, pattern, override);
    }
}
