package net.unfamily.colossal_reactors.client.turbine;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.unfamily.colossal_reactors.block.ModBlocks;
import net.unfamily.colossal_reactors.turbine.TurbineBladePlacement;
import org.joml.Quaternionf;

import java.util.List;

/**
 * Shared rotor assembly transforms. BER pose stack starts at the controller block origin (min corner).
 *
 * <p>Production BER uses {@link TurbineRotorRodMesh}; these helpers remain for debug / fallback.
 */
public final class TurbineRotorRenderHelper {

    @FunctionalInterface
    public interface BlockRenderCallback {
        void render(BlockState state, PoseStack poseStack, BlockPos lightAt);
    }

    private TurbineRotorRenderHelper() {}

    /**
     * Zero world-walk submit path: all blades on the rod (no thinning).
     */
    public static void renderBakedRodAssembly(
            BlockPos controllerPos,
            TurbineRotorGeometry.BakedRod rod,
            float angleRad,
            PoseStack poseStack,
            BlockRenderCallback blockRenderer) {
        BlockState rodState = rod.rodState();
        if (!rodState.is(ModBlocks.TURBINE_ROD.get())) {
            return;
        }
        BlockPos rodPos = rod.rodPos();
        Direction rodAxis = rod.axis();

        poseStack.pushPose();
        poseStack.translate(
                rodPos.getX() - controllerPos.getX() + 0.5,
                rodPos.getY() - controllerPos.getY() + 0.5,
                rodPos.getZ() - controllerPos.getZ() + 0.5);
        poseStack.mulPose(new Quaternionf().rotateAxis(
                angleRad, rodAxis.getStepX(), rodAxis.getStepY(), rodAxis.getStepZ()));

        BlockPos[] blades = rod.bladePositions();
        BlockState[] states = rod.bladeStates();
        for (int i = 0; i < blades.length; i++) {
            BlockState bladeState = states[i];
            if (!bladeState.is(ModBlocks.TURBINE_BLADE.get())) {
                continue;
            }
            BlockPos bladePos = blades[i];
            poseStack.pushPose();
            poseStack.translate(
                    bladePos.getX() - rodPos.getX(),
                    bladePos.getY() - rodPos.getY(),
                    bladePos.getZ() - rodPos.getZ());
            poseStack.translate(-0.5, -0.5, -0.5);
            blockRenderer.render(bladeState, poseStack, bladePos);
            poseStack.popPose();
        }

        poseStack.translate(-0.5, -0.5, -0.5);
        TurbineRodRenderScope.runWithMask(null, rodPos, rodState, rod.connectorMask(),
                () -> blockRenderer.render(rodState, poseStack, rodPos));
        poseStack.popPose();
    }

    /** Live world walk — prefer baked mesh / {@link #renderBakedRodAssembly} in BER. */
    public static void renderRodAssembly(
            Level level,
            BlockPos controllerPos,
            BlockPos rodPos,
            Direction rodAxis,
            float angleRad,
            PoseStack poseStack,
            BlockRenderCallback blockRenderer) {
        BlockState rodState = level.getBlockState(rodPos);
        if (!rodState.is(ModBlocks.TURBINE_ROD.get())) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(
                rodPos.getX() - controllerPos.getX() + 0.5,
                rodPos.getY() - controllerPos.getY() + 0.5,
                rodPos.getZ() - controllerPos.getZ() + 0.5);
        poseStack.mulPose(new Quaternionf().rotateAxis(
                angleRad, rodAxis.getStepX(), rodAxis.getStepY(), rodAxis.getStepZ()));

        List<BlockPos> blades = TurbineBladePlacement.collectBladePositions(level, rodPos, rodAxis);
        for (BlockPos bladePos : blades) {
            BlockState bladeState = level.getBlockState(bladePos);
            if (!bladeState.is(ModBlocks.TURBINE_BLADE.get())) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(
                    bladePos.getX() - rodPos.getX(),
                    bladePos.getY() - rodPos.getY(),
                    bladePos.getZ() - rodPos.getZ());
            poseStack.translate(-0.5, -0.5, -0.5);
            blockRenderer.render(bladeState, poseStack, bladePos);
            poseStack.popPose();
        }

        poseStack.translate(-0.5, -0.5, -0.5);
        TurbineRodRenderScope.run(level, rodPos, rodState, () -> blockRenderer.render(rodState, poseStack, rodPos));
        poseStack.popPose();
    }
}
