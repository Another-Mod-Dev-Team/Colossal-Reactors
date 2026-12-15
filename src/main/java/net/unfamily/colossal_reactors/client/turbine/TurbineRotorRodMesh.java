package net.unfamily.colossal_reactors.client.turbine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.unfamily.colossal_reactors.block.ModBlocks;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Baked rod+blade quads in rod-local space (origin at rod block center).
 * One submit per RenderType; geometry is rebuilt only when layout changes.
 */
public final class TurbineRotorRodMesh {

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

    public void submit(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int lightCoords) {
        if (quadsByType.isEmpty()) {
            return;
        }
        QuadInstance instance = new QuadInstance();
        instance.setColor(0xFFFFFFFF);
        instance.setLightCoords(lightCoords);
        instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);

        for (Map.Entry<RenderType, BakedQuad[]> entry : quadsByType.entrySet()) {
            BakedQuad[] quads = entry.getValue();
            collector.submitCustomGeometry(poseStack, entry.getKey(), (pose, consumer) -> {
                for (BakedQuad quad : quads) {
                    consumer.putBakedQuad(pose, quad, instance);
                }
            });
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
            collectTranslated(bladeState, bladePos, ox, oy, oz, null, 0, buckets);
            minX = Math.min(minX, ox);
            minY = Math.min(minY, oy);
            minZ = Math.min(minZ, oz);
            maxX = Math.max(maxX, ox + 1.0);
            maxY = Math.max(maxY, oy + 1.0);
            maxZ = Math.max(maxZ, oz + 1.0);
        }

        collectTranslated(rod.rodState(), rodPos, -0.5f, -0.5f, -0.5f, rod.axis(), rod.connectorMask(), buckets);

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
            Direction rodAxisOrNull,
            int connectorMask,
            Map<RenderType, List<BakedQuad>> buckets) {
        Minecraft mc = Minecraft.getInstance();
        BlockStateModel model = mc.getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> parts = new ArrayList<>();
        RandomSource random = RandomSource.create();
        random.setSeed(state.getSeed(worldPos));
        BlockAndTintGetter level = mc.level != null ? mc.level : BlockAndTintGetter.EMPTY;

        Runnable collect = () -> model.collectParts(level, worldPos, state, random, parts);
        if (rodAxisOrNull != null) {
            TurbineRodRenderScope.runWithMask(mc.level, worldPos, state, connectorMask, collect);
        } else {
            collect.run();
        }

        for (BlockStateModelPart part : parts) {
            appendPartQuads(part, tx, ty, tz, buckets);
        }
    }

    private static void appendPartQuads(
            BlockStateModelPart part,
            float tx,
            float ty,
            float tz,
            Map<RenderType, List<BakedQuad>> buckets) {
        for (Direction face : Direction.values()) {
            appendQuads(part.getQuads(face), tx, ty, tz, buckets);
        }
        appendQuads(part.getQuads(null), tx, ty, tz, buckets);
    }

    private static void appendQuads(
            List<BakedQuad> quads,
            float tx,
            float ty,
            float tz,
            Map<RenderType, List<BakedQuad>> buckets) {
        if (quads == null || quads.isEmpty()) {
            return;
        }
        for (BakedQuad quad : quads) {
            BakedQuad shifted = translate(quad, tx, ty, tz);
            RenderType type = renderTypeFor(shifted);
            buckets.computeIfAbsent(type, ignored -> new ArrayList<>()).add(shifted);
        }
    }

    private static RenderType renderTypeFor(BakedQuad quad) {
        return quad.materialInfo().layer().translucent()
                ? Sheets.translucentBlockSheet()
                : Sheets.cutoutBlockSheet();
    }

    private static BakedQuad translate(BakedQuad quad, float tx, float ty, float tz) {
        return new BakedQuad(
                offset(quad.position0(), tx, ty, tz),
                offset(quad.position1(), tx, ty, tz),
                offset(quad.position2(), tx, ty, tz),
                offset(quad.position3(), tx, ty, tz),
                quad.packedUV0(),
                quad.packedUV1(),
                quad.packedUV2(),
                quad.packedUV3(),
                quad.direction(),
                quad.materialInfo(),
                quad.bakedNormals(),
                quad.bakedColors());
    }

    private static Vector3fc offset(Vector3fc pos, float tx, float ty, float tz) {
        return new Vector3f(pos.x() + tx, pos.y() + ty, pos.z() + tz);
    }
}
