package net.unfamily.colossal_reactors.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.unfamily.colossal_reactors.Config;
import net.unfamily.colossal_reactors.blockentity.RedstonePortBlockEntity;
import net.unfamily.colossal_reactors.blockentity.TurbineControllerBlockEntity;
import net.unfamily.colossal_reactors.client.turbine.TurbineRotorClientRegistry;
import net.unfamily.colossal_reactors.turbine.TurbineSimulation;
import net.unfamily.colossal_reactors.turbine.TurbineValidation;

/** Turbine controller: validate multiblock on click, open GUI when valid. */
public class TurbineControllerBlock extends BaseEntityBlock {

    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
            HorizontalDirectionalBlock.FACING;
    public static final MapCodec<TurbineControllerBlock> CODEC = simpleCodec(TurbineControllerBlock::new);
    public static final EnumProperty<TurbineVisualState> VISUAL =
            EnumProperty.create("visual", TurbineVisualState.class);

    private static final VoxelShape SCREEN_NORTH = Shapes.or(
            Block.box(0, 0, 8, 16, 4, 10),
            Block.box(0, 4, 8, 16, 8, 12),
            Block.box(0, 8, 8, 16, 12, 14),
            Block.box(0, 12, 8, 16, 16, 16));
    private static final VoxelShape SHAPE_NORTH = Shapes.or(
            SCREEN_NORTH,
            Block.box(2, 1, 10, 4, 3, 16),
            Block.box(12, 1, 10, 14, 3, 16),
            Block.box(1, 12, 15, 15, 14, 16));

    private static final VoxelShape SCREEN_SOUTH = Shapes.or(
            Block.box(0, 0, 6, 16, 4, 8),
            Block.box(0, 4, 4, 16, 8, 8),
            Block.box(0, 8, 2, 16, 12, 8),
            Block.box(0, 12, 0, 16, 16, 8));
    private static final VoxelShape SHAPE_SOUTH = Shapes.or(
            SCREEN_SOUTH,
            Block.box(12, 1, 0, 14, 3, 6),
            Block.box(2, 1, 0, 4, 3, 6),
            Block.box(1, 12, 0, 15, 14, 1));

    private static final VoxelShape SCREEN_EAST = Shapes.or(
            Block.box(6, 0, 0, 8, 4, 16),
            Block.box(4, 4, 0, 8, 8, 16),
            Block.box(2, 8, 0, 8, 12, 16),
            Block.box(0, 12, 0, 8, 16, 16));
    private static final VoxelShape SHAPE_EAST = Shapes.or(
            SCREEN_EAST,
            Block.box(0, 1, 2, 6, 3, 4),
            Block.box(0, 1, 12, 6, 3, 14),
            Block.box(0, 12, 1, 1, 14, 15));

    private static final VoxelShape SCREEN_WEST = Shapes.or(
            Block.box(8, 0, 0, 10, 4, 16),
            Block.box(8, 4, 0, 12, 8, 16),
            Block.box(8, 8, 0, 14, 12, 16),
            Block.box(8, 12, 0, 16, 16, 16));
    private static final VoxelShape SHAPE_WEST = Shapes.or(
            SCREEN_WEST,
            Block.box(10, 1, 12, 16, 3, 14),
            Block.box(10, 1, 2, 16, 3, 4),
            Block.box(15, 12, 1, 16, 14, 15));

