package com.casinocraft.world;

import com.casinocraft.CasinoCraft;
import com.casinocraft.config.CasinoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Every new world gets a Vegas strip right by spawn. When a world is created, a start chunk is
 * picked about 200 blocks from where vanilla is going to put spawn, on land; the strip placement
 * forces a strip there (and keeps others away from it), and once the world is up the world spawn
 * is moved so it sits 50-100 blocks from the strip's edge, facing it. Worlds made before this
 * version are left alone: a marker file in the world folder says the world has a spawn strip.
 */
public final class SpawnStrip {
    private SpawnStrip() {}

    private static final String MARKER = "casinocraft_spawn_strip.txt";
    /** No other strip starts within this many chunks of the spawn strip. */
    static final int KEEP_CLEAR = 32;
    /** How far the spawn ends up from the strip's edge. */
    private static final int SPAWN_GAP = 72;

    private static volatile boolean active;
    private static volatile boolean freshWorld;
    private static volatile long seed;
    private static volatile ChunkPos forced;
    /** The overworld's generator, to judge candidate sites by their real ground height. */
    private static volatile ChunkGenerator generator;
    private static volatile LevelHeightAccessor heights;

    /** Called as the server starts, before any world is loaded or generated. */
    public static void serverStarting(MinecraftServer server) {
        active = false;
        freshWorld = false;
        forced = null;
        Path marker = server.getWorldPath(LevelResource.ROOT).resolve(MARKER);
        if (Files.exists(marker)) {
            active = true;
            try {
                String[] p = Files.readString(marker).trim().split("\\s+");
                seed = Long.parseLong(p[0]);
                forced = new ChunkPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
            } catch (IOException | RuntimeException e) {
                CasinoCraft.LOGGER.warn("Could not read {}; the spawn strip will be worked out again", MARKER);
            }
        } else if (!server.getWorldData().overworldData().isInitialized()
                && CasinoConfig.get().general.generateStrips && CasinoConfig.get().general.stripAtSpawn) {
            active = true;
            freshWorld = true;
            try {
                LevelStem stem = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM).getValue(LevelStem.OVERWORLD);
                if (stem != null) {
                    generator = stem.generator();
                    heights = LevelHeightAccessor.create(stem.type().value().minY(), stem.type().value().height());
                }
            } catch (RuntimeException e) {
                CasinoCraft.LOGGER.warn("Could not read the overworld generator; the spawn strip site is judged by climate only", e);
            }
        }
    }

    public static void serverStopped() {
        generator = null;
        heights = null;
        active = false;
        freshWorld = false;
        forced = null;
    }

    /** The spawn strip's start chunk for this world, or null if it has none. */
    public static ChunkPos forced(RandomState randomState, long levelSeed) {
        if (!active) return null;
        ChunkPos f = forced;
        if (f != null && seed == levelSeed) return f;
        synchronized (SpawnStrip.class) {
            if (forced == null || seed != levelSeed) {
                forced = pick(randomState, levelSeed);
                seed = levelSeed;
            }
            return forced;
        }
    }

    /** The rotation the strip starting in `chunk` gets: the first thing StripStructure draws from the chunk's random. */
    static net.minecraft.world.level.block.Rotation stripRotation(long levelSeed, ChunkPos chunk) {
        net.minecraft.world.level.levelgen.WorldgenRandom r = new net.minecraft.world.level.levelgen.WorldgenRandom(
                new net.minecraft.world.level.levelgen.LegacyRandomSource(0L));
        r.setLargeFeatureSeed(levelSeed, chunk.x, chunk.z);
        return net.minecraft.world.level.block.Rotation.getRandom(r);
    }

    /** The start chunk of the spawn strip's west extension, or null if this world has no spawn strip. */
    static ChunkPos annexChunk(RandomState randomState, long levelSeed) {
        ChunkPos f = forced(randomState, levelSeed);
        return f == null ? null : StripLayout.annexChunk(stripRotation(levelSeed, f), f);
    }

    /** Whether a standalone casino starting in chunk (x, z) would land on the spawn strip or its extension. */
    static boolean onSpawnStrip(RandomState randomState, long levelSeed, int x, int z) {
        ChunkPos f = forced(randomState, levelSeed);
        if (f == null) return false;
        ChunkPos a = StripLayout.annexChunk(stripRotation(levelSeed, f), f);
        return (Math.abs(x - f.x) <= 13 && Math.abs(z - f.z) <= 13) || (Math.abs(x - a.x) <= 10 && Math.abs(z - a.z) <= 10);
    }

    /** Only what is already known, for callers that have the seed but not the noise. */
    static ChunkPos known(long levelSeed) {
        ChunkPos f = forced;
        return active && f != null && seed == levelSeed ? f : null;
    }

    /** Whether (x, z) is too close to the spawn strip for another strip to start there. */
    static boolean crowds(ChunkPos f, int x, int z) {
        return f != null && !(x == f.x && z == f.z) && Math.abs(x - f.x) < KEEP_CLEAR && Math.abs(z - f.z) < KEEP_CLEAR;
    }

    /**
     * A chunk 200-850 blocks (as close as a good site allows) from vanilla's spawn point. Candidates all round it are scored
     * by how flat and dry the strip's footprint is and by the biome in the middle (temperate land
     * beats snow, jungle and swamp), and the best one wins. Without the generator, only the climate
     * noise is used to find dry land.
     */
    private static ChunkPos pick(RandomState randomState, long levelSeed) {
        Climate.Sampler sampler = randomState.sampler();
        BlockPos spawn = sampler.findSpawnPosition();
        double start = (levelSeed & 0xFFFF) / 65536.0 * Math.PI * 2;
        ChunkGenerator gen = generator;
        LevelHeightAccessor h = heights;
        ChunkPos best = null;
        int bestScore = Integer.MAX_VALUE;
        // Rings further out only if nothing near is flat enough; the spawn moves with the strip anyway.
        for (int dist : new int[]{200, 260, 340, 440, 560, 700, 850}) {
            for (int i = 0; i < 24 && bestScore > 12; i++) {
                double a = start + i * Math.PI * 2 / 24;
                int cx = spawn.getX() + (int) Math.round(Math.cos(a) * dist), cz = spawn.getZ() + (int) Math.round(Math.sin(a) * dist);
                if (best == null) best = new ChunkPos(cx >> 4, cz >> 4);
                if (!dry(sampler, cx, cz)) continue;
                int score = (gen == null || h == null ? 50 : score(gen, h, randomState, cx, cz, levelSeed)) + dist / 50;
                if (score < bestScore) {
                    bestScore = score;
                    best = new ChunkPos(cx >> 4, cz >> 4);
                }
            }
            if (bestScore <= 12 + dist / 50) break;
        }
        CasinoCraft.LOGGER.info("This world's spawn strip starts at chunk {}, {} (site score {})", best.x, best.z, bestScore);
        return best;
    }

    /** Lower is better: the ground's rise and fall over the footprint, water, and the biome in the middle. */
    private static int score(ChunkGenerator gen, LevelHeightAccessor h, RandomState rs, int cx, int cz, long levelSeed) {
        int sea = gen.getSeaLevel();
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, wet = 0;
        // The strip's own lot (a 5 x 5 grid) and its west extension (a 3 x 3 grid), wherever its rotation puts it.
        ChunkPos chunk = new ChunkPos(cx >> 4, cz >> 4);
        ChunkPos annex = StripLayout.annexChunk(stripRotation(levelSeed, chunk), chunk);
        java.util.List<int[]> at = new java.util.ArrayList<>();
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) at.add(new int[]{chunk.getMiddleBlockX() + i * 60, chunk.getMiddleBlockZ() + j * 60});
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) at.add(new int[]{annex.getMiddleBlockX() + i * 60, annex.getMiddleBlockZ() + j * 60});
        for (int[] xz : at) {
            int x = xz[0], z = xz[1];
            int floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
            int surface = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, h, rs);
            if (surface != floor || floor <= sea) {
                wet++;
                floor = Math.max(floor, sea + 1);
            }
            min = Math.min(min, floor);
            max = Math.max(max, floor);
        }
        int score = (max - min) + wet * 6;
        score += biomePenalty(gen, rs, sea, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ());
        score += biomePenalty(gen, rs, sea, annex.getMiddleBlockX(), annex.getMiddleBlockZ()) / 2;
        return score;
    }

    /** Temperate land is best; snow, jungle, swamp and mountains are worst. */
    private static int biomePenalty(ChunkGenerator gen, RandomState rs, int sea, int x, int z) {
        Holder<Biome> biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(sea + 4),
                QuartPos.fromBlock(z), rs.sampler());
        String id = biome.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        if (id.contains("snowy") || id.contains("ice") || id.contains("frozen") || id.contains("jungle")
                || id.contains("swamp") || id.contains("peak") || id.contains("slopes") || id.contains("grove")) return 25;
        if (!(id.contains("plains") || id.contains("desert") || id.contains("savanna") || id.contains("badlands")
                || id.contains("meadow") || id.contains("forest") || id.contains("taiga"))) return 12;
        return 0;
    }

    /** Land at the center and around the edges of a strip-sized lot. */
    private static boolean dry(Climate.Sampler sampler, int cx, int cz) {
        int[][] at = {{0, 0}, {-100, -100}, {100, -100}, {-100, 100}, {100, 100}, {0, -110}, {0, 110}, {-110, 0}, {110, 0}};
        for (int[] o : at) {
            Climate.TargetPoint t = sampler.sample(QuartPos.fromBlock(cx + o[0]), QuartPos.fromBlock(64), QuartPos.fromBlock(cz + o[1]));
            // Below about -0.11 is coast and ocean.
            if (Climate.unquantizeCoord(t.continentalness()) < -0.05f) return false;
        }
        return true;
    }

    /**
     * Once a new world is up: find the strip, put the world spawn 50-100 blocks from its edge on
     * solid ground (on the side vanilla's spawn was on, if that works), facing it, and leave the
     * marker so later sessions keep the strip.
     */
    public static void serverStarted(MinecraftServer server) {
        if (!active) return;
        ServerLevel level = server.overworld();
        ChunkPos f = forced(level.getChunkSource().randomState(), level.getSeed());
        if (f == null) return;
        writeMarker(server, level.getSeed(), f);
        if (!freshWorld) return;
        freshWorld = false;
        Structure strip = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(CasinoCraft.id("vegas_strip"));
        if (strip == null) return;
        StructureStart start = level.getChunk(f.x, f.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(strip);
        if (start == null || !start.isValid()) {
            CasinoCraft.LOGGER.warn("The spawn strip did not generate; spawn stays where it is");
            return;
        }
        BoundingBox box = start.getBoundingBox();
        Structure annexType = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(CasinoCraft.id("strip_annex"));
        ChunkPos ac = StripLayout.annexChunk(stripRotation(level.getSeed(), f), f);
        StructureStart annex = annexType == null ? null : level.getChunk(ac.x, ac.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(annexType);
        if (annex != null && annex.isValid()) {
            BoundingBox a = annex.getBoundingBox();
            CasinoCraft.LOGGER.info("Spawn strip covers x {}..{}, z {}..{}; its west extension x {}..{}, z {}..{}",
                    box.minX(), box.maxX(), box.minZ(), box.maxZ(), a.minX(), a.maxX(), a.minZ(), a.maxZ());
            box = BoundingBox.encapsulatingBoxes(java.util.List.of(box, a)).orElse(box);
        }
        else CasinoCraft.LOGGER.warn("The spawn strip's west extension did not generate");
        BlockPos old = level.getRespawnData().pos();
        // Even when vanilla's spawn is already 50-100 blocks away it may be under trees or facing
        // away from the strip, so always pick a spot with a clear view and face the strip.
        double cx = (box.minX() + box.maxX()) / 2.0, cz = (box.minZ() + box.maxZ()) / 2.0;
        double toward = Math.atan2(old.getZ() - cz, old.getX() - cx);
        // Try 24 directions round the strip and keep the best spot: open sky (no tree canopy)
        // and close to the strip's own ground height, so it's in view and an easy walk.
        BlockPos best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int k = 0; k < 40 && bestScore > 2; k++) {
            // 20 directions, vanilla's side first, then alternating either way round the strip,
            // each at two distances from the strip's edge.
            int i = k / 2;
            double a = toward + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI * 2 / 20;
            BlockPos at = outFrom(box, cx, cz, a, k % 2 == 0 ? SPAWN_GAP : 88);
            BlockPos ground = ground(level, at.getX(), at.getZ());
            if (ground == null) continue;
            int ex = Math.clamp(ground.getX(), box.minX(), box.maxX()), ez = Math.clamp(ground.getZ(), box.minZ(), box.maxZ());
            level.getChunk(ex >> 4, ez >> 4);
            int edgeY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ex, ez);
            boolean canopy = level.getHeight(Heightmap.Types.MOTION_BLOCKING, ground.getX(), ground.getZ()) > ground.getY();
            int score = Math.abs(ground.getY() - edgeY) + (canopy ? 12 : 0) + 3 * blocked(level, ground, ex, edgeY + 8, ez);
            if (score < bestScore) {
                bestScore = score;
                best = ground;
            }
        }
        if (best != null) {
            float yaw = (float) (Math.toDegrees(Math.atan2(cz - best.getZ(), cx - best.getX())) - 90);
            level.setRespawnData(LevelData.RespawnData.of(level.dimension(), best, yaw, 0f));
            trail(level, best, box);
            // Land everyone at the head of the trail rather than scattered into the trees.
            level.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.RESPAWN_RADIUS, 0, server);
            CasinoCraft.LOGGER.info("Moved the world spawn to {}, {} blocks from the Vegas strip",
                    best.toShortString(), (int) gap(box, best.getX(), best.getZ()));
            return;
        }
        CasinoCraft.LOGGER.warn("Found no dry ground by the spawn strip; spawn stays where it is");
    }

    /**
     * How many points on the way from a player standing at `from` to (tx, ty, tz) are bad: the line
     * of sight passes through ground or trees, or there's water to swim across.
     */
    private static int blocked(ServerLevel level, BlockPos from, int tx, int ty, int tz) {
        double fx = from.getX() + 0.5, fy = from.getY() + 1.6, fz = from.getZ() + 0.5;
        double len = Math.sqrt((tx - fx) * (tx - fx) + (tz - fz) * (tz - fz));
        int n = 0;
        for (double d = 4; d < len; d += 4) {
            double t = d / len;
            int x = (int) Math.floor(fx + (tx - fx) * t), z = (int) Math.floor(fz + (tz - fz) * t);
            double y = fy + (ty - fy) * t;
            level.getChunk(x >> 4, z >> 4);
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) > y) n++;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (!level.getFluidState(new BlockPos(x, top, z)).isEmpty()) n++; // water to swim across
        }
        return n;
    }

    /** Walks out from the strip's middle in direction `a` until `gapWanted` blocks past its edge. */
    private static BlockPos outFrom(BoundingBox box, double cx, double cz, double a, int gapWanted) {
        double dx = Math.cos(a), dz = Math.sin(a);
        for (int d = 0; d < 600; d += 2) {
            int x = (int) Math.round(cx + dx * d), z = (int) Math.round(cz + dz * d);
            if (gap(box, x, z) >= gapWanted) return new BlockPos(x, 0, z);
        }
        return new BlockPos((int) cx, 0, (int) cz);
    }

    /** Horizontal distance from (x, z) to the nearest edge of the box (0 inside it). */
    private static double gap(BoundingBox b, int x, int z) {
        int dx = Math.max(0, Math.max(b.minX() - x, x - b.maxX()));
        int dz = Math.max(0, Math.max(b.minZ() - z, z - b.maxZ()));
        return Math.sqrt((double) dx * dx + (double) dz * dz);
    }

    /** Somewhere to stand near (x, z): dry and solid underfoot, open above. */
    /**
     * Lays a dirt trail from the spawn to the nearest edge of the strip and clears the trees on
     * either side of it, so a new player sees the strip and can walk straight there.
     */
    private static void trail(ServerLevel level, BlockPos from, BoundingBox box) {
        // Head the way the player faces, toward the middle of the strip, until it reaches the lot.
        double cx = (box.minX() + box.maxX()) / 2.0, cz = (box.minZ() + box.maxZ()) / 2.0;
        double dx = cx - from.getX(), dz = cz - from.getZ(), full = Math.sqrt(dx * dx + dz * dz);
        if (full < 1) return;
        double ux = dx / full, uz = dz / full, len = 0;
        while (len < full) {
            int x = (int) Math.floor(from.getX() + 0.5 + ux * len), z = (int) Math.floor(from.getZ() + 0.5 + uz * len);
            if (x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ()) break;
            len += 0.5;
        }
        int cleared = 0;
        for (double d = -1; d <= len; d += 0.5) {
            double px = from.getX() + 0.5 + ux * d, pz = from.getZ() + 0.5 + uz * d;
            for (int w = -4; w <= 4; w++) {
                int x = (int) Math.floor(px - uz * w), z = (int) Math.floor(pz + ux * w);
                if (x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ()) continue;
                int y = solidTop(level, x, z);
                if (y == Integer.MIN_VALUE) continue;
                for (int h = 1; h <= 24; h++) {
                    BlockPos p = new BlockPos(x, y + h, z);
                    if (clearable(level.getBlockState(p))) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        cleared++;
                    }
                }
                if (Math.abs(w) <= 1) {
                    BlockPos g = new BlockPos(x, y, z);
                    BlockState gs = level.getBlockState(g);
                    if (gs.is(Blocks.GRASS_BLOCK) || gs.is(Blocks.DIRT) || gs.is(Blocks.PODZOL)
                            || gs.is(Blocks.COARSE_DIRT) || gs.is(Blocks.MYCELIUM) || gs.is(Blocks.ROOTED_DIRT)) {
                        level.setBlock(g, Blocks.DIRT_PATH.defaultBlockState(), 2);
                    }
                }
            }
        }
        CasinoCraft.LOGGER.info("Laid a {}-block trail to the strip ({} blocks of trees and plants cleared)", (int) len, cleared);
    }

    /** Trees, leaves and plants a trail may clear; never terrain or water. */
    private static boolean clearable(BlockState s) {
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        return s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(Blocks.VINE) || s.is(Blocks.BAMBOO)
                || s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK)
                || s.is(Blocks.BEE_NEST) || s.is(Blocks.COCOA) || s.canBeReplaced();
    }

    /** The highest ground block at x, z under any trees or plants, or MIN_VALUE over water. */
    private static int solidTop(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        for (; y > level.getMinY(); y--) {
            BlockState s = level.getBlockState(new BlockPos(x, y, z));
            if (!s.getFluidState().isEmpty()) return Integer.MIN_VALUE;
            if (s.isAir() || clearable(s)) continue;
            return y;
        }
        return Integer.MIN_VALUE;
    }

    private static BlockPos ground(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4); // generate it
        for (int r = 0; r <= 6; r += 2) {
            for (int[] o : new int[][]{{0, 0}, {r, 0}, {-r, 0}, {0, r}, {0, -r}}) {
                int px = x + o[0], pz = z + o[1];
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, pz);
                BlockPos feet = new BlockPos(px, y, pz);
                var below = level.getBlockState(feet.below());
                if (!below.getFluidState().isEmpty() || !level.getFluidState(feet).isEmpty()) continue;
                if (!below.isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)) continue;
                if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) continue;
                return feet;
            }
        }
        return null;
    }

    private static void writeMarker(MinecraftServer server, long levelSeed, ChunkPos f) {
        Path marker = server.getWorldPath(LevelResource.ROOT).resolve(MARKER);
        if (Files.exists(marker)) return;
        try {
            Files.writeString(marker, levelSeed + " " + f.x + " " + f.z + "\n");
        } catch (IOException e) {
            CasinoCraft.LOGGER.warn("Could not write {}", MARKER, e);
        }
    }
}
