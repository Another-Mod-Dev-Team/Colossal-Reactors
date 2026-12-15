package net.unfamily.colossal_reactors.client.turbine;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.AABB;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.unfamily.colossal_reactors.ClientConfig;
import net.unfamily.colossal_reactors.blockentity.TurbineControllerBlockEntity;
import org.joml.Quaternionf;

/**
 * Renders spinning turbine rods from baked per-rod meshes (MC 26 render pipeline).
 * One {@code submitCustomGeometry} per rod RenderType — not O(blades) BlockModel submits.
 */
public class TurbineControllerBlockEntityRenderer
        implements BlockEntityRenderer<TurbineControllerBlockEntity, TurbineControllerBlockEntityRenderer.RotorRenderState> {

    public TurbineControllerBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    public static final class RotorRenderState extends BlockEntityRenderState {
        boolean renderAssembly;
        float angleDegrees;
        BlockPos controllerPos = BlockPos.ZERO;
        @org.jetbrains.annotations.Nullable
        TurbineRotorGeometry geometry;
        @org.jetbrains.annotations.Nullable
        TurbineRotorRodMesh[] rodMeshes;
        int[] berRodIndices = new int[0];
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
        state.rodMeshes = null;
        state.berRodIndices = new int[0];
        state.renderAssembly = false;

        TurbineRotorClientRegistry.ClientEntry entry = TurbineRotorClientRegistry.getEntry(be.getBlockPos());
        if (entry == null || entry.geometry == null) {
            TurbineRotorClientRegistry.ensureAssemblyState(be);
            entry = TurbineRotorClientRegistry.getEntry(be.getBlockPos());
        }
        TurbineRotorClientRegistry.ensureGloballyRenderedOnce(be);
        // Sync RF/steam/gate before shouldRunBer — otherwise cold start stays on static blocks.
        TurbineRotorAnimationManager.pollController(be, partialTicks);
        if (!TurbineRotorClientRegistry.shouldRunBer(be)) {
            return;
        }
        entry = TurbineRotorClientRegistry.getEntry(be.getBlockPos());
        if (entry == null || entry.geometry == null || entry.geometry.isEmpty()) {
            return;
        }
        state.renderAssembly = true;
        state.geometry = entry.geometry;
        state.angleDegrees = entry.getAngleDegrees(partialTicks, be.getBlockPos());
        state.rodMeshes = TurbineRotorMeshCache.getOrBuild(be.getBlockPos(), entry.geometry);
        state.berRodIndices = TurbineRotorLod.resolveBerRodIndices(entry.geometry);
        // Hide must be on whenever BER draws; walk-into-range can miss wasSpinning transitions.
        TurbineRotorClientRegistry.ensureHiddenWhileAnimating(be);
    }

    @Override
    public void submit(
            RotorRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera) {
        if (!ClientConfig.TURBINE_ROTOR_ROTATION_ENABLED.get()
                || !state.renderAssembly
                || state.geometry == null
                || state.rodMeshes == null
                || state.berRodIndices == null
                || state.berRodIndices.length == 0) {
            return;
        }

        float angleRad = (float) Math.toRadians(state.angleDegrees);
        BlockPos ctrl = state.controllerPos;
        TurbineRotorGeometry.BakedRod[] rods = state.geometry.bakedRods();
        TurbineRotorRodMesh[] meshes = state.rodMeshes;
        int light = state.lightCoords;

        for (int idx : state.berRodIndices) {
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
            if (!camera.cullFrustum.isVisible(worldBounds)) {
                continue;
            }

            Direction axis = rod.axis();
            poseStack.pushPose();
            poseStack.translate(
                    rodPos.getX() - ctrl.getX() + 0.5,
                    rodPos.getY() - ctrl.getY() + 0.5,
                    rodPos.getZ() - ctrl.getZ() + 0.5);
            poseStack.mulPose(new Quaternionf().rotateAxis(
                    angleRad, axis.getStepX(), axis.getStepY(), axis.getStepZ()));
            mesh.submit(poseStack, submitNodeCollector, light);
            poseStack.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(TurbineControllerBlockEntity be) {
        AABB bounds = TurbineRotorClientRegistry.getRenderBounds(be);
        return bounds != null ? bounds : BlockEntityRenderer.super.getRenderBoundingBox(be);
    }

    /**
     * Distance gate against the assembly volume, not only the controller block center,
     * so looking at rods/blades still extracts the BER when the controller is offset.
     */
    @Override
    public boolean shouldRender(TurbineControllerBlockEntity be, Vec3 cameraPosition) {
        if (!ClientConfig.TURBINE_ROTOR_ROTATION_ENABLED.get()) {
            return false;
        }
        AABB bounds = TurbineRotorClientRegistry.getRenderBounds(be);
        if (bounds == null) {
            return BlockEntityRenderer.super.shouldRender(be, cameraPosition);
        }
        double dist = getViewDistance();
        double distSq = dist * dist;
        double cx = Math.max(bounds.minX, Math.min(cameraPosition.x, bounds.maxX));
        double cy = Math.max(bounds.minY, Math.min(cameraPosition.y, bounds.maxY));
        double cz = Math.max(bounds.minZ, Math.min(cameraPosition.z, bounds.maxZ));
        return cameraPosition.distanceToSqr(cx, cy, cz) <= distSq;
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
