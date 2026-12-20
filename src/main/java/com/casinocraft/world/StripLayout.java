package com.casinocraft.world;

import com.casinocraft.world.design.CasinoDesign;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * The plan of a Vegas strip in strip-local coordinates: a road along x, buildings facing it from
 * both sides, plus a side street that leaves it at x 168 and bends west into a back street, lined
 * with banks, restaurants and shops. North-row buildings are turned around to face the road.
 */
public final class StripLayout {
    private StripLayout() {}

    public static final int SX = 216;
    /** The road starts at this local z (the deepest north building ends just before it). */
    public static final int ROAD_Z = 70;
    public static final int SOUTH_Z = ROAD_Z + 30;
    public static final int SZ = 248;
    /** West edge of the side street (24 wide) and north edge of the back street (24 wide). */
    public static final int SIDE_X = 168, BACK_Z = 200;

    public record Slot(CasinoDesign design, Rotation rot, int x, int z) {}

    public static List<Slot> slots(RandomSource random) {
        return slots(random, false);
    }

    /** The spawn strip always has the Grand and the Desert Neon; its west extension has the other three casinos. */
    public static List<Slot> slots(RandomSource random, boolean spawn) {
        List<Slot> s = new ArrayList<>();
        s.add(new Slot(CasinoDesign.ROAD, Rotation.NONE, 0, ROAD_Z));
        // The side street leaves the boulevard at x 168..191, runs south and turns west into a back street (z 200..223).
        s.add(new Slot(CasinoDesign.SIDE_STREET, Rotation.NONE, SIDE_X - 148, SOUTH_Z));
        // North side, entrances facing +z (the road)
        north(s, spawn || random.nextInt(5) < 3 ? CasinoDesign.GRAND : CasinoDesign.HOTEL_CASINO, 4);
        north(s, CasinoDesign.PLANTER, 76);
        north(s, CasinoDesign.HOTEL, 79);
        north(s, CasinoDesign.PLANTER, 113);
        north(s, CasinoDesign.NIGHTCLUB, 116);
        north(s, CasinoDesign.PLANTER, 146);
        north(s, CasinoDesign.CHAPEL, 149);
        north(s, CasinoDesign.PLANTER, 167);
        north(s, CasinoDesign.BILLBOARD, 170);
        north(s, CasinoDesign.PLANTER, 184);
        north(s, CasinoDesign.BILLBOARD, 187);
        north(s, CasinoDesign.PLANTER, 201);
        // South side, entrances facing -z (the road)
        CasinoDesign[] south = {CasinoDesign.DESERT_NEON, CasinoDesign.SALOON, CasinoDesign.RUNDOWN};
        south(s, spawn ? CasinoDesign.DESERT_NEON : south[random.nextInt(south.length)], 4);
        south(s, CasinoDesign.BAR, 66);
        south(s, CasinoDesign.DISPENSARY, 90);
        south(s, CasinoDesign.SMOKE_SHOP, 112);
        south(s, CasinoDesign.ALLEY, 128);
        south(s, CasinoDesign.LOUNGE, 138);
        south(s, CasinoDesign.BILLBOARD, SIDE_X + 24);
        // East of the side street (larger x), entrances facing -x
        east(s, CasinoDesign.DINER, 108);
        east(s, CasinoDesign.PAWN_SHOP, 130);
        east(s, CasinoDesign.BANK, 152);
        east(s, CasinoDesign.COFFEE_SHOP, 180);
        east(s, CasinoDesign.PARKING_LOT, 198);
        // West of the side street, entrances facing +x
        west(s, CasinoDesign.PIZZERIA, 132);
        west(s, CasinoDesign.TACO_TRUCK, 155);
        // North side of the back street, entrances facing +z
        s.add(new Slot(CasinoDesign.STEAKHOUSE, Rotation.CLOCKWISE_180, 112, BACK_Z - CasinoDesign.STEAKHOUSE.depth));
        s.add(new Slot(CasinoDesign.SUSHI_BAR, Rotation.CLOCKWISE_180, 88, BACK_Z - CasinoDesign.SUSHI_BAR.depth));
        s.add(new Slot(CasinoDesign.CAR_DEALER, Rotation.CLOCKWISE_180, 52, BACK_Z - CasinoDesign.CAR_DEALER.depth));
        // South side of the back street, entrances facing -z
        s.add(new Slot(CasinoDesign.GAS_STATION, Rotation.NONE, 120, BACK_Z + 24));
        s.add(new Slot(CasinoDesign.HOSPITAL, Rotation.NONE, 64, BACK_Z + 24));
        s.add(new Slot(CasinoDesign.PARKING_LOT, Rotation.NONE, 150, BACK_Z + 24));
        return s;
    }

    private static void east(List<Slot> s, CasinoDesign d, int z) {
        s.add(new Slot(d, Rotation.COUNTERCLOCKWISE_90, SIDE_X + 24, z));
    }

    private static void west(List<Slot> s, CasinoDesign d, int z) {
        s.add(new Slot(d, Rotation.CLOCKWISE_90, SIDE_X - d.depth, z));
    }

