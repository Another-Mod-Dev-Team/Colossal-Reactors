package net.unfamily.colossal_reactors.client.turbine;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.unfamily.colossal_reactors.ClientConfig;
import net.unfamily.colossal_reactors.blockentity.TurbineControllerBlockEntity;

/**
 * Renders spinning turbine rods and blades from baked geometry (1.21.1 classic render pipeline).
 * Render path does not walk the world for blade collection.
 */
public class TurbineControllerBlockEntityRenderer implements BlockEntityRenderer<TurbineControllerBlockEntity> {

    public TurbineControllerBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            TurbineControllerBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay) {
        if (!ClientConfig.TURBINE_ROTOR_ROTATION_ENABLED.get()) {
            return;
        }
        Level level = be.getLevel();
        if (level == null) {
            return;
        }

        TurbineRotorClientRegistry.ensureAssemblyState(be);
        TurbineRotorClientRegistry.ensureGloballyRenderedOnce(be);

        if (!TurbineRotorClientRegistry.shouldRunBer(be)) {
            return;
        }

        TurbineRotorAnimationManager.pollController(be, partialTick);

        TurbineRotorClientRegistry.ClientEntry entry = TurbineRotorClientRegistry.getEntry(be.getBlockPos());
        if (entry == null || entry.geometry == null || entry.geometry.isEmpty()) {
            return;
        }

        TurbineRotorGeometry geometry = entry.geometry;
        float angleDegrees = entry.getAngleDegrees(partialTick, be.getBlockPos());
        float angleRad = (float) Math.toRadians(angleDegrees);
        BlockPos controllerPos = be.getBlockPos();

        // LOD: full blades nearby, rods-only farther.
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        TurbineRotorRenderHelper.LodLevel lod = TurbineRotorClientRegistry.resolveLod(geometry.bounds(), camera);

        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        TurbineRotorGeometry.BakedRod[] rods = geometry.bakedRods();

        for (TurbineRotorGeometry.BakedRod rod : rods) {
            TurbineRotorRenderHelper.renderBakedRodAssembly(
                    controllerPos,
                    rod,
                    angleRad,
                    lod,
                    poseStack,
                    (blockState, stack, lightAt) -> {
                        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(level, lightAt);
                        dispatcher.renderSingleBlock(blockState, stack, bufferSource, light, packedOverlay);
                    });
        }
    }

    @Override
    public AABB getRenderBoundingBox(TurbineControllerBlockEntity be) {
        AABB bounds = TurbineRotorClientRegistry.getRenderBounds(be);
        return bounds != null ? bounds : new AABB(be.getBlockPos());
    }

    @Override
    public int getViewDistance() {
        return ClientConfig.getTurbineRotorRenderDistanceBlocks();
    }

    @Override
    public boolean shouldRenderOffScreen(TurbineControllerBlockEntity be) {
        if (!ClientConfig.TURBINE_ROTOR_ROTATION_ENABLED.get()) {
            return false;
        }
        return ClientConfig.TURBINE_ROTOR_RENDER_OFFSCREEN.get();
    }
}
