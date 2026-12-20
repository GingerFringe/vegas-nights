package com.casinocraft.world;

import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.registry.ModEntities;
import com.casinocraft.world.design.CasinoDesign;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Places a casino design into the world at an origin with a rotation, optionally clipped to a box. */
public final class CasinoPlacer {
    private CasinoPlacer() {}

    public static int sizeX(CasinoDesign d, Rotation r) {
        return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? d.depth : d.width;
    }

    public static int sizeZ(CasinoDesign d, Rotation r) {
        return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? d.width : d.depth;
    }

    /**
     * The box a design really occupies once built. Signs, awnings and tall decorations can reach
     * past the nominal footprint; world generation only writes inside the piece's box, so the box
     * has to cover them or they go missing.
     */
    public static BoundingBox box(CasinoDesign d, Rotation r, BlockPos origin) {
        int[] e = extent(d);
        BlockPos a = toWorld(d, r, origin, e[0], e[1], e[2]), b = toWorld(d, r, origin, e[3], e[4], e[5]);
        return BoundingBox.fromCorners(a, b);
    }

    private static final java.util.Map<CasinoDesign, int[]> EXTENTS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Local min x, y, z and max x, y, z of everything the design places (never smaller than its nominal size). */
    public static int[] extent(CasinoDesign d) {
        return EXTENTS.computeIfAbsent(d, k -> {
            int[] e = {0, -CasinoDesign.FOUNDATION, 0, k.width - 1, k.height, k.depth - 1};
            for (long seed = 0; seed < 4; seed++)
                for (BlockPos p : Audit.record(k, seed * 0x9E3779B97F4A7C15L).keySet()) {
                    e[0] = Math.min(e[0], p.getX());
                    e[1] = Math.min(e[1], p.getY());
                    e[2] = Math.min(e[2], p.getZ());
                    e[3] = Math.max(e[3], p.getX());
                    e[4] = Math.max(e[4], p.getY());
                    e[5] = Math.max(e[5], p.getZ());
                }
            return e;
        });
    }

    /** The world block position of design-local (x, y, z). */
    public static BlockPos toWorld(CasinoDesign d, Rotation rot, BlockPos origin, int x, int y, int z) {
        int W = d.width, D = d.depth, wx, wz;
        switch (rot) {
            case CLOCKWISE_90 -> { wx = D - 1 - z; wz = x; }
            case CLOCKWISE_180 -> { wx = W - 1 - x; wz = D - 1 - z; }
            case COUNTERCLOCKWISE_90 -> { wx = z; wz = W - 1 - x; }
            default -> { wx = x; wz = z; }
        }
        return origin.offset(wx, y, wz);
    }

    /** The world yaw of design-local +z (looking from the street into the building). */
    public static float yaw(Rotation rot) {
        return switch (rot) {
            case CLOCKWISE_90 -> 90f;
            case CLOCKWISE_180 -> 180f;
            case COUNTERCLOCKWISE_90 -> 270f;
            default -> 0f;
        };
    }

