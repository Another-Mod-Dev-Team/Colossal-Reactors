package net.unfamily.colossal_reactors;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.unfamily.colossal_reactors.integration.mekanism.MekChemicalHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.unfamily.iskalib.gas.GasRegistrationRegisters;
import net.unfamily.iskalib.gas.IskaLibGases;
import net.unfamily.iskalib.gas.RegisteredGas;
import net.unfamily.colossal_reactors.block.ModBlocks;
import net.unfamily.colossal_reactors.fluid.ModFluids;
import net.unfamily.colossal_reactors.blockentity.ModBlockEntities;
import net.unfamily.colossal_reactors.blockentity.HighCondPowerPortBlockEntity;
import net.unfamily.colossal_reactors.blockentity.PowerPortBlockEntity;
import net.unfamily.colossal_reactors.blockentity.ReactorBuilderBlockEntity;
import net.unfamily.colossal_reactors.blockentity.TurbineBuilderBlockEntity;
import net.unfamily.colossal_reactors.blockentity.ResourcePortBlockEntity;
import net.unfamily.colossal_reactors.blockentity.TurbineHighCondPowerPortBlockEntity;
import net.unfamily.colossal_reactors.blockentity.TurbinePowerPortBlockEntity;
import net.unfamily.colossal_reactors.blockentity.TurbineResourcePortBlockEntity;
import net.unfamily.colossal_reactors.item.ModCreativeModeTabs;
import net.unfamily.colossal_reactors.item.ModItems;
import net.unfamily.colossal_reactors.item.ModMekItems;
import net.unfamily.colossal_reactors.menu.ModMenuTypes;
import net.unfamily.colossal_reactors.blockentity.HeatingCoilBlockEntity;
import net.unfamily.colossal_reactors.blockentity.RadiationScrubberBlockEntity;
import net.unfamily.colossal_reactors.client.ColossalClientSetup;
import net.unfamily.colossal_reactors.client.ColossalReactorsClientEvents;
import net.unfamily.colossal_reactors.client.GuideMeRegistration;
import net.unfamily.colossal_reactors.crafting.ModColossalRecipes;
import net.unfamily.colossal_reactors.datapack.LoadDataReloadListener;
import net.unfamily.colossal_reactors.network.ModPayloads;
import net.unfamily.colossal_reactors.network.BuilderPreviewServerEvents;
import net.unfamily.colossal_reactors.integration.brandonscore.BrandonScoreIntegration;
import net.unfamily.colossal_reactors.client.ColossalModelLoaders;
import net.unfamily.colossal_reactors.client.turbine.TurbineRotorClientRegistration;
import net.unfamily.iskalib.client.marker.VanillaWorldMarkerClientHooks;

