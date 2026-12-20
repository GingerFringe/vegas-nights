package com.casinocraft.world.design;

import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.shop.Shop;
import com.casinocraft.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static com.casinocraft.world.design.StripBuildings.neon;

/**
 * Strip General Hospital, on the back street. One big ground floor behind a two-storey white
 * facade with red crosses and a helipad on the roof:
 * <pre>
 *   front (z 0..4): sidewalk, an ambulance bay and the emergency canopy
 *   z 6..12:  pharmacy (west) | lobby with reception and the ER doctor | cafeteria (east)
 *   z 14..15: a hallway the width of the building
 *   z 17..22: patient ward | exam room | exam room | operating room
 * </pre>
 * The nurse at reception sells medicine, the pharmacist sells boosts, the cafeteria cook sells
 * food, and the ER doctor patches you up on the spot for the price of a first aid kit.
 */
final class Hospital {
    private Hospital() {}

    static final List<NpcLook> VISITORS = List.of(NpcLook.PATIENT, NpcLook.PATIENT, NpcLook.GUEST_CASUAL, NpcLook.GUEST_TOURIST,
            NpcLook.GUEST_GRANDMA, NpcLook.GUEST_POLO, NpcLook.GUEST_DENIM, NpcLook.GUEST_SUNDRESS, NpcLook.GUEST_HOODIE);

    private static final int F = 5, CEIL = 7, ROOF = 12;

    static void build(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1;
        StripBuildings.lot(b, d, Blocks.STONE, Blocks.WHITE_CONCRETE, F);
        exterior(b, W, D);
        floors(b, W, D);
        lobby(b);
        pharmacy(b);
        cafeteria(b);
        backRooms(b, W, D);
        roof(b, W, D);
        b.lightFill(1, 2, F + 1, W - 1, 2, D - 1, 5, 14);
    }

    // ---------------------------------------------------------------- outside