    /**
     * Builds the design. Only positions inside clip are touched, so world generation can call
     * this once per chunk; the seed makes every call lay out exactly the same casino.
     */
    public static void place(ServerLevelAccessor level, CasinoDesign d, Rotation rot, BlockPos origin, long seed, BoundingBox clip, int flags) {
        int W = d.width, D = d.depth;
        BlockSink sink = new BlockSink() {
            @Override
            public void set(int x, int y, int z, BlockState state) {
                BlockPos p = world(x, y, z);
                if (!clip.isInside(p)) return;
                level.setBlock(p, state.rotate(rot), flags);
            }

            @Override
            public void npc(double x, double y, double z, float yaw, NpcLook look, NpcPose pose, com.casinocraft.shop.Shop shop) {
                npc(x, y, z, yaw, look, pose, shop, "", 0);
            }

            @Override
            public void npc(double x, double y, double z, float yaw, NpcLook look, NpcPose pose, com.casinocraft.shop.Shop shop, String role, int walk) {
                double wx, wz;
                switch (rot) {
                    case CLOCKWISE_90 -> { wx = D - z; wz = x; }
                    case CLOCKWISE_180 -> { wx = W - x; wz = D - z; }
                    case COUNTERCLOCKWISE_90 -> { wx = z; wz = W - x; }
                    default -> { wx = x; wz = z; }
                }
                double px = origin.getX() + wx, py = origin.getY() + y, pz = origin.getZ() + wz;
                if (!clip.isInside(BlockPos.containing(px, py, pz))) return;
                ServerLevel server = level.getLevel();
                CasinoNpc npc = ModEntities.NPC.create(server, EntitySpawnReason.STRUCTURE);
                if (npc == null) return;
                float worldYaw = yaw + switch (rot) {
                    case CLOCKWISE_90 -> 90f;
                    case CLOCKWISE_180 -> 180f;
                    case COUNTERCLOCKWISE_90 -> 270f;
                    default -> 0f;
                };
                npc.snapTo(px, py, pz, worldYaw, 0);
                npc.face(worldYaw);
                NpcLook shown = com.casinocraft.Edition.look(look, (int) (px * 31 + pz));
                npc.setLook(shown);
                npc.setNpcPose(com.casinocraft.Edition.pose(look, shown, pose));
                if (shop != null) npc.setShop(shop);
                if (role != null && !role.isEmpty()) npc.setRole(role);
                if (walk > 0) npc.setWalkRadius(walk);
                level.addFreshEntity(npc);
            }

            @Override
            public void sign(int x, int y, int z, String text, int color, int span) {
                BlockPos p = world(x, y, z);
                if (!clip.isInside(p)) return;
                if (level.getBlockEntity(p) instanceof com.casinocraft.block.StoreSignBlockEntity be) be.set(text, color, span);
            }

            private BlockPos world(int x, int y, int z) {
                int wx, wz;
                switch (rot) {
                    case CLOCKWISE_90 -> { wx = D - 1 - z; wz = x; }
                    case CLOCKWISE_180 -> { wx = W - 1 - x; wz = D - 1 - z; }
                    case COUNTERCLOCKWISE_90 -> { wx = z; wz = W - 1 - x; }
                    default -> { wx = x; wz = z; }
                }
                return origin.offset(wx, y, wz);
            }
        };
        d.build(new Builder(sink, seed));
        BoundingBox all = box(d, rot, origin);
        if (all.intersects(clip)) brighten(level, intersection(all, clip), flags);
    }

    /** Light grid spacing; with level-15 lights at head height, every floor ends up at light 10 or brighter. */
    private static final int LIGHT_STEP = 5;

    /**
     * Lights the whole building evenly, inside and out: an invisible light at head height every
     * five blocks over every floor, stair landing, street and rooftop, so no corner stays dark at night.
     * The grid is aligned to the world, so chunk-by-chunk generation lights a building seamlessly.
     */
    static void brighten(ServerLevelAccessor level, BoundingBox b, int flags) {
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 15);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), below = new BlockPos.MutableBlockPos();
        for (int x = b.minX(); x <= b.maxX(); x++) {
            if (Math.floorMod(x, LIGHT_STEP) != 2) continue;
            for (int z = b.minZ(); z <= b.maxZ(); z++) {
                if (Math.floorMod(z, LIGHT_STEP) != 2) continue;
                for (int y = b.minY() + 1; y < b.maxY(); y++) {
                    p.set(x, y, z);
                    below.set(x, y - 1, z);
                    BlockState floor = level.getBlockState(below);
                    if (floor.isAir() || !floor.getFluidState().isEmpty() || !level.getBlockState(p).isAir()) continue;
                    if (floor.getCollisionShape(level, below).isEmpty()) continue;
                    p.set(x, y + 1, z);
                    if (level.getBlockState(p).isAir()) level.setBlock(p, light, flags);
                }
            }
        }
    }

    private static BoundingBox intersection(BoundingBox a, BoundingBox c) {
        return new BoundingBox(Math.max(a.minX(), c.minX()), Math.max(a.minY(), c.minY()), Math.max(a.minZ(), c.minZ()),
                Math.min(a.maxX(), c.maxX()), Math.min(a.maxY(), c.maxY()), Math.min(a.maxZ(), c.maxZ()));
    }
}
