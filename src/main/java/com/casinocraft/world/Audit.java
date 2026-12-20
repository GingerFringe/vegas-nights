package com.casinocraft.world;

import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.world.design.CasinoDesign;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Admin checks that the building designs are sound and that generated buildings match them. */
public final class Audit {
    private Audit() {}

    /** Every block a design ends up placing, by local position (later writes win). */
    public static Map<BlockPos, BlockState> record(CasinoDesign d, long seed) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        d.build(new Builder(new BlockSink() {
            @Override
            public void set(int x, int y, int z, BlockState state) {
                out.put(new BlockPos(x, y, z), state);
            }

            @Override
            public void npc(double x, double y, double z, float yaw, NpcLook look, NpcPose pose, com.casinocraft.shop.Shop shop) {}
        }, seed));
        return out;
    }

    /** Problems in the designs themselves: doors missing a half or mismatched. */
    public static List<String> designs() {
        List<String> out = new ArrayList<>();
        for (CasinoDesign d : CasinoDesign.values()) {
            Map<BlockPos, BlockState> m = record(d, 12345L);
            int doors = 0;
            BlockPos example = null;
            for (Map.Entry<BlockPos, BlockState> e : m.entrySet()) {
                BlockPos p = e.getKey();
                BlockState s = e.getValue();
                if (s.getBlock() instanceof DoorBlock) {
                    boolean lower = s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
                    BlockState other = m.get(lower ? p.above() : p.below());
                    if (other == null || other.getBlock() != s.getBlock() || other.getValue(DoorBlock.HALF) == s.getValue(DoorBlock.HALF)
                            || other.getValue(DoorBlock.FACING) != s.getValue(DoorBlock.FACING)) {
                        doors++;
                        example = p;
                    }
                }
            }
            // Building past the nominal size works (CasinoPlacer.extent grows the piece's box), but in
            // a strip it can run into the neighbors, so report it.
            int outside = 0;
            BlockPos far = null;
            for (BlockPos p : m.keySet()) {
                if (p.getX() < 0 || p.getZ() < 0 || p.getX() >= d.width || p.getZ() >= d.depth || p.getY() >= d.height) {
                    outside++;
                    far = p;
                }
            }
            if (outside > 0)
                out.add(d.id() + ": " + outside + " blocks outside its " + d.width + "x" + d.height + "x" + d.depth + " box, e.g. at " + far.toShortString());
            if (doors > 0)
                out.add(d.id() + ": " + doors + " broken door halves, e.g. at " + example.toShortString());
        }
        return out;
    }

    /**
     * Every door in every design, with what is wrong with it: blocked (a solid block right in
     * front of or behind it), loose (no wall beside it, or nothing above it), or swinging into
     * a solid block when open.
     */
    public static List<String> doors() {
        List<String> out = new ArrayList<>();
        for (CasinoDesign d : CasinoDesign.values()) {
            Map<BlockPos, BlockState> m = record(d, 12345L);
            java.util.Set<BlockPos> reach = reachable(m, d);
            int tables = 0;
            BlockPos lostTable = null;
            for (Map.Entry<BlockPos, BlockState> e : m.entrySet()) {
                if (!(e.getValue().getBlock() instanceof com.casinocraft.block.GameBlock)) continue;
                boolean ok = false;
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL)
                    for (int dy = -1; dy <= 0 && !ok; dy++) ok = reach.contains(e.getKey().relative(dir).above(dy));
                if (!ok) {
                    tables++;
                    lostTable = e.getKey();
                }
            }
            if (tables > 0) out.add(d.id() + " PROBLEMS " + tables + " game blocks nobody can walk up to, e.g. " + lostTable.toShortString());
            for (Map.Entry<BlockPos, BlockState> e : new TreeMap<>(m).entrySet()) {
                BlockState s = e.getValue();
                if (!(s.getBlock() instanceof DoorBlock) || s.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
                BlockPos p = e.getKey();
                net.minecraft.core.Direction f = s.getValue(DoorBlock.FACING);
                List<String> bad = new ArrayList<>();
                for (int dy = 0; dy <= 1; dy++) {
                    if (solid(m, p.relative(f).above(dy))) bad.add("blocked " + f + " y+" + dy);
                    if (solid(m, p.relative(f.getOpposite()).above(dy))) bad.add("blocked " + f.getOpposite() + " y+" + dy);
                }
                for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[]{f.getClockWise(), f.getCounterClockWise()}) {
                    BlockState n = m.get(p.relative(side));
                    if (n != null && n.getBlock() instanceof DoorBlock) continue; // the other half of a double door
                    for (int dy = 0; dy <= 1; dy++)
                        if (!solid(m, p.relative(side).above(dy))) bad.add("no wall " + side + " y+" + dy);
                }
                if (!solid(m, p.above(2))) bad.add("nothing above");
                for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[]{f, f.getOpposite()}) {
                    BlockPos q = p.relative(side);
                    if (walkable(m, q) && !reach.contains(q)) bad.add("can't get to the " + side + " side from the street");
                }
                out.add(d.id() + " door " + p.toShortString() + " facing " + f + " hinge " + s.getValue(DoorBlock.HINGE)
                        + (s.getValue(DoorBlock.OPEN) ? " open" : " closed") + (bad.isEmpty() ? " OK" : " PROBLEMS " + bad));
            }
        }
        return out;
    }

    /** Somewhere a player can stand: two clear blocks (doors count as clear) over something solid. */
    private static boolean walkable(Map<BlockPos, BlockState> m, BlockPos p) {
        if (solid(m, p) || solid(m, p.above())) return false;
        BlockPos below = p.below();
        BlockState s = m.get(below);
        if (s == null) return below.getY() <= 0; // untouched ground under the building
        return solid(m, below) || !s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    /** Every spot a player can walk to from the street (the front edge, z = 0), stepping up or down one block. */
    private static java.util.Set<BlockPos> reachable(Map<BlockPos, BlockState> m, CasinoDesign d) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>();
        for (int x = 0; x < d.width; x++)
            for (int y = -2; y <= 3; y++) {
                BlockPos p = new BlockPos(x, y, 0);
                if (walkable(m, p) && seen.add(p)) todo.add(p);
            }
        // Elevators link every floor of their shaft.
        Map<Long, List<BlockPos>> shafts = new HashMap<>();
        for (Map.Entry<BlockPos, BlockState> e : m.entrySet())
            if (e.getValue().getBlock() instanceof com.casinocraft.block.ElevatorBlock)
                shafts.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(e.getKey().getX(), e.getKey().getZ()), k -> new ArrayList<>()).add(e.getKey().above());
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            List<BlockPos> shaft = shafts.get(net.minecraft.world.level.ChunkPos.asLong(p.getX(), p.getZ()));
            if (shaft != null && shaft.contains(p))
                for (BlockPos q : shaft) if (walkable(m, q) && seen.add(q)) todo.add(q);
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(dir);
                if (n.getX() < -1 || n.getZ() < -1 || n.getX() > d.width || n.getZ() > d.depth) continue;
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos q = n.above(dy);
                    if (q.getY() < -2 || q.getY() > d.height + 2) continue;
                    if (dy == 1 && solid(m, p.above(2))) continue; // no headroom to jump
                    if (dy == -1 && solid(m, n) ) continue;
                    if (walkable(m, q) && seen.add(q)) todo.add(q);
                }
            }
        }
        return seen;
    }

    private static boolean solid(Map<BlockPos, BlockState> m, BlockPos p) {
        BlockState s = m.get(p);
        return s != null && !s.isAir() && !(s.getBlock() instanceof DoorBlock) && !(s.getBlock() instanceof com.casinocraft.block.VelvetRopeBlock)
                && blocksWay(s);
    }

    /** Carpets, low slabs, pressure plates and the like don't block the way; anything taller than half a block does. */
    private static boolean blocksWay(BlockState s) {
        var shape = s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        return !shape.isEmpty() && shape.max(net.minecraft.core.Direction.Axis.Y) > 0.5;
    }

    /** Compares the built casino pieces of every structure at pos with their designs. */
    public static List<String> world(ServerLevel level, BlockPos pos) {
        List<String> out = new ArrayList<>();
        for (StructureStart start : level.structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(pos), s -> true)) {
            for (StructurePiece piece : start.getPieces()) {
                if (!(piece instanceof CasinoPiece cp)) continue;
                Map<BlockPos, BlockState> m = record(cp.design(), cp.seed());
                Map<String, Integer> diffs = new TreeMap<>();
                Map<String, String> where = new HashMap<>();
                int total = 0, wrong = 0, unsupported = 0;
                for (Map.Entry<BlockPos, BlockState> e : m.entrySet()) {
                    BlockPos lp = e.getKey();
                    BlockPos wp = CasinoPlacer.toWorld(cp.design(), cp.rotation(), cp.origin(), lp.getX(), lp.getY(), lp.getZ());
                    if (!level.isLoaded(wp)) continue;
                    BlockState want = e.getValue().rotate(cp.rotation());
                    BlockState got = level.getBlockState(wp);
                    total++;
                    if (got != want) {
                        wrong++;
                        String k = BuiltInRegistries.BLOCK.getKey(want.getBlock()).getPath() + " -> " + BuiltInRegistries.BLOCK.getKey(got.getBlock()).getPath()
                                + (want.getBlock() == got.getBlock() ? " (state)" : "");
                        diffs.merge(k, 1, Integer::sum);
                        where.putIfAbsent(k, wp.toShortString());
                    } else if (!want.isAir() && !want.canSurvive(level, wp)) {
                        unsupported++;
                        String k = "unsupported " + want + " on " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(wp.below()).getBlock()).getPath()
                                + " under " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(wp.above()).getBlock()).getPath() + " local " + lp.toShortString();
                        diffs.merge(k, 1, Integer::sum);
                        where.putIfAbsent(k, wp.toShortString());
                    }
                }
                out.add(cp.design().id() + " rot=" + cp.rotation() + " checked=" + total + " wrong=" + wrong + " unsupported=" + unsupported);
                diffs.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(25)
                        .forEach(e -> out.add("   " + e.getValue() + "x " + e.getKey() + " @ " + where.get(e.getKey())));
            }
        }
        if (out.isEmpty()) out.add("No Vegas Nights building here");
        return out;
    }
}
