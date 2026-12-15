package net.unfamily.colossal_reactors.item;

import net.minecraft.resources.ResourceLocation;
import net.unfamily.colossal_reactors.ColossalReactors;
import net.unfamily.colossal_reactors.block.ModBlocks;
import net.unfamily.colossal_reactors.heatingcoil.HeatingCoilRegistry;
import net.unfamily.colossal_reactors.item.RadiationCureItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ColossalReactors.MODID);

    /** Heating coil items: OFF and ON per coil (for registration). */
    public static final List<DeferredItem<BlockItem>> HEATING_COIL_ITEMS = new ArrayList<>();
    /** Heating coil OFF items only (for creative tab; ON items are not shown there). */
    public static final List<DeferredItem<BlockItem>> HEATING_COIL_OFF_ITEMS = new ArrayList<>();

    public static final DeferredItem<BlockItem> REACTOR_GLASS = ITEMS.register("reactor_glass",
            () -> new BlockItem(ModBlocks.REACTOR_GLASS.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> REACTOR_CASING = ITEMS.register("reactor_casing",
            () -> new BlockItem(ModBlocks.REACTOR_CASING.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> REACTOR_CONTROLLER = ITEMS.register("reactor_controller",
            () -> new BlockItem(ModBlocks.REACTOR_CONTROLLER.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> REACTOR_ROD = ITEMS.register("reactor_rod",
            () -> new BlockItem(ModBlocks.REACTOR_ROD.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> POWER_PORT = ITEMS.register("power_port",
            () -> new ScalingPortBlockItem(ModBlocks.POWER_PORT.get(), new Item.Properties(),
                    ScalingPortBlockItem.Kind.REACTOR_POWER_INT));
    public static final DeferredItem<BlockItem> HIGH_COND_POWER_PORT = ITEMS.register("high_cond_power_port",
            () -> new ScalingPortBlockItem(ModBlocks.HIGH_COND_POWER_PORT.get(), new Item.Properties(),
                    ScalingPortBlockItem.Kind.REACTOR_POWER_LONG));
    public static final DeferredItem<BlockItem> REDSTONE_PORT = ITEMS.register("redstone_port",
            () -> new BlockItem(ModBlocks.REDSTONE_PORT.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> RESOURCE_PORT = ITEMS.register("resource_port",
            () -> new ScalingPortBlockItem(ModBlocks.RESOURCE_PORT.get(), new Item.Properties(),
                    ScalingPortBlockItem.Kind.REACTOR_RESOURCE));
    public static final DeferredItem<BlockItem> MELTER = ITEMS.register("melter",
            () -> new BlockItem(ModBlocks.MELTER.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> RADIATION_SCRUBBER = ITEMS.register("radiation_scrubber",
            () -> new BlockItem(ModBlocks.RADIATION_SCRUBBER.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> ROD_CONTROLLER = ITEMS.register("rod_controller",
            () -> new BlockItem(ModBlocks.ROD_CONTROLLER.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> REACTOR_BUILDER = ITEMS.register("reactor_builder",
            () -> new BlockItem(ModBlocks.REACTOR_BUILDER.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TURBINE_CASING = ITEMS.register("turbine_casing",
            () -> new BlockItem(ModBlocks.TURBINE_CASING.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TURBINE_GLASS = ITEMS.register("turbine_glass",
            () -> new BlockItem(ModBlocks.TURBINE_GLASS.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TURBINE_CONTROLLER = ITEMS.register("turbine_controller",
            () -> new BlockItem(ModBlocks.TURBINE_CONTROLLER.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TURBINE_POWER_PORT = ITEMS.register("turbine_power_port",
            () -> new ScalingPortBlockItem(ModBlocks.TURBINE_POWER_PORT.get(), new Item.Properties(),
                    ScalingPortBlockItem.Kind.TURBINE_POWER_INT));
    public static final DeferredItem<BlockItem> TURBINE_HIGH_COND_POWER_PORT = ITEMS.register("turbine_high_cond_power_port",
            () -> new ScalingPortBlockItem(ModBlocks.TURBINE_HIGH_COND_POWER_PORT.get(), new Item.Properties(),
                    ScalingPortBlockItem.Kind.TURBINE_POWER_LONG));
    public static final DeferredItem<BlockItem> TURBINE_REDSTONE_PORT = ITEMS.register("turbine_redstone_port",
            () -> new BlockItem(ModBlocks.TURBINE_REDSTONE_PORT.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TURBINE_RESOURCE_PORT = ITEMS.register("turbine_resource_port",
            () -> new ScalingPortBlockItem(ModBlocks.TURBINE_RESOURCE_PORT.get(), new Item.Properties(),
                    ScalingPortBlockItem.Kind.TURBINE_RESOURCE));
    public static final DeferredItem<BlockItem> TURBINE_BUILDER = ITEMS.register("turbine_builder",
            () -> new BlockItem(ModBlocks.TURBINE_BUILDER.get(), new Item.Properties()));
    public static final DeferredItem<TurbineRodItem> TURBINE_ROD = ITEMS.register("turbine_rod",
            () -> new TurbineRodItem(ModBlocks.TURBINE_ROD.get(), new Item.Properties()));
    public static final DeferredItem<TurbineBladeItem> TURBINE_BLADE = ITEMS.register("turbine_blade",
            () -> new TurbineBladeItem(ModBlocks.TURBINE_BLADE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TURBINE_ROD_CONTROLLER = ITEMS.register("turbine_rod_controller",
            () -> new BlockItem(ModBlocks.TURBINE_ROD_CONTROLLER.get(), new Item.Properties()));
    public static final DeferredItem<Item> URANIUM_INGOT = ITEMS.register("uranium_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> NUCLEAR_WASTE = ITEMS.register("nuclear_waste",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CATALYST_BREEZIUM = ITEMS.register("catalyst_breezium",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> RADIATION_CURE = ITEMS.register("radiation_cure",
            () -> new RadiationCureItem(new Item.Properties().stacksTo(16)));

    // Resource block items
    public static final DeferredItem<BlockItem> URANIUM_ORE = ITEMS.register("uranium_ore",
            () -> new BlockItem(ModBlocks.URANIUM_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> DEEPSLATE_URANIUM_ORE = ITEMS.register("deep_uranium_ore",
            () -> new BlockItem(ModBlocks.DEEPSLATE_URANIUM_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> LEAD_ORE = ITEMS.register("lead_ore",
            () -> new BlockItem(ModBlocks.LEAD_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> DEEPSLATE_LEAD_ORE = ITEMS.register("deep_lead_ore",
            () -> new BlockItem(ModBlocks.DEEPSLATE_LEAD_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BORON_ORE = ITEMS.register("boron_ore",
            () -> new BlockItem(ModBlocks.BORON_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> DEEPSLATE_BORON_ORE = ITEMS.register("deep_boron_ore",
            () -> new BlockItem(ModBlocks.DEEPSLATE_BORON_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CHROMIUM_ORE = ITEMS.register("chromium_ore",
            () -> new BlockItem(ModBlocks.CHROMIUM_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> DEEPSLATE_CHROMIUM_ORE = ITEMS.register("deep_chromium_ore",
            () -> new BlockItem(ModBlocks.DEEPSLATE_CHROMIUM_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CALIFORNIUM_END_ORE = ITEMS.register("californium_end_ore",
            () -> new BlockItem(ModBlocks.CALIFORNIUM_END_ORE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> URANIUM_BLOCK = ITEMS.register("uranium_block",
            () -> new BlockItem(ModBlocks.URANIUM_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> URANIUM_RAW_BLOCK = ITEMS.register("uranium_raw_block",
            () -> new BlockItem(ModBlocks.URANIUM_RAW_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> LEAD_BLOCK = ITEMS.register("lead_block",
            () -> new BlockItem(ModBlocks.LEAD_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> RAW_LEAD_BLOCK = ITEMS.register("raw_lead_block",
            () -> new BlockItem(ModBlocks.RAW_LEAD_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BORON_BLOCK = ITEMS.register("boron_block",
            () -> new BlockItem(ModBlocks.BORON_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> RAW_BORON_BLOCK = ITEMS.register("raw_boron_block",
            () -> new BlockItem(ModBlocks.RAW_BORON_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> GRAPHITE_BLOCK = ITEMS.register("graphite_block",
            () -> new BlockItem(ModBlocks.GRAPHITE_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> AZURITE_BLOCK = ITEMS.register("azurite_block",
            () -> new BlockItem(ModBlocks.AZURITE_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TOUGH_ALLOY_BLOCK = ITEMS.register("tough_alloy_block",
            () -> new BlockItem(ModBlocks.TOUGH_ALLOY_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CHROMIUM_BLOCK = ITEMS.register("chromium_block",
            () -> new BlockItem(ModBlocks.CHROMIUM_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CHROMIUM_RAW_BLOCK = ITEMS.register("chromium_raw_block",
            () -> new BlockItem(ModBlocks.CHROMIUM_RAW_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> STAINLESS_STEEL_BLOCK = ITEMS.register("stainless_steel_block",
            () -> new BlockItem(ModBlocks.STAINLESS_STEEL_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CALIFORNIUM_BLOCK = ITEMS.register("californium_block",
            () -> new BlockItem(ModBlocks.CALIFORNIUM_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> RED_CAKE_BLOCK = ITEMS.register("red_cake_block",
            () -> new BlockItem(ModBlocks.RED_CAKE_BLOCK.get(), new Item.Properties()));

    // Raw materials and ingots
    public static final DeferredItem<Item> RAW_URANIUM = ITEMS.register("raw_uranium",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LEAD_RAW = ITEMS.register("lead_raw",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BORON_RAW = ITEMS.register("boron_raw",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BORON_INGOT = ITEMS.register("boron_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> GRAPHITE_INGOT = ITEMS.register("graphite_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> AZURITE_INGOT = ITEMS.register("azurite_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CALIFORNIUM_CRYSTALS = ITEMS.register("californium_crystals",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> RED_CAKE = ITEMS.register("red_cake",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LEAD_INGOT = ITEMS.register("lead_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> TOUGH_ALLOY_INGOT = ITEMS.register("tough_alloy_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> UNREFINED_TOUGH_ALLOY = ITEMS.register("unrefined_tough_alloy",
            () -> new Item(new Item.Properties()));

    // Dusts (for crusher/enriching integration)
    public static final DeferredItem<Item> URANIUM_DUST = ITEMS.register("uranium_dust",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LEAD_DUST = ITEMS.register("lead_dust",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BORON_DUST = ITEMS.register("boron_dust",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> CHROMIUM_RAW = ITEMS.register("chromium_raw",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CHROMIUM_INGOT = ITEMS.register("chromium_ingot",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CHROMIUM_DUST = ITEMS.register("chromium_dust",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> UNREFINED_STAINLESS_STEEL = ITEMS.register("unrefined_stainless_steel",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> STAINLESS_STEEL_INGOT = ITEMS.register("stainless_steel_ingot",
            () -> new Item(new Item.Properties()));

    /** GuideME navigation icon only — not shown in creative tab. */
    public static final DeferredItem<Item> GETTING_STARTED = ITEMS.register("getting_started",
            () -> new Item(new Item.Properties()));

    static {
        for (ResourceLocation coilId : HeatingCoilRegistry.getBuiltinCoilIds()) {
            String path = coilId.getPath();
            DeferredItem<BlockItem> offItem = ITEMS.register(path + "_off",
                    () -> new BlockItem(ModBlocks.getHeatingCoilBlock(coilId, false), new Item.Properties()));
            HEATING_COIL_ITEMS.add(offItem);
            HEATING_COIL_OFF_ITEMS.add(offItem);
            HEATING_COIL_ITEMS.add(ITEMS.register(path + "_on",
                    () -> new BlockItem(ModBlocks.getHeatingCoilBlock(coilId, true), new Item.Properties())));
        }
    }

    private ModItems() {}
}
