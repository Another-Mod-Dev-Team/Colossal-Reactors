package net.unfamily.colossal_reactors.client.turbine;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.unfamily.colossal_reactors.ClientConfig;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Client LOD for large multi-rod turbines.
 * Counts unique rod <em>columns</em> (cross-section cells), not individual rod blocks along the shaft.
 */
public final class TurbineRotorLod {

    private TurbineRotorLod() {}

    public enum Mode {
        FULL,
        PERIMETER,
        DISABLED
    }

    public static Mode resolveMode(int columnCount) {
        if (columnCount <= 0) {
            return Mode.DISABLED;
        }
        // Full disable-by-column-count is off for now: large turbines always keep perimeter BER.
        int fullMax = ClientConfig.TURBINE_ROTOR_LOD_FULL_MAX_RODS.get();
        if (columnCount <= fullMax) {
            return Mode.FULL;
        }
        return Mode.PERIMETER;
    }

    public static Mode resolveMode(@Nullable TurbineRotorGeometry geometry) {
        if (geometry == null || geometry.isEmpty()) {
            return Mode.DISABLED;
        }
        return resolveMode(countColumns(geometry.bakedRods()));
    }

    /**
     * Rod block indices to draw with BER. Empty when LOD disables animation.
     * Perimeter mode includes every shaft segment of selected outer columns.
     */
    public static int[] resolveBerRodIndices(@Nullable TurbineRotorGeometry geometry) {
        if (geometry == null || geometry.isEmpty()) {
            return new int[0];
        }
        TurbineRotorGeometry.BakedRod[] rods = geometry.bakedRods();
        ColumnLayout layout = buildColumnLayout(rods);
        Mode mode = resolveMode(layout.columnKeys.size());
        if (mode == Mode.DISABLED) {
            return new int[0];
        }
        if (mode == Mode.FULL) {
            int[] all = new int[rods.length];
            for (int i = 0; i < rods.length; i++) {
                all[i] = i;
            }
            return all;
        }
        return selectPerimeterColumnRodIndices(
                layout, ClientConfig.TURBINE_ROTOR_LOD_PERIMETER_MAX_RODS.get());
    }

    /** Hide positions (rod + blades) only for rods that BER will draw. */
    public static LongOpenHashSet hidePositionsForBer(
            @Nullable TurbineRotorGeometry geometry,
            int[] berRodIndices) {
        LongOpenHashSet hide = new LongOpenHashSet();
        if (geometry == null || berRodIndices == null || berRodIndices.length == 0) {
            return hide;
        }
        TurbineRotorGeometry.BakedRod[] rods = geometry.bakedRods();
        for (int idx : berRodIndices) {
            if (idx < 0 || idx >= rods.length) {
                continue;
            }
            TurbineRotorGeometry.BakedRod rod = rods[idx];
            hide.add(rod.rodPos().asLong());
            for (BlockPos bladePos : rod.bladePositions()) {
                hide.add(bladePos.asLong());
            }
        }
        return hide;
    }

    private static int countColumns(TurbineRotorGeometry.BakedRod[] rods) {
        return buildColumnLayout(rods).columnKeys.size();
    }

    private static long packColumn(int u, int v) {
        return (((long) u) << 32) ^ (v & 0xffffffffL);
    }

    private static int columnU(long key) {
        return (int) (key >> 32);
    }

    private static int columnV(long key) {
        return (int) key;
    }

    private static void crossCoords(Direction.Axis axis, BlockPos pos, int[] outUv) {
        switch (axis) {
            case X -> {
                outUv[0] = pos.getY();
                outUv[1] = pos.getZ();
            }
            case Y -> {
                outUv[0] = pos.getX();
                outUv[1] = pos.getZ();
            }
            default -> {
                outUv[0] = pos.getX();
                outUv[1] = pos.getY();
            }
        }
    }

    private record ColumnLayout(
            Direction.Axis axis,
            LongArrayList columnKeys,
            Long2ObjectOpenHashMap<IntArrayList> rodsByColumn,
            int uMin,
            int uMax,
            int vMin,
            int vMax) {}

    private static ColumnLayout buildColumnLayout(TurbineRotorGeometry.BakedRod[] rods) {
        Direction.Axis axis = rods[0].axis().getAxis();
        Long2ObjectOpenHashMap<IntArrayList> rodsByColumn = new Long2ObjectOpenHashMap<>();
        LongOpenHashSet keySet = new LongOpenHashSet();
        int[] uv = new int[2];
        int uMin = Integer.MAX_VALUE;
        int uMax = Integer.MIN_VALUE;
        int vMin = Integer.MAX_VALUE;
        int vMax = Integer.MIN_VALUE;
        for (int i = 0; i < rods.length; i++) {
            crossCoords(axis, rods[i].rodPos(), uv);
            long key = packColumn(uv[0], uv[1]);
            keySet.add(key);
            rodsByColumn.computeIfAbsent(key, k -> new IntArrayList()).add(i);
            uMin = Math.min(uMin, uv[0]);
            uMax = Math.max(uMax, uv[0]);
            vMin = Math.min(vMin, uv[1]);
            vMax = Math.max(vMax, uv[1]);
        }
        LongArrayList columnKeys = new LongArrayList(keySet);
        return new ColumnLayout(axis, columnKeys, rodsByColumn, uMin, uMax, vMin, vMax);
    }

    private static int[] selectPerimeterColumnRodIndices(ColumnLayout layout, int maxColumns) {
        LongArrayList perimeterKeys = new LongArrayList();
        for (long key : layout.columnKeys) {
            int u = columnU(key);
            int v = columnV(key);
            if (u == layout.uMin || u == layout.uMax || v == layout.vMin || v == layout.vMax) {
                perimeterKeys.add(key);
            }
        }
        if (perimeterKeys.isEmpty()) {
            perimeterKeys.addAll(layout.columnKeys);
        }

        double cu = (layout.uMin + layout.uMax) * 0.5;
        double cv = (layout.vMin + layout.vMax) * 0.5;
        long[] peri = perimeterKeys.toLongArray();
        Long[] boxed = Arrays.stream(peri).boxed().toArray(Long[]::new);
        Arrays.sort(boxed, (a, b) -> {
            double aa = Math.atan2(columnV(a) - cv, columnU(a) - cu);
            double bb = Math.atan2(columnV(b) - cv, columnU(b) - cu);
            return Double.compare(aa, bb);
        });
        for (int i = 0; i < boxed.length; i++) {
            peri[i] = boxed[i];
        }
        long[] selectedColumns = subsampleColumns(peri, maxColumns);

        IntOpenHashSet rodIndexSet = new IntOpenHashSet();
        for (long key : selectedColumns) {
            IntArrayList segs = layout.rodsByColumn.get(key);
            if (segs != null) {
                rodIndexSet.addAll(segs);
            }
        }
        int[] out = rodIndexSet.toIntArray();
        Arrays.sort(out);
        return out;
    }

    private static long[] subsampleColumns(long[] columns, int maxColumns) {
        if (columns.length <= maxColumns || maxColumns <= 0) {
            return columns;
        }
        long[] out = new long[maxColumns];
        for (int i = 0; i < maxColumns; i++) {
            out[i] = columns[(i * columns.length) / maxColumns];
        }
        return out;
    }
}