    public TurbineControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(VISUAL, TurbineVisualState.OFF));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide() || state.getValue(VISUAL) != TurbineVisualState.ON) {
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof TurbineControllerBlockEntity controller) {
            TurbineRotorClientRegistry.ensureAssemblyState(controller);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurbineControllerBlockEntity(pos, state);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof TurbineControllerBlockEntity controllerBe)) {
            return;
        }
        Direction into = state.getValue(FACING).getOpposite();
        BlockPos startPos = pos.relative(into);
        TurbineVisualState current = state.getValue(VISUAL);

        if (current == TurbineVisualState.VALIDATING) {
            TurbineValidation.Result result = TurbineValidation.validateWithRodAlignment(level, startPos, into, -1);
            controllerBe.setCachedResult(result);
            TurbineVisualState next;
            if (!result.valid()) {
                next = TurbineVisualState.OFF;
            } else if (isRedstoneGateSatisfied(level, controllerBe, result)) {
                next = TurbineVisualState.ON;
            } else {
                next = TurbineVisualState.IDLE;
            }
            level.setBlock(pos, state.setValue(VISUAL, next), Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS);
            controllerBe.setChanged();
            controllerBe.notifyValidationResult();
            if (next.isFormed()) {
                controllerBe.rebuildPartCaches(level, result);
                controllerBe.tickSimulation(level);
                BlockState formedState = level.getBlockState(pos);
                controllerBe.setChanged();
                level.sendBlockUpdated(pos, formedState, formedState, Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, this, 1);
            }
            return;
        }

        if (current.isFormed()) {
            TurbineValidation.Result result = controllerBe.getCachedResult();
            boolean revalidate = (level.getGameTime() % Config.TURBINE_VALIDATION_INTERVAL_TICKS.get()) == 0;
            if (revalidate || !result.valid()) {
                result = TurbineValidation.validateWithRodAlignment(level, startPos, into, -1);
                if (!result.valid()) {
                    controllerBe.setCachedResult(result);
                    TurbineSimulation.flushFluidBuffersToEject(level, controllerBe);
                    level.setBlock(pos, state.setValue(VISUAL, TurbineVisualState.OFF), Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS);
                    controllerBe.setChanged();
                    return;
                }
                controllerBe.setCachedResult(result);
                controllerBe.rebuildPartCaches(level, result);
                BlockState formedState = level.getBlockState(pos);
                controllerBe.setChanged();
                level.sendBlockUpdated(pos, formedState, formedState, Block.UPDATE_CLIENTS);
            }
            if (result.valid()) {
                boolean gateOpen = isRedstoneGateSatisfied(level, controllerBe, result);
                TurbineVisualState desired = gateOpen ? TurbineVisualState.ON : TurbineVisualState.IDLE;
                if (current != desired) {
                    level.setBlock(pos, state.setValue(VISUAL, desired), Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS);
                }
                controllerBe.tickSimulation(level);
            }
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            net.unfamily.colossal_reactors.util.BlockCraftOwner.claimOnPlace(level.getBlockEntity(pos), placer);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof TurbineControllerBlockEntity controllerBe)) {
            return InteractionResult.PASS;
        }
        net.unfamily.colossal_reactors.util.BlockCraftOwner.claimOnUse(controllerBe, player);
        if (state.getValue(VISUAL).isFormed()) {
            ServerLevel serverLevel = (ServerLevel) level;
            Direction into = state.getValue(FACING).getOpposite();
            if (!controllerBe.getCachedResult().valid()) {
                TurbineValidation.Result refreshed = controllerBe.refreshValidationCache(serverLevel, into);
                if (refreshed.valid()) {
                    controllerBe.rebuildPartCaches(serverLevel, refreshed);
                }
            }
            if (controllerBe.getCachedResult().valid()) {
                controllerBe.tickSimulation(serverLevel);
            }
            if (player instanceof ServerPlayer sp) {
                sp.openMenu(controllerBe, pos);
            }
            return InteractionResult.CONSUME;
        }
        controllerBe.setLastInteractingPlayer(player);
        level.setBlock(pos, state.setValue(VISUAL, TurbineVisualState.VALIDATING), Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.scheduleTick(pos, this, 1);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * If the turbine has at least one redstone port, production runs only when at least one port is active.
     * With no redstone ports, production is always allowed when ON.
     */
    public static boolean isRedstoneGateSatisfied(ServerLevel level, TurbineControllerBlockEntity controllerBe,
            TurbineValidation.Result result) {
        return isRedstoneGateSatisfied((Level) level, controllerBe, result);
    }

    /**
     * Redstone port modes (NONE/LOW/HIGH/DISABLED): when any port is "active", production and rotor may run.
     * Works on client for immediate rotor response; server remains authoritative via {@code setRuntimeStats}.
     */
    public static boolean isRedstoneGateSatisfied(Level level, TurbineControllerBlockEntity controllerBe,
            TurbineValidation.Result result) {
        if (controllerBe == null || result == null || !result.valid() || level == null) {
            return false;
        }
        long[] ports = controllerBe.getCachedRedstonePortPositions();
        if (ports.length == 0) {
            return true;
        }
        for (long p : ports) {
            BlockEntity be = level.getBlockEntity(BlockPos.of(p));
            if (be instanceof RedstonePortBlockEntity port && port.isRedstoneActive(level)) {
                return true;
            }
        }
        return false;
    }

    /** True when {@code pos} lies inside a validated turbine interior AABB. */
    public static boolean containsBlock(TurbineValidation.Result result, BlockPos pos) {
        return result != null && result.valid()
                && pos.getX() >= result.minX() && pos.getX() <= result.maxX()
                && pos.getY() >= result.minY() && pos.getY() <= result.maxY()
                && pos.getZ() >= result.minZ() && pos.getZ() <= result.maxZ();
    }

    /** Chunk radius for structure-change notifications (rod/blade edits). */
    public static int structureNotifyChunkRadius() {
        int maxBlocks = Math.max(Config.MAX_TURBINE_WIDTH.get(),
                Math.max(Config.MAX_TURBINE_LENGTH.get(), Config.MAX_TURBINE_HEIGHT.get()));
        return (maxBlocks + 15) / 16 + 1;
    }

    /**
     * Refreshes rod/port caches when rods or blades are placed or broken (cache is not rebuilt every tick).
     */
    public static void notifyTurbineStructureChanged(Level level, BlockPos structurePos) {
        if (level.isClientSide()) {
            TurbineRotorClientRegistry.invalidateStructure(level, structurePos);
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ChunkPos center = new ChunkPos(structurePos);
        int radius = structureNotifyChunkRadius();
        for (int cx = center.x - radius; cx <= center.x + radius; cx++) {
            for (int cz = center.z - radius; cz <= center.z + radius; cz++) {
                if (!serverLevel.hasChunk(cx, cz)) {
                    continue;
                }
                for (BlockEntity be : serverLevel.getChunk(cx, cz).getBlockEntities().values()) {
                    if (!(be instanceof TurbineControllerBlockEntity controller)) {
                        continue;
                    }
                    BlockState ctrl = serverLevel.getBlockState(controller.getBlockPos());
                    if (!ctrl.is(ModBlocks.TURBINE_CONTROLLER.get())
                            || ctrl.getValue(VISUAL) != TurbineVisualState.ON) {
                        continue;
                    }
                    Direction into = ctrl.getValue(FACING).getOpposite();
                    BlockPos start = controller.getBlockPos().relative(into);
                    TurbineValidation.Result result = TurbineValidation.validateWithRodAlignment(
                            serverLevel, start, into, -1);
                    if (!containsBlock(result, structurePos)) {
                        continue;
                    }
                    controller.setCachedResult(result);
                    BlockState ctrlState = serverLevel.getBlockState(controller.getBlockPos());
                    controller.setChanged();
                    serverLevel.sendBlockUpdated(
                            controller.getBlockPos(), ctrlState, ctrlState, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Called when a turbine redstone port neighbor signal changes. */
    public static void notifyTurbineRedstoneChanged(Level level, BlockPos portPos) {
        if (level.isClientSide()) {
            TurbineRotorClientRegistry.onClientRedstoneChanged(level, portPos);
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ChunkPos center = new ChunkPos(portPos);
        for (int cx = center.x - 1; cx <= center.x + 1; cx++) {
            for (int cz = center.z - 1; cz <= center.z + 1; cz++) {
                if (!serverLevel.hasChunk(cx, cz)) {
                    continue;
                }
                for (BlockEntity be : serverLevel.getChunk(cx, cz).getBlockEntities().values()) {
                    if (!(be instanceof TurbineControllerBlockEntity controller)) {
                        continue;
                    }
                    BlockState ctrl = serverLevel.getBlockState(controller.getBlockPos());
                    if (!ctrl.is(ModBlocks.TURBINE_CONTROLLER.get())
                            || ctrl.getValue(VISUAL) != TurbineVisualState.ON) {
                        continue;
                    }
                    for (long portLong : controller.getCachedRedstonePortPositions()) {
                        if (portPos.equals(BlockPos.of(portLong))) {
                            controller.refreshGateAndRuntime(serverLevel);
                            break;
                        }
                    }
                }
            }
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, VISUAL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    private static VoxelShape shapeFor(Direction facing) {
        return switch (facing) {
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state.getValue(FACING));
    }
}