@Mod(ColossalReactors.MODID)
public class ColossalReactors {
    public static final String MODID = "colossal_reactors";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Registered via {@link IskaLibGases} on {@link ModBlocks#BLOCKS} / {@link ModItems#ITEMS} / {@link ModFluids}. */
    public static RegisteredGas STEAM_GAS;

    private static final Identifier LOAD_DATA_RELOAD_ID = Identifier.fromNamespaceAndPath(MODID, "load_data");

    public ColossalReactors(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);

        NeoForge.EVENT_BUS.addListener(this::onAddServerReloadListeners);

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        if (ModList.get().isLoaded("mekanism")) {
            ModMekItems.MEK_ITEMS.register(modEventBus);
            net.unfamily.colossal_reactors.integration.mekanism.ModMekanismChemicals.CHEMICALS.register(modEventBus);
        }
        ModFluids.register(modEventBus);

        // Gas (steam): NeoForge 26.x via iska_lib — uses this mod's deferred registers (no second registrar).
        STEAM_GAS = IskaLibGases.registerGas(
                modEventBus,
                new GasRegistrationRegisters(
                        ModFluids.FLUID_TYPES,
                        ModFluids.FLUIDS,
                        ModBlocks.BLOCKS,
                        ModItems.ITEMS),
                MODID,
                "steam",
                0xFFE8F0F0);
        ModBlockEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModPayloads.register(modEventBus);
        net.unfamily.colossal_reactors.data.ModConditions.CONDITION_CODECS.register(modEventBus);
        net.unfamily.colossal_reactors.world.ModBiomeModifiers.BIOME_MODIFIER_SERIALIZERS.register(modEventBus);
        ModCreativeModeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModColossalRecipes.register(modEventBus);
        modEventBus.addListener(this::registerCapabilities);

        // GuideME is client-only; ModList check is enough on dedicated servers.
        GuideMeRegistration.register();

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            modEventBus.addListener(FMLClientSetupEvent.class, e -> e.enqueueWork(() -> {
                NeoForge.EVENT_BUS.register(ColossalReactorsClientEvents.class);
                VanillaWorldMarkerClientHooks.registerIfNeeded(NeoForge.EVENT_BUS);
            }));
            modEventBus.addListener(AddClientReloadListenersEvent.class, ColossalReactors::onAddClientReloadListeners);
            modEventBus.addListener(RegisterMenuScreensEvent.class, ColossalClientSetup::registerMenuScreens);
            modEventBus.addListener(net.neoforged.neoforge.client.event.ModelEvent.RegisterLoaders.class, ColossalModelLoaders::registerModelLoaders);
            modEventBus.addListener(EntityRenderersEvent.RegisterRenderers.class, TurbineRotorClientRegistration::registerRenderers);
            modEventBus.addListener(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources.class, net.unfamily.colossal_reactors.client.ReactorRodColors::register);
            modEventBus.addListener(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult.class, TurbineRotorClientRegistration::onModifyBakingResult);
        }

    }

    /** Server / integrated server: native recipes via RecipeManager; {@code load/} for heating-coil retrocompat only. */
    private void onAddServerReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(LOAD_DATA_RELOAD_ID, new LoadDataReloadListener());
    }

    /** Client resource reload: heating coils under {@code load/} retrocompat paths. */
    private static void onAddClientReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(LOAD_DATA_RELOAD_ID, new LoadDataReloadListener());
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        IskaLibGases.registerCapabilities(event);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.RESOURCE_PORT_BE.get(),
                (be, direction) -> ((ResourcePortBlockEntity) be).getItemResourceHandlerForCapability());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.RESOURCE_PORT_BE.get(),
                (be, direction) -> ((ResourcePortBlockEntity) be).getFluidResourceHandlerForCapability());
        registerResourcePortChemicalCapabilities(event);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.REACTOR_BUILDER_BE.get(),
                (be, direction) -> ((ReactorBuilderBlockEntity) be).getItemResourceHandlerForCapability());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.REACTOR_BUILDER_BE.get(),
                (be, direction) -> ((ReactorBuilderBlockEntity) be).getFluidResourceCapability());
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.TURBINE_BUILDER_BE.get(),
                (be, direction) -> ((TurbineBuilderBlockEntity) be).getItemResourceHandlerForCapability());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.TURBINE_BUILDER_BE.get(),
                (be, direction) -> ((TurbineBuilderBlockEntity) be).getFluidResourceCapability());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.POWER_PORT_BE.get(),
                (be, direction) -> ((PowerPortBlockEntity) be).getEnergyHandlerForCapability());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.HIGH_COND_POWER_PORT_BE.get(),
                (be, direction) -> ((HighCondPowerPortBlockEntity) be).getEnergyHandlerForCapability());
        BrandonScoreIntegration.registerHighCondPowerPortCapabilities(event);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.TURBINE_RESOURCE_PORT_BE.get(),
                (be, direction) -> ((TurbineResourcePortBlockEntity) be).getItemResourceHandlerForCapability());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.TURBINE_RESOURCE_PORT_BE.get(),
                (be, direction) -> ((TurbineResourcePortBlockEntity) be).getFluidResourceHandlerForCapability());
        registerTurbineResourcePortChemicalCapabilities(event);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.TURBINE_POWER_PORT_BE.get(),
                (be, direction) -> ((TurbinePowerPortBlockEntity) be).getEnergyHandlerForCapability());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.TURBINE_HIGH_COND_POWER_PORT_BE.get(),
                (be, direction) -> ((TurbineHighCondPowerPortBlockEntity) be).getEnergyHandlerForCapability());
        BrandonScoreIntegration.registerTurbineHighCondPowerPortCapabilities(event);
        // Heating coil: by default only front face accepts items/fluids/energy; all_sides overrides that; no_* disables type
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.HEATING_COIL_BE.get(),
                (be, direction) -> ((HeatingCoilBlockEntity) be).allowsCapabilityOnSide(direction)
                        && ((HeatingCoilBlockEntity) be).acceptsItemCapability()
                        ? ((HeatingCoilBlockEntity) be).getItemResourceHandlerForCapability()
                        : null);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.HEATING_COIL_BE.get(),
                (be, direction) -> ((HeatingCoilBlockEntity) be).allowsCapabilityOnSide(direction)
                        && ((HeatingCoilBlockEntity) be).acceptsFluidCapability()
                        ? ((HeatingCoilBlockEntity) be).getFluidResourceHandlerForCapability()
                        : null);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.HEATING_COIL_BE.get(),
                (be, direction) -> ((HeatingCoilBlockEntity) be).allowsCapabilityOnSide(direction)
                        && ((HeatingCoilBlockEntity) be).acceptsEnergyCapability()
                        ? ((HeatingCoilBlockEntity) be).getEnergyHandlerForCapability()
                        : null);
        registerHeatingCoilChemicalCapability(event);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.MELTER_BE.get(),
                (be, direction) -> ((net.unfamily.colossal_reactors.blockentity.MelterBlockEntity) be).getItemResourceHandlerForCapability());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.MELTER_BE.get(),
                (be, direction) -> ((net.unfamily.colossal_reactors.blockentity.MelterBlockEntity) be).getFluidResourceHandlerForCapability());
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.RADIATION_SCRUBBER_BE.get(),
                (be, direction) -> ((net.unfamily.colossal_reactors.blockentity.RadiationScrubberBlockEntity) be).getItemResourceHandlerForCapability());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.RADIATION_SCRUBBER_BE.get(),
                (be, direction) -> ((net.unfamily.colossal_reactors.blockentity.RadiationScrubberBlockEntity) be).getEnergyHandlerForCapability());
        registerRadiationScrubberChemicalCapability(event);
    }

    @SuppressWarnings("unchecked")
    private static void registerResourcePortChemicalCapabilities(RegisterCapabilitiesEvent event) {
        try {
            if (!MekChemicalHelper.isLoaded()) return;
            Class<?> capsClass = Class.forName("mekanism.common.capabilities.Capabilities");
            Object chemicalMulti = capsClass.getField("CHEMICAL").get(null);
            Object blockCap = chemicalMulti.getClass().getMethod("block").invoke(chemicalMulti);
            event.registerBlockEntity(
                    (BlockCapability<Object, Direction>) blockCap,
                    ModBlockEntities.RESOURCE_PORT_BE.get(),
                    (ResourcePortBlockEntity be, Direction direction) -> be.getChemicalHandlerForCapability());
        } catch (Throwable t) {
            LOGGER.debug("Could not register Resource Port chemical capability: {}", t.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static void registerTurbineResourcePortChemicalCapabilities(RegisterCapabilitiesEvent event) {
        try {
            if (!MekChemicalHelper.isLoaded()) return;
            Class<?> capsClass = Class.forName("mekanism.common.capabilities.Capabilities");
            Object chemicalMulti = capsClass.getField("CHEMICAL").get(null);
            Object blockCap = chemicalMulti.getClass().getMethod("block").invoke(chemicalMulti);
            event.registerBlockEntity(
                    (BlockCapability<Object, Direction>) blockCap,
                    ModBlockEntities.TURBINE_RESOURCE_PORT_BE.get(),
                    (TurbineResourcePortBlockEntity be, Direction direction) -> be.getChemicalHandlerForCapability());
        } catch (Throwable t) {
            LOGGER.debug("Could not register Turbine Resource Port chemical capability: {}", t.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static void registerHeatingCoilChemicalCapability(RegisterCapabilitiesEvent event) {
        try {
            if (!MekChemicalHelper.isLoaded()) return;
            Class<?> capsClass = Class.forName("mekanism.common.capabilities.Capabilities");
            Object chemicalMulti = capsClass.getField("CHEMICAL").get(null);
            Object blockCap = chemicalMulti.getClass().getMethod("block").invoke(chemicalMulti);
            event.registerBlockEntity(
                    (BlockCapability<Object, Direction>) blockCap,
                    ModBlockEntities.HEATING_COIL_BE.get(),
                    (HeatingCoilBlockEntity be, Direction direction) -> be.allowsCapabilityOnSide(direction)
                            && be.acceptsChemicalCapability()
                            ? be.getChemicalHandlerForCapability()
                            : null);
        } catch (Throwable t) {
            LOGGER.debug("Could not register Heating Coil chemical capability: {}", t.getMessage());
        }
    }

    /** Registers Mekanism CHEMICAL block capability for Radiation Scrubber when Mekanism is loaded (reflection). */
    @SuppressWarnings("unchecked")
    private static void registerRadiationScrubberChemicalCapability(RegisterCapabilitiesEvent event) {
        try {
            if (!MekChemicalHelper.isLoaded()) return;
            Class<?> capsClass = Class.forName("mekanism.common.capabilities.Capabilities");
            Object chemicalMulti = capsClass.getField("CHEMICAL").get(null);
            Object blockCap = chemicalMulti.getClass().getMethod("block").invoke(chemicalMulti);
            event.registerBlockEntity(
                    (BlockCapability<Object, Direction>) blockCap,
                    ModBlockEntities.RADIATION_SCRUBBER_BE.get(),
                    (RadiationScrubberBlockEntity be, Direction direction) -> be.getChemicalHandler());
        } catch (Throwable t) {
            LOGGER.debug("Could not register Radiation Scrubber chemical capability: {}", t.getMessage());
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        NeoForge.EVENT_BUS.register(BuilderPreviewServerEvents.class);
        NeoForge.EVENT_BUS.register(net.unfamily.colossal_reactors.network.BuilderBuildLockEvents.class);
        net.unfamily.colossal_reactors.config.ColossalAcmRules.register();
        LOGGER.debug("Colossal Reactors common setup");
        LOGGER.info("Reactor validation debug (dev.001_reactor_validation_debug): {}", Config.REACTOR_VALIDATION_DEBUG.get());
        LOGGER.info("Reactor simulation debug (dev.002_reactor_simulation_debug): {}", Config.REACTOR_SIMULATION_DEBUG.get());
    }

    // NOTE: Datagen uses GatherDataEvent.Server / GatherDataEvent.Client on NeoForge 26+.
}