    private static void exterior(Builder b, int W, int D) {
        Block wall = Blocks.WHITE_CONCRETE;
        b.walls(0, 1, F, W, ROOF, D, wall.defaultBlockState());
        // Inside, the floor above is solid (it's offices nobody visits); the ceiling is quartz.
        b.fill(1, CEIL, F + 1, W - 1, CEIL, D - 1, Blocks.SMOOTH_QUARTZ);
        b.fill(1, CEIL + 1, F + 1, W - 1, ROOF - 1, D - 1, Blocks.LIGHT_GRAY_CONCRETE);
        // A base course and a band between the storeys.
        b.fill(0, 1, F, W, 1, F, Blocks.SMOOTH_QUARTZ);
        b.fill(0, CEIL, F, W, CEIL, F, Blocks.LIGHT_BLUE_CONCRETE);
        // Ground floor windows either side of the doors.
        for (int y = 2; y <= 5; y++) {
            b.connectedLine(2, y, F, 14, true, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE);
            b.connectedLine(W - 15, y, F, 14, true, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE);
        }
        // Upper storey: dark blue window bands.
        for (int x = 2; x <= W - 2; x++) {
            if (x % 4 == 1) continue;
            for (int y = CEIL + 2; y <= CEIL + 3; y++) b.set(x, y, F, Blocks.BLUE_STAINED_GLASS);
        }
        // Red crosses on both ends of the facade.
        for (int cx : new int[]{5, W - 5}) {
            for (int k = -2; k <= 2; k++) {
                b.set(cx + k, 10, F, Blocks.RED_CONCRETE);
                b.set(cx, 10 + k, F, Blocks.RED_CONCRETE);
            }
            b.set(cx, 10, F, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true));
        }
        // The emergency entrance: glass doors under a canopy on quartz pillars.
        b.doubleDoor(21, 1, F, Blocks.BIRCH_DOOR, Direction.NORTH, Blocks.SMOOTH_QUARTZ);
        b.fill(17, 5, 1, 26, 5, F - 1, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        for (int x : new int[]{17, 26}) b.fill(x, 1, 1, x, 4, 1, Blocks.QUARTZ_PILLAR);
        for (int x = 18; x <= 25; x++) b.set(x, 4, 1, x % 2 == 0 ? neon("red") : Blocks.WHITE_CONCRETE);
        StripBuildings.storefront(b, W, F - 1, ROOF - 1, "STRIP GENERAL", 0xE02020, "Emergency - Pharmacy - Cafeteria", 0xFFFFFF);
        b.storeSign(24, 6, F - 1, Direction.NORTH, 6, "EMERGENCY", 0xFF3030);
        // The ambulance bay: a striped pad and an ambulance; benches and planters on the walk.
        for (int x = 31; x <= 40; x++) for (int z = 0; z <= 3; z++) b.set(x, 0, z, (x + z) % 3 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        ambulance(b, 33, 1);
        Deco.sofa(b, 8, 1, 3, Direction.NORTH, 3, Blocks.QUARTZ_STAIRS, null);
        for (int x : new int[]{1, 15, 28, W - 1}) b.set(x, 1, 4, Blocks.POTTED_AZALEA);
        Deco.streetLamp(b, 2, 1, 1, Direction.EAST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        Deco.streetLamp(b, W - 2, 1, 1, Direction.WEST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        b.npc(10, 1, 3, Direction.NORTH, NpcLook.PATIENT, NpcPose.SMOKE);
        b.npc(30, 1, 2, Direction.EAST, NpcLook.NURSE, NpcPose.STAND);
    }

    /** A boxy white ambulance, 6 long along x, with a red stripe and lights. */
    private static void ambulance(Builder b, int x, int z) {
        for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 2; j++) {
                boolean wheel = i == 1 || i == 4;
                b.set(x + i, 1, z + j, wheel ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE);
                b.set(x + i, 2, z + j, i == 5 ? Blocks.BLACK_STAINED_GLASS : i == 2 || i == 3 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
                if (i < 5) b.set(x + i, 3, z + j, Blocks.WHITE_CONCRETE);
            }
        }
        b.set(x + 4, 4, z, neon("red"));
        b.set(x + 4, 4, z + 1, neon("blue"));
    }

    // ---------------------------------------------------------------- inside

    private static void floors(Builder b, int W, int D) {
        for (int x = 1; x < W; x++)
            for (int z = F + 1; z < D; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.POLISHED_DIORITE);
        // A green line down the hallway to follow.
        b.fill(1, 0, 14, W - 1, 0, 14, Blocks.LIME_CONCRETE);
        // Walls: lobby | wings, front | hallway, hallway | rooms, and between the rooms.
        Block w = Blocks.WHITE_CONCRETE;
        b.fill(13, 1, F + 1, 13, CEIL - 1, 12, w);
        b.fill(30, 1, F + 1, 30, CEIL - 1, 12, w);
        b.fill(1, 1, 13, W - 1, CEIL - 1, 13, w);
        b.fill(1, 1, 16, W - 1, CEIL - 1, 16, w);
        for (int x : new int[]{12, 21, 30}) b.fill(x, 1, 17, x, CEIL - 1, D - 1, w);
        // Openings: lobby to the wings, lobby to the hallway, hallway to each room.
        b.air(13, 1, 6, 13, 3, 8);
        b.air(30, 1, 6, 30, 3, 8);
        b.air(22, 1, 13, 25, 3, 13);
        for (int[] o : new int[][]{{6, 7}, {16, 17}, {25, 26}, {36, 37}}) b.air(o[0], 1, 16, o[1], 3, 16);
        // Ceiling lights.
        for (int x = 3; x < W; x += 5)
            for (int z = F + 2; z < D; z += 4) b.set(x, CEIL, z, Blocks.SEA_LANTERN);
        // Wall trim: a light blue stripe at hand height in the hallway.
        b.fill(1, 2, 13, W - 1, 2, 13, Blocks.LIGHT_BLUE_TERRACOTTA);
        b.air(22, 2, 13, 25, 2, 13);
        b.fill(1, 2, 16, W - 1, 2, 16, Blocks.LIGHT_BLUE_TERRACOTTA);
        for (int[] o : new int[][]{{6, 7}, {16, 17}, {25, 26}, {36, 37}}) b.air(o[0], 2, 16, o[1], 2, 16);
        // Room signs hung over the doors (in front of the wall, so their backs never show).
        b.storeSign(8, 4, 15, Direction.NORTH, 4, "WARD", 0x40C0FF);
        b.storeSign(18, 4, 15, Direction.NORTH, 4, "EXAM 1", 0x40C0FF);
        b.storeSign(27, 4, 15, Direction.NORTH, 4, "EXAM 2", 0x40C0FF);
        b.storeSign(38, 4, 15, Direction.NORTH, 4, "SURGERY", 0xFF4040);
        b.storeSign(25, 4, 12, Direction.NORTH, 4, "PATIENTS", 0x40C0FF);
        // Art along the hallway.
        for (int x : new int[]{4, 10, 33, 40}) Deco.picture(b, x, 4, 13, true, Blocks.BIRCH_PLANKS,
                x % 3 == 0 ? Blocks.LIGHT_BLUE_TERRACOTTA : x % 3 == 1 ? Blocks.LIME_TERRACOTTA : Blocks.YELLOW_TERRACOTTA);
        // Hallway benches and plants.
        Deco.sofa(b, 2, 1, 15, Direction.NORTH, 3, Blocks.QUARTZ_STAIRS, null);
        b.npc(3, 1, 15, Direction.NORTH, NpcLook.GUEST_GRANDMA, NpcPose.SIT);
        Deco.bigPlant(b, 12, 1, 14, Blocks.WHITE_CONCRETE);
        Deco.bigPlant(b, 31, 1, 14, Blocks.WHITE_CONCRETE);
        b.walker(18, 1, 14, NpcLook.NURSE, "", 10);
        b.walker(34, 1, 15, NpcLook.DOCTOR, "", 8);
    }

    private static void lobby(Builder b) {
        // Reception desk with the nurse behind it.
        b.fill(15, 1, 11, 19, 1, 11, Blocks.SMOOTH_QUARTZ);
        b.set(19, 1, 12, Blocks.SMOOTH_QUARTZ);
        b.set(15, 2, 11, Blocks.LANTERN);
        b.set(19, 2, 11, Blocks.FLOWER_POT);
        b.shopkeeper(17, 1, 12, Direction.NORTH, NpcLook.NURSE, Shop.HOSPITAL);
        // The ER doctor, by the hallway.
        b.talker(27, 1, 12, Direction.NORTH, NpcLook.DOCTOR, NpcPose.STAND, "doctor");
        // Waiting chairs with their backs to the windows, a TV and a vending machine.
        Deco.sofaWithGuests(b, 19, 1, 6, Direction.SOUTH, 5, Blocks.QUARTZ_STAIRS, null, VISITORS, 0.5);
        Deco.sofaWithGuests(b, 28, 1, 6, Direction.SOUTH, 5, Blocks.QUARTZ_STAIRS, null, VISITORS, 0.5);
        Deco.tv(b, 29, 4, 9, false, Blocks.BLACK_STAINED_GLASS);
        Deco.vending(b, 14, 1, 12, Direction.EAST, Blocks.RED_CONCRETE);
        Deco.bigPlant(b, 29, 1, 6, Blocks.WHITE_CONCRETE);
        Deco.picture(b, 13, 4, 10, false, Blocks.BIRCH_PLANKS, Blocks.CYAN_TERRACOTTA);
        b.storeSign(21, 5, 14, Direction.SOUTH, 4, "WAITING ROOM", 0xFFFFFF);
        b.talker(21, 1, 9, Direction.SOUTH, NpcLook.PATIENT, NpcPose.STAND, "patient");
    }

    private static void pharmacy(Builder b) {
        // Counter, the pharmacist, and shelves of medicine behind.
        b.fill(2, 1, 10, 11, 1, 10, Blocks.SMOOTH_QUARTZ);
        for (int x = 1; x <= 12; x++) {
            b.set(x, 1, 12, Builder.facing(Blocks.BARREL, Direction.NORTH));
            b.set(x, 2, 12, x % 3 == 0 ? Blocks.BREWING_STAND.defaultBlockState() : Blocks.WHITE_STAINED_GLASS.defaultBlockState());
            b.set(x, 3, 12, Builder.facing(Blocks.BARREL, Direction.NORTH));
        }
        b.set(1, 1, 11, Blocks.WHITE_CONCRETE);
        b.set(1, 1, 10, Blocks.WHITE_CONCRETE);
        b.shopkeeper(6, 1, 11, Direction.NORTH, NpcLook.PHARMACIST, Shop.PHARMACY);
        b.set(4, 2, 10, Blocks.BREWING_STAND);
        b.set(9, 2, 10, Blocks.BREWING_STAND);
        // A green cross over the door into the lobby, and a little waiting bench.
        for (int k = -1; k <= 1; k++) {
            b.set(7 + k, 5, 12, Blocks.LIME_CONCRETE);
            b.set(7, 5 + k, 12, Blocks.LIME_CONCRETE);
        }
        Deco.sofaWithGuests(b, 1, 1, 6, Direction.EAST, 3, Blocks.QUARTZ_STAIRS, null, VISITORS, 0.4);
        Deco.plant(b, 12, 1, 6);
    }

    private static void cafeteria(Builder b) {
        b.fill(33, 1, 11, 40, 1, 11, Blocks.SMOOTH_STONE);
        for (int x = 31; x <= 42; x++) {
            b.set(x, 1, 12, x % 4 == 0 ? Blocks.SMOKER.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
            b.set(x, 2, 12, x % 4 == 2 ? Blocks.CAULDRON.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        b.shopkeeper(36, 1, 12, Direction.NORTH, NpcLook.CHEF, Shop.CAFETERIA);
        Deco.diningSet(b, 34, 1, 8, Blocks.BIRCH_FENCE, Blocks.BIRCH_PRESSURE_PLATE, Blocks.BIRCH_STAIRS, VISITORS, 0.45);
        Deco.diningSet(b, 39, 1, 8, Blocks.BIRCH_FENCE, Blocks.BIRCH_PRESSURE_PLATE, Blocks.BIRCH_STAIRS, VISITORS, 0.45);
        Deco.picture(b, 42, 3, 9, false, Blocks.BIRCH_PLANKS, Blocks.ORANGE_TERRACOTTA);
    }

    private static void backRooms(Builder b, int W, int D) {
        // Patient ward: three beds with curtains, drips and a sink.
        for (int i = 0; i < 3; i++) {
            int x = 2 + i * 3;
            b.bed(x, 1, D - 1, Direction.NORTH, Blocks.WHITE_BED);
            b.set(x + 1, 1, D - 1, Blocks.END_ROD);
            b.set(x + 1, 2, D - 1, Blocks.END_ROD);
            if (i < 2) for (int y = 1; y <= 2; y++) b.connectedLine(x + 2, y, D - 3, 3, false, Blocks.WHITE_STAINED_GLASS_PANE);
            if (i != 1) b.npc(x, 1, D - 2, Direction.NORTH, NpcLook.PATIENT, NpcPose.SIT);
        }
        b.set(11, 1, D - 1, Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LEVEL_CAULDRON, 3));
        b.npc(9, 1, 18, Direction.WEST, NpcLook.NURSE, NpcPose.DEAL);
        // Exam room A: an exam bed, a desk and a doctor.
        examRoom(b, 13, 20, D, true);
        // Exam room B, the other way round.
        examRoom(b, 22, 29, D, false);
        // Operating room: the table under bright lights, surgeons, a nurse, monitors and supplies.
        b.fill(35, 1, 19, 37, 1, 19, Blocks.WHITE_CONCRETE);
        b.fill(35, 2, 19, 37, 2, 19, Blocks.LIGHT_BLUE_CARPET);
        for (int x = 35; x <= 37; x++) b.set(x, CEIL, 19, Blocks.SEA_LANTERN);
        b.npc(36, 1, 18, Direction.SOUTH, NpcLook.DOCTOR, NpcPose.DEAL);
        b.npc(36, 1, 20, Direction.NORTH, NpcLook.DOCTOR, NpcPose.DEAL);
        b.npc(34, 1, 21, Direction.EAST, NpcLook.NURSE, NpcPose.STAND);
        for (int z = 17; z <= D - 1; z++) {
            b.set(W - 1, 1, z, Blocks.WHITE_CONCRETE);
            b.set(W - 1, 2, z, z % 2 == 0 ? Blocks.BREWING_STAND.defaultBlockState() : Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }
        b.set(W - 1, 3, 19, Builder.facing(Blocks.OBSERVER, Direction.WEST));
        b.set(W - 1, 3, 20, Blocks.BLACK_STAINED_GLASS);
        b.set(32, 1, D - 1, Blocks.CAULDRON);
        b.set(31, 1, D - 1, Blocks.WHITE_CONCRETE);
    }

    private static void examRoom(Builder b, int x1, int x2, int D, boolean bedWest) {
        int bx = bedWest ? x1 + 1 : x2 - 1, dx = bedWest ? x2 - 1 : x1 + 1;
        b.bed(bx, 1, D - 1, Direction.NORTH, Blocks.LIGHT_BLUE_BED);
        b.set(dx, 1, D - 1, Blocks.SPRUCE_PLANKS);
        b.set(dx, 2, D - 1, Blocks.FLOWER_POT);
        b.set(dx, 1, D - 2, Builder.stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
        Deco.picture(b, (x1 + x2) / 2, 3, D, true, Blocks.BIRCH_PLANKS, Blocks.LIGHT_BLUE_TERRACOTTA);
        b.npc((x1 + x2) / 2, 1, D - 3, bedWest ? Direction.WEST : Direction.EAST, NpcLook.DOCTOR, NpcPose.STAND);
        if (!bedWest) b.npc(bx, 1, D - 2, Direction.WEST, NpcLook.PATIENT, NpcPose.SIT);
    }

    // ---------------------------------------------------------------- roof

    private static void roof(Builder b, int W, int D) {
        b.fill(0, ROOF, F, W, ROOF, D, Blocks.SMOOTH_STONE);
        b.walls(0, ROOF + 1, F, W, ROOF + 1, D, Blocks.WHITE_CONCRETE.defaultBlockState());
        // Helipad: a gray square with a yellow ring and a white H.
        int cx = W - 11, cz = (F + D) / 2;
        for (int x = cx - 6; x <= cx + 6; x++) {
            for (int z = cz - 6; z <= cz + 6; z++) {
                boolean ring = Math.abs(x - cx) == 6 || Math.abs(z - cz) == 6;
                b.set(x, ROOF, z, ring ? Blocks.YELLOW_CONCRETE : Blocks.GRAY_CONCRETE);
            }
        }
        for (int z = cz - 3; z <= cz + 3; z++) {
            b.set(cx - 2, ROOF, z, Blocks.WHITE_CONCRETE);
            b.set(cx + 2, ROOF, z, Blocks.WHITE_CONCRETE);
        }
        for (int x = cx - 2; x <= cx + 2; x++) b.set(x, ROOF, cz, Blocks.WHITE_CONCRETE);
        for (int[] c : new int[][]{{cx - 6, cz - 6}, {cx + 6, cz - 6}, {cx - 6, cz + 6}, {cx + 6, cz + 6}})
            b.set(c[0], ROOF + 1, c[1], Blocks.SEA_LANTERN);
        // Air conditioning units on the other end.
        for (int x : new int[]{5, 10}) {
            b.fill(x, ROOF + 1, F + 4, x + 2, ROOF + 2, F + 6, Blocks.IRON_BLOCK);
            b.set(x + 1, ROOF + 3, F + 5, Blocks.IRON_TRAPDOOR);
        }
    }
}
