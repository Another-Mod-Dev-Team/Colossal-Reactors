package net.unfamily.colossal_reactors.client.turbine;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-controller cache of {@link TurbineRotorRodMesh} aligned with {@link TurbineRotorGeometry#bakedRods()}.
 */
public final class TurbineRotorMeshCache {

    private static final Map<BlockPos, Cached> CACHE = new ConcurrentHashMap<>();
    /** True while baking meshes so static-hide wrappers still yield quads. */
    private static final ThreadLocal<Boolean> BAKING = ThreadLocal.withInitial(() -> false);

    private TurbineRotorMeshCache() {}

    private record Cached(long fingerprint, int structureRevision, TurbineRotorRodMesh[] meshes) {}

    public static boolean isBaking() {
        return Boolean.TRUE.equals(BAKING.get());
    }

    public static TurbineRotorRodMesh[] getOrBuild(BlockPos controllerPos, TurbineRotorGeometry geometry) {
        Cached cached = CACHE.get(controllerPos);
        if (cached != null
                && cached.fingerprint == geometry.geometryFingerprint()
                && cached.structureRevision == geometry.structureRevision()
                && cached.meshes.length == geometry.bakedRods().length) {
            return cached.meshes;
        }
        TurbineRotorGeometry.BakedRod[] rods = geometry.bakedRods();
        TurbineRotorRodMesh[] meshes = new TurbineRotorRodMesh[rods.length];
        BAKING.set(true);
        try {
            for (int i = 0; i < rods.length; i++) {
                meshes[i] = TurbineRotorRodMesh.bake(rods[i]);
            }
        } finally {
            BAKING.remove();
        }
        CACHE.put(controllerPos, new Cached(geometry.geometryFingerprint(), geometry.structureRevision(), meshes));
        return meshes;
    }

    public static void invalidate(BlockPos controllerPos) {
        CACHE.remove(controllerPos);
    }

    public static void clearAll() {
        CACHE.clear();
    }

    @Nullable
    public static TurbineRotorRodMesh[] peek(BlockPos controllerPos) {
        Cached cached = CACHE.get(controllerPos);
        return cached != null ? cached.meshes : null;
    }
}
