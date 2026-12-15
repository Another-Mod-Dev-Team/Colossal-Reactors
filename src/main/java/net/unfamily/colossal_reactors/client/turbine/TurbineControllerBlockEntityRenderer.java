package net.unfamily.colossal_reactors.client.turbine;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.unfamily.colossal_reactors.ClientConfig;
import net.unfamily.colossal_reactors.blockentity.TurbineControllerBlockEntity;
import org.joml.Quaternionf;

/**
 * Renders spinning turbine rods from baked per-rod meshes (1.21.1 classic render pipeline).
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
        // Sync RF/steam/gate before shouldRunBer — otherwise cold start stays on static blocks.
        TurbineRotorAnimationManager.pollController(be, partialTick);

        if (!TurbineRotorClientRegistry.shouldRunBer(be)) {
            return;
        }

        TurbineRotorClientRegistry.ClientEntry entry = TurbineRotorClientRegistry.getEntry(be.getBlockPos());
        if (entry == null || entry.geometry == null || entry.geometry.isEmpty()) {
            return;
        }

        TurbineRotorGeometry geometry = entry.geometry;
        float angleDegrees = entry.getAngleDegrees(partialTick, be.getBlockPos());
        float angleRad = (float) Math.toRadians(angleDegrees);
        BlockPos controllerPos = be.getBlockPos();
        TurbineRotorRodMesh[] meshes = TurbineRotorMeshCache.getOrBuild(controllerPos, geometry);
        int[] berRodIndices = TurbineRotorLod.resolveBerRodIndices(geometry);
        // Hide must be on whenever BER draws; walk-into-range can miss wasSpinning transitions.
        TurbineRotorClientRegistry.ensureHiddenWhileAnimating(be);
        if (berRodIndices.length == 0) {
            return;
        }
        TurbineRotorGeometry.BakedRod[] rods = geometry.bakedRods();

        Frustum frustum = Minecraft.getInstance().levelRenderer.getFrustum();
        int light = packedLight;

        for (int idx : berRodIndices) {
            if (idx < 0 || idx >= rods.length || idx >= meshes.length) {
                continue;
            }
            TurbineRotorGeometry.BakedRod rod = rods[idx];
            TurbineRotorRodMesh mesh = meshes[idx];
            if (mesh == null || mesh.isEmpty()) {
                continue;
            }
            BlockPos rodPos = rod.rodPos();
            double wx = rodPos.getX() + 0.5;
            double wy = rodPos.getY() + 0.5;
            double wz = rodPos.getZ() + 0.5;
            AABB worldBounds = mesh.localBounds().move(wx, wy, wz);
            if (frustum != null && !frustum.isVisible(worldBounds)) {
                continue;
            }

            // Sample light at the rod (fixed per frame, not per blade).
            light = net.minecraft.client.renderer.LevelRenderer.getLightColor(level, rodPos);

            Direction axis = rod.axis();
            poseStack.pushPose();
            poseStack.translate(
                    rodPos.getX() - controllerPos.getX() + 0.5,
                    rodPos.getY() - controllerPos.getY() + 0.5,
                    rodPos.getZ() - controllerPos.getZ() + 0.5);
            poseStack.mulPose(new Quaternionf().rotateAxis(
                    angleRad, axis.getStepX(), axis.getStepY(), axis.getStepZ()));
            mesh.render(poseStack, bufferSource, light, packedOverlay);
            poseStack.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(TurbineControllerBlockEntity be) {
        AABB bounds = TurbineRotorClientRegistry.getRenderBounds(be);
        return bounds != null ? bounds : new AABB(be.getBlockPos());
    }

    /**
     * Distance gate against the assembly volume, not only the controller block center,
     * so looking at rods/blades still extracts the BER when the controller is offset.
     */
    @Override
    public boolean shouldRender(TurbineControllerBlockEntity be, Vec3 cameraPos) {
        if (!ClientConfig.TURBINE_ROTOR_ROTATION_ENABLED.get()) {
            return false;
        }
        AABB bounds = TurbineRotorClientRegistry.getRenderBounds(be);
        if (bounds == null) {
            return BlockEntityRenderer.super.shouldRender(be, cameraPos);
        }
        double dist = getViewDistance();
        double distSq = dist * dist;
        double cx = Math.max(bounds.minX, Math.min(cameraPos.x, bounds.maxX));
        double cy = Math.max(bounds.minY, Math.min(cameraPos.y, bounds.maxY));
        double cz = Math.max(bounds.minZ, Math.min(cameraPos.z, bounds.maxZ));
        return cameraPos.distanceToSqr(cx, cy, cz) <= distSq;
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