    private static void north(List<Slot> s, CasinoDesign d, int x) {
        s.add(new Slot(d, Rotation.CLOCKWISE_180, x, ROAD_Z - d.depth));
    }

    private static void south(List<Slot> s, CasinoDesign d, int x) {
        s.add(new Slot(d, Rotation.NONE, x, SOUTH_Z));
    }

    public static int sizeX(Rotation r) {
        return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? SZ : SX;
    }

    public static int sizeZ(Rotation r) {
        return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? SX : SZ;
    }

    /** Strip-local (x, z) to a world offset from the strip's min corner, for strip rotation r. */
    static int[] map(Rotation r, int x, int z) {
        return switch (r) {
            case CLOCKWISE_90 -> new int[]{SZ - 1 - z, x};
            case CLOCKWISE_180 -> new int[]{SX - 1 - x, SZ - 1 - z};
            case COUNTERCLOCKWISE_90 -> new int[]{z, SX - 1 - x};
            default -> new int[]{x, z};
        };
    }

    /** The pieces of a strip whose min corner is at origin (y = street level floor). */
    public static List<CasinoPiece> pieces(Rotation r, BlockPos origin, long seed) {
        return pieces(r, origin, seed, false);
    }

    public static List<CasinoPiece> pieces(Rotation r, BlockPos origin, long seed, boolean spawn) {
        return place(r, origin, seed, slots(RandomSource.create(seed), spawn));
    }

    // ---------------------------------------------------------------- the spawn strip's west extension

    /** How far the extension reaches west of the strip (strip-local x -ANNEX_W .. -1), and how deep it is. */
    public static final int ANNEX_W = 140, ANNEX_D = SOUTH_Z + 48;

    /** The extension, in the strip's own coordinates: the boulevard carries on west past three more casinos. */
    public static List<Slot> annexSlots() {
        List<Slot> s = new ArrayList<>();
        s.add(new Slot(CasinoDesign.ROAD_WEST, Rotation.NONE, -ANNEX_W, ROAD_Z));
        north(s, CasinoDesign.HOTEL_CASINO, -76);
        north(s, CasinoDesign.PLANTER, -79);
        north(s, CasinoDesign.PARKING_LOT, -104);
        north(s, CasinoDesign.PLANTER, -108);
        north(s, CasinoDesign.BILLBOARD, -123);
        north(s, CasinoDesign.PLANTER, -127);
        south(s, CasinoDesign.SALOON, -62);
        south(s, CasinoDesign.PLANTER, -66);
        south(s, CasinoDesign.RUNDOWN, -119);
        south(s, CasinoDesign.PLANTER, -123);
        south(s, CasinoDesign.BILLBOARD, -138);
        return s;
    }

    public static List<CasinoPiece> annexPieces(Rotation r, BlockPos stripOrigin, long seed) {
        return place(r, stripOrigin, seed, annexSlots());
    }

    /** The world box of the extension, for a strip whose min corner is at origin. */
    public static BoundingBox annexBox(Rotation r, BlockPos origin) {
        int[] a = map(r, -ANNEX_W, 0), b = map(r, -1, ANNEX_D - 1);
        return new BoundingBox(origin.getX() + Math.min(a[0], b[0]), origin.getY() - CasinoDesign.FOUNDATION, origin.getZ() + Math.min(a[1], b[1]),
                origin.getX() + Math.max(a[0], b[0]), origin.getY() + 47, origin.getZ() + Math.max(a[1], b[1]));
    }

    /** The extension's start chunk, for a strip that starts in stripChunk with rotation r: the chunk at the extension's middle. */
    public static net.minecraft.world.level.ChunkPos annexChunk(Rotation r, net.minecraft.world.level.ChunkPos stripChunk) {
        int x0 = stripChunk.getMiddleBlockX() - sizeX(r) / 2, z0 = stripChunk.getMiddleBlockZ() - sizeZ(r) / 2;
        int[] m = map(r, -ANNEX_W / 2, ANNEX_D / 2);
        return new net.minecraft.world.level.ChunkPos((x0 + m[0]) >> 4, (z0 + m[1]) >> 4);
    }

    private static List<CasinoPiece> place(Rotation r, BlockPos origin, long seed, List<Slot> slots) {
        List<CasinoPiece> out = new ArrayList<>();
        int i = 0;
        for (Slot slot : slots) {
            CasinoDesign d = slot.design();
            int w = CasinoPlacer.sizeX(d, slot.rot()), dd = CasinoPlacer.sizeZ(d, slot.rot());
            int[] a = map(r, slot.x(), slot.z()), b = map(r, slot.x() + w - 1, slot.z() + dd - 1);
            BlockPos min = origin.offset(Math.min(a[0], b[0]), 0, Math.min(a[1], b[1]));
            out.add(new CasinoPiece(d, slot.rot().getRotated(r), min, seed * 31 + (i++) * 7919L));
        }
        return out;
    }

    /** The world box the whole strip covers. */
    public static BoundingBox box(Rotation r, BlockPos origin) {
        return new BoundingBox(origin.getX(), origin.getY() - CasinoDesign.FOUNDATION, origin.getZ(),
                origin.getX() + sizeX(r) - 1, origin.getY() + 47, origin.getZ() + sizeZ(r) - 1);
    }
}
