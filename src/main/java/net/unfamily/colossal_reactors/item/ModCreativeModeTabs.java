package net.unfamily.colossal_reactors.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.fml.ModList;
import net.unfamily.colossal_reactors.ColossalReactors;
import net.unfamily.colossal_reactors.Config;
import net.unfamily.colossal_reactors.fluid.ModFluids;
import net.unfamily.colossal_reactors.integration.mekanism.MekChemicalHelper;
import net.unfamily.colossal_reactors.item.ModMekItems;

public class ModCreativeModeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ColossalReactors.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> COLOSSAL_REACTORS_TAB =
            CREATIVE_MODE_TABS.register("colossal_reactors_tab",
                    () -> CreativeModeTab.builder()
                            .title(Component.translatable("itemGroup.colossal_reactors"))
                            .icon(() -> new ItemStack(ModItems.REACTOR_CONTROLLER.get()))
                            .displayItems((params, output) -> {
                                output.accept(ModItems.REACTOR_CONTROLLER.get());
                                output.accept(ModItems.REACTOR_BUILDER.get());
                                output.accept(ModItems.REACTOR_GLASS.get());
                                output.accept(ModItems.REACTOR_CASING.get());
                                output.accept(ModItems.REACTOR_ROD.get());
                                output.accept(ModItems.ROD_CONTROLLER.get());
                                output.accept(ModItems.POWER_PORT.get());
                                output.accept(ModItems.HIGH_COND_POWER_PORT.get());
                                output.accept(ModItems.REDSTONE_PORT.get());
                                output.accept(ModItems.RESOURCE_PORT.get());
                                output.accept(ModItems.MELTER.get());
                                output.accept(ModItems.TURBINE_CONTROLLER.get());
                                output.accept(ModItems.TURBINE_BUILDER.get());
                                output.accept(ModItems.TURBINE_GLASS.get());
                                output.accept(ModItems.TURBINE_CASING.get());
                                output.accept(ModItems.TURBINE_ROD.get());
                                output.accept(ModItems.TURBINE_BLADE.get());
                                output.accept(ModItems.TURBINE_ROD_CONTROLLER.get());
                                output.accept(ModItems.TURBINE_POWER_PORT.get());
                                output.accept(ModItems.TURBINE_HIGH_COND_POWER_PORT.get());
                                output.accept(ModItems.TURBINE_REDSTONE_PORT.get());
                                output.accept(ModItems.TURBINE_RESOURCE_PORT.get());
                                if (ModList.get().isLoaded("mekanism")) {
                                    ModMekItems.addToCreative(output);
                                }
                                if (MekChemicalHelper.isLoaded() && Config.ENABLE_RADIATION_MANAGEMENT.get()) {
                                    output.accept(ModItems.RADIATION_SCRUBBER.get());
                                    output.accept(ModItems.RADIATION_CURE.get());
                                }
                                for (var item : ModItems.HEATING_COIL_OFF_ITEMS) output.accept(item.get());
                                output.accept(ModItems.URANIUM_ORE.get());
                                output.accept(ModItems.DEEPSLATE_URANIUM_ORE.get());
                                output.accept(ModItems.LEAD_ORE.get());
                                output.accept(ModItems.DEEPSLATE_LEAD_ORE.get());
                                output.accept(ModItems.BORON_ORE.get());
                                output.accept(ModItems.DEEPSLATE_BORON_ORE.get());
                                output.accept(ModItems.CHROMIUM_ORE.get());
                                output.accept(ModItems.DEEPSLATE_CHROMIUM_ORE.get());
                                output.accept(ModItems.CALIFORNIUM_END_ORE.get());
                                output.accept(ModItems.URANIUM_BLOCK.get());
                                output.accept(ModItems.URANIUM_RAW_BLOCK.get());
                                output.accept(ModItems.LEAD_BLOCK.get());
                                output.accept(ModItems.RAW_LEAD_BLOCK.get());
                                output.accept(ModItems.BORON_BLOCK.get());
                                output.accept(ModItems.RAW_BORON_BLOCK.get());
                                output.accept(ModItems.GRAPHITE_BLOCK.get());
                                output.accept(ModItems.CALIFORNIUM_BLOCK.get());
                                output.accept(ModItems.RED_CAKE_BLOCK.get());
                                output.accept(ModItems.AZURITE_BLOCK.get());
                                output.accept(ModItems.TOUGH_ALLOY_BLOCK.get());
                                output.accept(ModItems.CHROMIUM_BLOCK.get());
                                output.accept(ModItems.CHROMIUM_RAW_BLOCK.get());
                                output.accept(ModItems.STAINLESS_STEEL_BLOCK.get());
                                output.accept(ModItems.RAW_URANIUM.get());
                                output.accept(ModItems.URANIUM_INGOT.get());
                                output.accept(ModItems.LEAD_RAW.get());
                                output.accept(ModItems.BORON_RAW.get());
                                output.accept(ModItems.BORON_INGOT.get());
                                output.accept(ModItems.GRAPHITE_INGOT.get());
                                output.accept(ModItems.AZURITE_INGOT.get());
                                output.accept(ModItems.CALIFORNIUM_CRYSTALS.get());
                                output.accept(ModItems.RED_CAKE.get());
                                output.accept(ModItems.LEAD_INGOT.get());
                                output.accept(ModItems.UNREFINED_TOUGH_ALLOY.get());
                                output.accept(ModItems.TOUGH_ALLOY_INGOT.get());
                                output.accept(ModItems.CHROMIUM_RAW.get());
                                output.accept(ModItems.CHROMIUM_INGOT.get());
                                output.accept(ModItems.CHROMIUM_DUST.get());
                                output.accept(ModItems.UNREFINED_STAINLESS_STEEL.get());
                                output.accept(ModItems.STAINLESS_STEEL_INGOT.get());
                                output.accept(ModItems.URANIUM_DUST.get());
                                output.accept(ModItems.LEAD_DUST.get());
                                output.accept(ModItems.BORON_DUST.get());
                                output.accept(ModItems.NUCLEAR_WASTE.get());
                                output.accept(ModItems.CATALYST_BREEZIUM.get());
                                output.accept(ModFluids.MOLTEN_TOUGH_ALLOY.bucketItem());
                                output.accept(ModFluids.MOLTEN_STAINLESS_STEEL.bucketItem());
                                output.accept(ModFluids.ENDER_GOO.bucketItem());
                                output.accept(ModFluids.GELID_BREEZIUM.bucketItem());
                                if (net.unfamily.colossal_reactors.ColossalReactors.STEAM_GAS != null
                                        && net.unfamily.colossal_reactors.ColossalReactors.STEAM_GAS.isBucketReady()) {
                                    output.accept(net.unfamily.colossal_reactors.ColossalReactors.STEAM_GAS.bucketItem());
                                }
                            })
                            .build());

    private ModCreativeModeTabs() {}
}
