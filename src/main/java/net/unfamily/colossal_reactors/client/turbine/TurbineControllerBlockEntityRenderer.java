package net.unfamily.colossal_reactors.client.turbine;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.unfamily.colossal_reactors.ClientConfig;
import net.unfamily.colossal_reactors.blockentity.TurbineControllerBlockEntity;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Renders spinning turbine rods and blades from baked geometry (MC 26 render pipeline).
 * Submit path does not walk the world for blade collection.
 */
public class TurbineControllerBlockEntityRenderer
        implements BlockEntityRenderer<TurbineControllerBlockEntity, TurbineControllerBlockEntityRenderer.RotorRenderState> {

    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();

    private final BlockModelResolver blockModelResolver;
    /** Reused resolved models per BlockState within/across frames (light applied at submit). */
    private final Map<BlockState, BlockModelRenderState> modelCache = new IdentityHashMap<>();

    public TurbineControllerBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
    }

    public static final class RotorRenderState extends BlockEntityRenderState {
        boolean renderAssembly;
        float angleDegrees;
        BlockPos controllerPos = BlockPos.ZERO;
        @org.jetbrains.annotations.Nullable
        TurbineRotorGeometry geometry;
        TurbineRotorRenderHelper.LodLevel lod = TurbineRotorRenderHelper.LodLevel.FULL;
    }

    @Override
    public RotorRenderState createRenderState() {
        return new RotorRenderState();
    }

    @Override
    public void extractRenderState(
            TurbineControllerBlockEntity be,
            RotorRenderState state,
            float partialTicks,
            Vec3 cameraPosition,
            ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(be, state, breakProgress);
        state.controllerPos = be.getBlockPos();
        state.geometry = null;
        state.renderAssembly = false;

        TurbineRotorClientRegistry.ClientEntry entry = TurbineRotorClientRegistry.getEntry(be.getBlockPos());
        if (entry == null || entry.geometry == null) {
            TurbineRotorClientRegistry.ensureAssemblyState(be);
            entry = TurbineRotorClientRegistry.getEntry(be.getBlockPos());
        }
        TurbineRotorClientRegistry.ensureGloballyRenderedOnce(be);
        if (!TurbineRotorClientRegistry.shouldRunBer(be)) {
            return;
        }
        TurbineRotorAnimationManager.pollController(be, partialTicks);
        entry = TurbineRotorClientRegistry.getEntry(be.getBlockPos());
        if (entry == null || entry.geometry == null || entry.geometry.isEmpty()) {
            return;
        }
        state.renderAssembly = true;
        state.geometry = entry.geometry;
        state.angleDegrees = entry.getAngleDegrees(partialTicks, be.getBlockPos());
        state.lod = TurbineRotorClientRegistry.resolveLod(
                entry.geometry.bounds(), cameraPosition, entry.geometry.totalBladeCount());
    }

    @Override
    public void submit(
            RotorRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera) {
        if (!ClientConfig.TURBINE_ROTOR_ROTATION_ENABLED.get() || !state.renderAssembly || state.geometry == null) {
            return;
        }

        float angleRad = (float) Math.toRadians(state.angleDegrees);
        BlockPos ctrl = state.controllerPos;
        TurbineRotorGeometry.BakedRod[] rods = state.geometry.bakedRods();
        TurbineRotorRenderHelper.LodLevel lod = state.lod;

        for (int i = 0; i < rods.length; i++) {
            if (!TurbineRotorRenderHelper.shouldRenderRodAtLod(lod, i)) {
                continue;
            }
            TurbineRotorGeometry.BakedRod rod = rods[i];
            TurbineRotorRenderHelper.LodLevel rodLod =
                    lod == TurbineRotorRenderHelper.LodLevel.IMPOSTOR
                            ? TurbineRotorRenderHelper.LodLevel.RODS_ONLY
                            : lod;
            TurbineRotorRenderHelper.renderBakedRodAssembly(
                    ctrl,
                    rod,
                    angleRad,
                    rodLod,
                    poseStack,
                    (blockState, stack, lightAt) -> submitBlockModel(
                            blockState, stack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY));
        }
    }

    private void submitBlockModel(
            BlockState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int light,
            int overlay) {
        BlockModelRenderState cached = modelCache.get(state);
        if (cached == null) {
            cached = new BlockModelRenderState();
            blockModelResolver.update(cached, state, BLOCK_DISPLAY_CONTEXT);
            modelCache.put(state, cached);
        }
        if (cached.isEmpty()) {
            return;
        }
        cached.submit(poseStack, submitNodeCollector, light, overlay, 0);
    }

    @Override
    public AABB getRenderBoundingBox(TurbineControllerBlockEntity be) {
        AABB bounds = TurbineRotorClientRegistry.getRenderBounds(be);
        return bounds != null ? bounds : BlockEntityRenderer.super.getRenderBoundingBox(be);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return ClientConfig.TURBINE_ROTOR_ROTATION_ENABLED.get()
                && ClientConfig.TURBINE_ROTOR_RENDER_OFFSCREEN.get();
    }

    @Override
    public int getViewDistance() {
        return ClientConfig.getTurbineRotorRenderDistanceBlocks();
    }
}
