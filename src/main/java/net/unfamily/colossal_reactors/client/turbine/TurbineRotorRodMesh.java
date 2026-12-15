package net.unfamily.colossal_reactors.client.turbine;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.unfamily.colossal_reactors.block.ModBlocks;
import net.unfamily.colossal_reactors.block.TurbineRodBlock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Baked rod+blade quads in rod-local space (origin at rod block center) for 1.21.1.
 */
public final class TurbineRotorRodMesh {

    private static final int VERTEX_STRIDE = DefaultVertexFormat.BLOCK.getVertexSize() / 4;

    private final Map<RenderType, BakedQuad[]> quadsByType;
    private final AABB localBounds;

    private TurbineRotorRodMesh(Map<RenderType, BakedQuad[]> quadsByType, AABB localBounds) {
        this.quadsByType = quadsByType;
        this.localBounds = localBounds;
    }

    public AABB localBounds() {
        return localBounds;
    }

    public boolean isEmpty() {
        return quadsByType.isEmpty();
    }

    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay) {
        PoseStack.Pose pose = poseStack.last();
        for (Map.Entry<RenderType, BakedQuad[]> entry : quadsByType.entrySet()) {
            VertexConsumer consumer = bufferSource.getBuffer(entry.getKey());
            for (BakedQuad quad : entry.getValue()) {
                consumer.putBulkData(pose, quad, 1f, 1f, 1f, 1f, packedLight, packedOverlay);
            }
        }
    }

    public static TurbineRotorRodMesh bake(TurbineRotorGeometry.BakedRod rod) {
        if (!rod.rodState().is(ModBlocks.TURBINE_ROD.get())) {
            return new TurbineRotorRodMesh(Map.of(), new AABB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5));
        }

        Map<RenderType, List<BakedQuad>> buckets = new Object2ObjectOpenHashMap<>();
        double minX = -0.5;
        double minY = -0.5;
        double minZ = -0.5;
        double maxX = 0.5;
        double maxY = 0.5;
        double maxZ = 0.5;

        BlockPos rodPos = rod.rodPos();
        BlockPos[] blades = rod.bladePositions();
        BlockState[] bladeStates = rod.bladeStates();
        for (int i = 0; i < blades.length; i++) {
            BlockState bladeState = bladeStates[i];
            if (!bladeState.is(ModBlocks.TURBINE_BLADE.get())) {
                continue;
            }
            BlockPos bladePos = blades[i];
            float ox = bladePos.getX() - rodPos.getX() - 0.5f;
            float oy = bladePos.getY() - rodPos.getY() - 0.5f;
            float oz = bladePos.getZ() - rodPos.getZ() - 0.5f;
            collectTranslated(bladeState, bladePos, ox, oy, oz, ModelData.EMPTY, buckets);
            minX = Math.min(minX, ox);
            minY = Math.min(minY, oy);
            minZ = Math.min(minZ, oz);
            maxX = Math.max(maxX, ox + 1.0);
            maxY = Math.max(maxY, oy + 1.0);
            maxZ = Math.max(maxZ, oz + 1.0);
        }

        ModelData rodData = ModelData.builder()
                .with(TurbineRotorModelData.RENDER_POS, rodPos)
                .with(TurbineRotorModelData.CONNECTOR_MASK, rod.connectorMask())
                .build();
        collectTranslated(rod.rodState(), rodPos, -0.5f, -0.5f, -0.5f, rodData, buckets);

        Map<RenderType, BakedQuad[]> baked = new Object2ObjectOpenHashMap<>(buckets.size());
        for (Map.Entry<RenderType, List<BakedQuad>> e : buckets.entrySet()) {
            List<BakedQuad> list = e.getValue();
            baked.put(e.getKey(), list.toArray(new BakedQuad[0]));
        }
        return new TurbineRotorRodMesh(baked, new AABB(minX, minY, minZ, maxX, maxY, maxZ));
    }

    private static void collectTranslated(
            BlockState state,
            BlockPos worldPos,
            float tx,
            float ty,
            float tz,
            ModelData modelData,
            Map<RenderType, List<BakedQuad>> buckets) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        RandomSource random = RandomSource.create();
        random.setSeed(state.getSeed(worldPos));

        Runnable collect = () -> {
            for (RenderType type : model.getRenderTypes(state, random, modelData)) {
                List<BakedQuad> bucket = buckets.computeIfAbsent(type, ignored -> new ArrayList<>());
                for (Direction face : Direction.values()) {
                    appendTranslated(model.getQuads(state, face, random, modelData, type), tx, ty, tz, bucket);
                }
                appendTranslated(model.getQuads(state, null, random, modelData, type), tx, ty, tz, bucket);
            }
        };

        if (state.is(ModBlocks.TURBINE_ROD.get()) && state.hasProperty(TurbineRodBlock.FACING)) {
            Integer mask = modelData.get(TurbineRotorModelData.CONNECTOR_MASK);
            TurbineRodRenderScope.runWithMask(
                    mc.level, worldPos, state, mask != null ? mask : 0, collect);
        } else {
            collect.run();
        }
    }

    private static void appendTranslated(
            List<BakedQuad> quads,
            float tx,
            float ty,
            float tz,
            List<BakedQuad> out) {
        if (quads == null || quads.isEmpty()) {
            return;
        }
        for (BakedQuad quad : quads) {
            out.add(translate(quad, tx, ty, tz));
        }
    }

    private static BakedQuad translate(BakedQuad quad, float tx, float ty, float tz) {
        int[] src = quad.getVertices();
        int[] dst = Arrays.copyOf(src, src.length);
        for (int v = 0; v < 4; v++) {
            int i = v * VERTEX_STRIDE;
            dst[i] = Float.floatToRawIntBits(Float.intBitsToFloat(dst[i]) + tx);
            dst[i + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(dst[i + 1]) + ty);
            dst[i + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(dst[i + 2]) + tz);
        }
        return new BakedQuad(dst, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
    }
}
