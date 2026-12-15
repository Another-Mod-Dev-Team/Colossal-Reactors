package net.unfamily.colossal_reactors.block;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.unfamily.colossal_reactors.ColossalReactors;
import net.unfamily.colossal_reactors.heatingcoil.HeatingCoilRegistry;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ColossalReactors.MODID);

    /** Heating coil blocks (off and on per coil id); filled in static block below. */
    public static final List<DeferredBlock<HeatingCoilBlock>> HEATING_COIL_BLOCKS = new ArrayList<>();

    public static final DeferredBlock<ReactorGlassBlock> REACTOR_GLASS = BLOCKS.register("reactor_glass",
            ReactorGlassBlock::new);

    public static final DeferredBlock<Block> REACTOR_CASING = BLOCKS.register("reactor_casing",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)));

    public static final DeferredBlock<ReactorControllerBlock> REACTOR_CONTROLLER = BLOCKS.register("reactor_controller",
            () -> new ReactorControllerBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .noOcclusion()));

    public static final DeferredBlock<ReactorRodBlock> REACTOR_ROD = BLOCKS.register("reactor_rod",
            () -> new ReactorRodBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .noOcclusion()));

    public static final DeferredBlock<PowerPortBlock> POWER_PORT = BLOCKS.register("power_port",
            () -> new PowerPortBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)));
    public static final DeferredBlock<HighCondPowerPortBlock> HIGH_COND_POWER_PORT = BLOCKS.register("high_cond_power_port",
            () -> new HighCondPowerPortBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)));
    public static final DeferredBlock<RedstonePortBlock> REDSTONE_PORT = BLOCKS.register("redstone_port",
            () -> new RedstonePortBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .isRedstoneConductor((state, level, pos) -> false)));
    public static final DeferredBlock<ResourcePortBlock> RESOURCE_PORT = BLOCKS.register("resource_port",
            () -> new ResourcePortBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)));

    public static final DeferredBlock<MelterBlock> MELTER = BLOCKS.register("melter",
            () -> new MelterBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<RadiationScrubberBlock> RADIATION_SCRUBBER = BLOCKS.register("radiation_scrubber",
            () -> new RadiationScrubberBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> ROD_CONTROLLER = BLOCKS.register("rod_controller",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)));

    public static final DeferredBlock<ReactorBuilderBlock> REACTOR_BUILDER = BLOCKS.register("reactor_builder",
            () -> new ReactorBuilderBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)));

    // ----- Turbine (shell blocks, no block entities yet) -----
    public static final DeferredBlock<Block> TURBINE_CASING = BLOCKS.register("turbine_casing",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<TurbineGlassBlock> TURBINE_GLASS = BLOCKS.register("turbine_glass",
            TurbineGlassBlock::new);
    public static final DeferredBlock<TurbineControllerBlock> TURBINE_CONTROLLER = BLOCKS.register("turbine_controller",
            () -> new TurbineControllerBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<TurbinePowerPortBlock> TURBINE_POWER_PORT = BLOCKS.register("turbine_power_port",
            () -> new TurbinePowerPortBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<TurbineHighCondPowerPortBlock> TURBINE_HIGH_COND_POWER_PORT = BLOCKS.register("turbine_high_cond_power_port",
            () -> new TurbineHighCondPowerPortBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<TurbineRedstonePortBlock> TURBINE_REDSTONE_PORT = BLOCKS.register("turbine_redstone_port",
            () -> new TurbineRedstonePortBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<TurbineResourcePortBlock> TURBINE_RESOURCE_PORT = BLOCKS.register("turbine_resource_port",
            () -> new TurbineResourcePortBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<TurbineBuilderBlock> TURBINE_BUILDER = BLOCKS.register("turbine_builder",
            () -> new TurbineBuilderBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<TurbineRodBlock> TURBINE_ROD = BLOCKS.register("turbine_rod",
            () -> new TurbineRodBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<TurbineBladeBlock> TURBINE_BLADE = BLOCKS.register("turbine_blade",
            () -> new TurbineBladeBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(-1.0f, 3600000.0f)
                    .noCollission()
                    .noOcclusion()
                    .noLootTable()));
    public static final DeferredBlock<TurbineRodControllerBlock> TURBINE_ROD_CONTROLLER = BLOCKS.register("turbine_rod_controller",
            () -> new TurbineRodControllerBlock(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops()));

    // Resource ores (stone + deepslate)
    public static final DeferredBlock<Block> URANIUM_ORE = BLOCKS.register("uranium_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(3.0f, 3.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> DEEPSLATE_URANIUM_ORE = BLOCKS.register("deep_uranium_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.DEEPSLATE)
                    .strength(4.5f, 3.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> LEAD_ORE = BLOCKS.register("lead_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(3.0f, 3.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> DEEPSLATE_LEAD_ORE = BLOCKS.register("deep_lead_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.DEEPSLATE)
                    .strength(4.5f, 3.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> BORON_ORE = BLOCKS.register("boron_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(3.0f, 3.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> DEEPSLATE_BORON_ORE = BLOCKS.register("deep_boron_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.DEEPSLATE)
                    .strength(4.5f, 3.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> CHROMIUM_ORE = BLOCKS.register("chromium_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(3.0f, 3.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> DEEPSLATE_CHROMIUM_ORE = BLOCKS.register("deep_chromium_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.DEEPSLATE)
                    .strength(4.5f, 3.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> CALIFORNIUM_END_ORE = BLOCKS.register("californium_end_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(3.0f, 9.0f)
                    .requiresCorrectToolForDrops()));

    // Storage and raw blocks
    public static final DeferredBlock<Block> URANIUM_BLOCK = BLOCKS.register("uranium_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> URANIUM_RAW_BLOCK = BLOCKS.register("uranium_raw_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> CHROMIUM_BLOCK = BLOCKS.register("chromium_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> CHROMIUM_RAW_BLOCK = BLOCKS.register("chromium_raw_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> STAINLESS_STEEL_BLOCK = BLOCKS.register("stainless_steel_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> LEAD_BLOCK = BLOCKS.register("lead_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> RAW_LEAD_BLOCK = BLOCKS.register("raw_lead_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> BORON_BLOCK = BLOCKS.register("boron_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.COPPER)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> RAW_BORON_BLOCK = BLOCKS.register("raw_boron_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.COPPER)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> GRAPHITE_BLOCK = BLOCKS.register("graphite_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> AZURITE_BLOCK = BLOCKS.register("azurite_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> TOUGH_ALLOY_BLOCK = BLOCKS.register("tough_alloy_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> CALIFORNIUM_BLOCK = BLOCKS.register("californium_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> RED_CAKE_BLOCK = BLOCKS.register("red_cake_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .sound(SoundType.STONE)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));

    static {
        for (ResourceLocation coilId : HeatingCoilRegistry.getBuiltinCoilIds()) {
            String path = coilId.getPath();
            BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                    .sound(SoundType.METAL)
                    .strength(2.0f)
                    .requiresCorrectToolForDrops();
            HEATING_COIL_BLOCKS.add(BLOCKS.register(path + "_off",
                    () -> new HeatingCoilBlock(props, coilId, false)));
            HEATING_COIL_BLOCKS.add(BLOCKS.register(path + "_on",
                    () -> new HeatingCoilBlock(props, coilId, true)));
        }
    }

    /** Returns the heating coil block for the given id and on state, or null. */
    public static Block getHeatingCoilBlock(ResourceLocation coilId, boolean isOn) {
        for (DeferredBlock<HeatingCoilBlock> db : HEATING_COIL_BLOCKS) {
            HeatingCoilBlock b = db.get();
            if (b.getCoilId().equals(coilId) && b.isOn() == isOn) return b;
        }
        return null;
    }

    public static boolean isPowerPort(BlockState state) {
        return state.is(POWER_PORT.get()) || state.is(HIGH_COND_POWER_PORT.get());
    }

    private ModBlocks() {}
}
