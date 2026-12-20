package com.casinocraft.world;

import net.minecraft.core.QuartPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Decides whether a lot is flat and dry enough to build on, cheaply: the biome is checked
 * first, then the corners and center, and only then a finer grid, giving up as soon as the
 * ground is too uneven or too wet. Locating a structure tests thousands of candidate lots,
 * so every early exit matters.
 */
final class SiteCheck {
    private SiteCheck() {}

    /** Returns the build height, or Integer.MIN_VALUE when the lot is unsuitable. */
    static int floorY(Structure.GenerationContext ctx, int x0, int z0, int sx, int sz, int grid, int maxDiff, int maxWet) {
        int cx = x0 + sx / 2, cz = z0 + sz / 2;
        int sea = ctx.chunkGenerator().getSeaLevel();
        var biome = ctx.chunkGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(cx), QuartPos.fromBlock(sea + 4),
                QuartPos.fromBlock(cz), ctx.randomState().sampler());
        if (!ctx.validBiome().test(biome)) return Integer.MIN_VALUE;
        int[] min = {Integer.MAX_VALUE}, max = {Integer.MIN_VALUE};
        long[] sum = {0};
        int[] n = {0}, wet = {0};
        // Corners and center first: most bad lots fail here.
        int[][] coarse = {{0, 0}, {grid, 0}, {0, grid}, {grid, grid}, {grid / 2, grid / 2}};
        boolean[][] done = new boolean[grid + 1][grid + 1];
        for (int[] c : coarse) {
            if (!sample(ctx, x0, z0, sx, sz, grid, c[0], c[1], sea, min, max, sum, n, wet, maxDiff, maxWet)) return Integer.MIN_VALUE;
            done[c[0]][c[1]] = true;
        }
        for (int i = 0; i <= grid; i++)
            for (int j = 0; j <= grid; j++) {
                if (done[i][j]) continue;
                if (!sample(ctx, x0, z0, sx, sz, grid, i, j, sea, min, max, sum, n, wet, maxDiff, maxWet)) return Integer.MIN_VALUE;
            }
        return Math.round((float) sum[0] / n[0]);
    }

    /**
     * For a lot that has to be built on anyway (the spawn strip): a relaxed check that ignores the
     * biome, and failing that the average ground height, kept above sea level.
     */
    static int anyFloorY(Structure.GenerationContext ctx, int x0, int z0, int sx, int sz) {
        int sea = ctx.chunkGenerator().getSeaLevel();
        long sum = 0;
        int n = 0;
        for (int i = 0; i <= 4; i++)
            for (int j = 0; j <= 4; j++) {
                sum += Math.max(sea + 1, height(ctx, x0 + (sx - 1) * i / 4, z0 + (sz - 1) * j / 4, Heightmap.Types.OCEAN_FLOOR_WG));
                n++;
            }
        return Math.round((float) sum / n);
    }

    private static boolean sample(Structure.GenerationContext ctx, int x0, int z0, int sx, int sz, int grid, int i, int j, int sea,
                                  int[] min, int[] max, long[] sum, int[] n, int[] wet, int maxDiff, int maxWet) {
        int px = x0 + (sx - 1) * i / grid, pz = z0 + (sz - 1) * j / grid;
        int floor = height(ctx, px, pz, Heightmap.Types.OCEAN_FLOOR_WG);
        int surface = height(ctx, px, pz, Heightmap.Types.WORLD_SURFACE_WG);
        boolean deep = floor <= sea - 2;
        if (deep && i == grid / 2 && j == grid / 2) return false; // the middle of a lake or the sea
        if (deep || surface != floor || floor <= sea) {
            if (++wet[0] > maxWet) return false;
            floor = Math.max(floor, sea + 1);
        }
        min[0] = Math.min(min[0], floor);
        max[0] = Math.max(max[0], floor);
        if (max[0] - min[0] > maxDiff) return false;
        sum[0] += floor;
        n[0]++;
        return true;
    }

    private static int height(Structure.GenerationContext ctx, int x, int z, Heightmap.Types type) {
        return ctx.chunkGenerator().getFirstOccupiedHeight(x, z, type, ctx.heightAccessor(), ctx.randomState());
    }
}
