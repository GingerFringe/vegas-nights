package com.casinocraft.world.design;

import com.casinocraft.GameType;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.registry.ModBlocks;
import com.casinocraft.shop.Shop;
import com.casinocraft.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * A frontier town block: the bank with its cashier cage and vault, the saloon with a long bar
 * and card tables, the general store, a hallway to the jail, the dance hall and the corral
 * with its outhouses.
 */
final class SaloonCasino {
    private SaloonCasino() {}

    static final Palette P = new Palette(
            Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_SPRUCE_LOG,
            Blocks.OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.LANTERN,
            Blocks.BROWN_STAINED_GLASS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS,
            Blocks.DARK_OAK_SLAB, Blocks.SPRUCE_SLAB,
            Blocks.RED_WOOL, Blocks.DARK_OAK_PLANKS, Blocks.IRON_BARS, Blocks.POTTED_DEAD_BUSH,
            List.of(NpcLook.GUEST_RANCHER, NpcLook.GUEST_PROSPECTOR, NpcLook.GUEST_LEATHER, NpcLook.GUEST_CASUAL,
                    NpcLook.GUEST_RED_DRESS, NpcLook.GUEST_GRANDMA, NpcLook.GUEST_SUIT_GREY, NpcLook.GUEST_BIKER, NpcLook.GUEST_FLANNEL, NpcLook.GUEST_DENIM),
            NpcLook.DEALER_WESTERN, NpcLook.CASHIER, NpcLook.BARTENDER,
            List.of(NpcLook.SINGER, NpcLook.PIANIST, NpcLook.DANCER, NpcLook.FIDDLER, NpcLook.MARIACHI));

    /** A wagon-wheel chandelier hanging from the ceiling. */
    static void wheel(Builder b, int x, int ceil, int z) {
        b.set(x, ceil - 1, z, Blocks.IRON_CHAIN);
        b.set(x, ceil - 2, z, Blocks.SPRUCE_PLANKS);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            b.set(x + d.getStepX(), ceil - 2, z + d.getStepZ(), Builder.slab(Blocks.SPRUCE_SLAB, false));
            b.set(x + d.getStepX() * 2, ceil - 2, z + d.getStepZ() * 2, Blocks.SPRUCE_FENCE);
            b.set(x + d.getStepX() * 2, ceil - 3, z + d.getStepZ() * 2, Builder.hangingLantern(Blocks.LANTERN));
        }
    }

    /** A false-front facade with a sign: wall from x1 to x2 at depth z rising to top. */
    static void falseFront(Builder b, int x1, int x2, int z, int top, Block face, Block trim, String sign, BlockState ink) {
        b.fill(x1, 1, z, x2, top, z, face);
        for (int x = x1; x <= x2; x++) b.set(x, top + 1, z, (x - x1) % 2 == 0 ? trim : Blocks.AIR);
        b.fill(x1, top, z, x2, top, z, trim);
        b.centeredText(sign, (x1 + x2 + 1) / 2, top - 2, z - 1, new BlockState[]{ink}, 1);
    }

    static void build(Builder b, CasinoDesign d) {
        final int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        final int FRONT = 11, CEIL = 8;
        b.air(0, 1, 0, W, H, D);
        b.fill(0, -CasinoDesign.FOUNDATION, 0, W, -1, D, Blocks.COBBLESTONE);
        b.fill(0, 0, 0, W, 0, D, Blocks.COARSE_DIRT);

        // ---------------- Street
        b.fill(0, 0, 0, W, 0, 6, Blocks.DIRT_PATH);
        for (int x = 0; x <= W; x += 3) b.set(x, 0, b.rnd.nextInt(7), Blocks.COARSE_DIRT);
        // Hitching rails, with gaps in front of the bank (x7) and store (x49) doors
        b.connectedLine(2, 1, 7, 4, true, Blocks.SPRUCE_FENCE);
        b.connectedLine(9, 1, 7, 3, true, Blocks.SPRUCE_FENCE);
        b.connectedLine(46, 1, 7, 2, true, Blocks.SPRUCE_FENCE);
        b.connectedLine(51, 1, 7, 5, true, Blocks.SPRUCE_FENCE);
        b.set(14, 1, 7, Blocks.HAY_BLOCK);
        b.set(15, 1, 7, Blocks.HAY_BLOCK);
        b.set(14, 2, 7, Blocks.HAY_BLOCK);
        b.set(44, 1, 7, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LEVEL_CAULDRON, 3));
        b.set(43, 1, 7, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LEVEL_CAULDRON, 3));
        for (int[] c : new int[][]{{1, 2}, {W - 1, 3}, {24, 1}}) {
            b.set(c[0], 0, c[1], Blocks.SAND);
            b.fill(c[0], 1, c[1], c[0], 2 + b.rnd.nextInt(2), c[1], Blocks.CACTUS);
        }
        b.npc(20, 1, 4, Direction.SOUTH, NpcLook.GUEST_PROSPECTOR, NpcPose.STAND);
        b.npc(35, 1, 5, Direction.WEST, NpcLook.GUEST_RANCHER, NpcPose.SMOKE);

        // ---------------- Porch / boardwalk
        b.fill(0, 0, 8, W, 0, FRONT - 1, Blocks.SPRUCE_PLANKS);
        for (int x = 0; x <= W; x += 4) b.fill(x, 1, 8, x, 4, 8, Blocks.STRIPPED_SPRUCE_LOG);
        b.fill(0, 5, 8, W, 5, FRONT - 1, Builder.slab(Blocks.SPRUCE_SLAB, false));
        for (int x = 2; x <= W; x += 6) b.set(x, 4, 9, Builder.hangingLantern(Blocks.LANTERN));
        Deco.sofaWithGuests(b, 3, 1, 10, Direction.SOUTH, 3, Blocks.SPRUCE_STAIRS, null, P.guests(), 0.5);
        Deco.sofaWithGuests(b, 52, 1, 10, Direction.SOUTH, 3, Blocks.SPRUCE_STAIRS, null, P.guests(), 0.5);
        b.set(9, 1, 10, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(10, 1, 10, Builder.facing(Blocks.BARREL, Direction.UP));

        // ---------------- Buildings: bank (0..15), saloon (16..41), store (42..57); back: jail, hall, dance hall
        int BANK2 = 15, SAL1 = 16, SAL2 = 41, STORE1 = 42, BACK = 29, HALL1 = 30, HALL2 = 33;
        BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
        b.walls(0, 1, FRONT, BANK2, CEIL, BACK, Blocks.SPRUCE_PLANKS.defaultBlockState());
        b.walls(SAL1, 1, FRONT, SAL2, CEIL + 1, D - 1, planks);
        b.walls(STORE1, 1, FRONT, W, CEIL, BACK, Blocks.SPRUCE_PLANKS.defaultBlockState());
        b.walls(0, 1, BACK + 1, BANK2, CEIL - 1, 41, Blocks.STONE_BRICKS.defaultBlockState());
        for (int[] c : new int[][]{{0, FRONT}, {BANK2, FRONT}, {SAL1, FRONT}, {SAL2, FRONT}, {STORE1, FRONT}, {W, FRONT}, {0, BACK}, {W, BACK}, {SAL1, D - 1}, {SAL2, D - 1}})
            b.fill(c[0], 1, c[1], c[0], CEIL, c[1], Blocks.STRIPPED_DARK_OAK_LOG);
        b.fill(SAL1 + 1, 1, HALL1, SAL2 - 1, CEIL, HALL1, planks);
        b.fill(SAL1 + 1, 1, HALL2, SAL2 - 1, CEIL, HALL2, planks);
        // Floors, ceilings, roofs
        b.fill(1, 0, FRONT + 1, BANK2 - 1, 0, BACK - 1, Blocks.SPRUCE_PLANKS);
        b.fill(SAL1 + 1, 0, FRONT + 1, SAL2 - 1, 0, D - 2, Blocks.DARK_OAK_PLANKS);
        b.fill(STORE1 + 1, 0, FRONT + 1, W - 1, 0, BACK - 1, Blocks.SPRUCE_PLANKS);
        b.fill(1, 0, BACK + 2, BANK2 - 1, 0, 40, Blocks.COBBLESTONE);
        b.fill(1, CEIL, FRONT + 1, BANK2 - 1, CEIL, BACK - 1, Blocks.SPRUCE_PLANKS);
        b.fill(SAL1 + 1, CEIL + 1, FRONT + 1, SAL2 - 1, CEIL + 1, D - 2, Blocks.SPRUCE_PLANKS);
        b.fill(STORE1 + 1, CEIL, FRONT + 1, W - 1, CEIL, BACK - 1, Blocks.SPRUCE_PLANKS);
        b.fill(1, CEIL - 1, BACK + 2, BANK2 - 1, CEIL - 1, 40, Blocks.STONE_BRICK_SLAB);
        // Windows
        for (int x : new int[]{3, 11, 46, 54}) b.fill(x, 2, FRONT, x + 1, 4, FRONT, Blocks.BROWN_STAINED_GLASS_PANE);
        for (int x : new int[]{19, 23, 34, 38}) b.fill(x, 2, FRONT, x + 1, 5, FRONT, Blocks.BROWN_STAINED_GLASS_PANE);
        for (int z = 14; z < D - 2; z += 5) {
            if (z >= HALL1 && z <= HALL2) continue;
            b.fill(SAL1, 3, z, SAL1, 5, z + 1, Blocks.BROWN_STAINED_GLASS_PANE);
            b.fill(SAL2, 3, z, SAL2, 5, z + 1, Blocks.BROWN_STAINED_GLASS_PANE);
        }
        // Doors
        b.air(27, 1, FRONT, 30, 4, FRONT);                 // saloon batwing doors
        b.set(27, 2, FRONT, Builder.trapdoor(Blocks.SPRUCE_TRAPDOOR, Direction.EAST, false, true));
        b.set(30, 2, FRONT, Builder.trapdoor(Blocks.SPRUCE_TRAPDOOR, Direction.WEST, false, true));
        b.air(BANK2, 1, 14, SAL1, 3, 15);                  // bank <-> saloon
        b.air(SAL2, 1, 14, STORE1, 3, 15);                 // saloon <-> store
        b.air(21, 1, HALL1, 22, 3, HALL1);                 // saloon -> hallway
        b.air(35, 1, HALL1, 36, 3, HALL1);
        b.air(27, 1, HALL2, 30, 4, HALL2);                 // hallway -> dance hall
        b.air(BANK2, 1, 31, SAL1, 3, 32);                  // hallway <-> jail
        b.air(SAL2, 1, 31, SAL2, 3, 32);                   // hallway -> corral
        // False fronts with signs
        falseFront(b, 0, BANK2, FRONT, 12, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, "BANK", Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState());
        falseFront(b, SAL1, SAL2, FRONT, 16, Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, "SALOON", Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState());
        falseFront(b, STORE1, W, FRONT, 12, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, "SHOP", Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState());
        b.air(27, 1, FRONT, 30, 4, FRONT);
        b.frontDoor(7, 1, FRONT, Blocks.SPRUCE_DOOR, Direction.NORTH, Direction.WEST);
        b.frontDoor(49, 1, FRONT, Blocks.SPRUCE_DOOR, Direction.NORTH, Direction.EAST);
        for (int x : new int[]{3, 11, 46, 54}) b.fill(x, 2, FRONT, x + 1, 4, FRONT, Blocks.BROWN_STAINED_GLASS_PANE);
        for (int x : new int[]{19, 23, 34, 38}) b.fill(x, 2, FRONT, x + 1, 5, FRONT, Blocks.BROWN_STAINED_GLASS_PANE);
        for (int x = SAL1; x <= SAL2; x += 3) b.set(x, 7, FRONT - 1, Blocks.LANTERN);

        // ---------------- Bank: cashier cage and vault
        Furnish.cashierCage(b, 2, 13, 1, 19, Direction.NORTH, P);
        b.fill(1, 1, 22, BANK2 - 1, CEIL - 1, 22, Blocks.STONE_BRICKS);
        b.door(7, 1, 22, Blocks.IRON_DOOR, Direction.NORTH, false);
        for (int x = 2; x <= 13; x += 2) for (int z = 24; z <= 27; z += 3) {
            b.set(x, 1, z, ModBlocks.GILDED_BLOCK);
            if (b.rnd.nextBoolean()) b.set(x, 2, z, ModBlocks.GILDED_BLOCK);
        }
        b.set(1, 1, 28, Blocks.CHEST);
        b.set(14, 1, 28, Blocks.CHEST);
        Deco.rope(b, 2, 1, 16, 12, true);
        b.npc(3, 1, 13, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND);
        b.set(1, 1, FRONT + 1, Blocks.POTTED_DEAD_BUSH);
        b.set(14, 1, FRONT + 1, Blocks.POTTED_DEAD_BUSH);

        // ---------------- Saloon hall (x 17..40, z 12..29)
        Furnish.bar(b, 29, 39, 1, 26, Direction.NORTH, P, Shop.BAR);
        b.fill(29, 3, 28, 39, 4, 28, Blocks.BOOKSHELF);
        for (int z = 13; z <= 25; z += 2) b.machine(SAL1 + 1, 1, z, GameType.SLOTS, Direction.EAST, Blocks.SPRUCE_SLAB, P.guests(), 0.4);
        b.tableGame(22, 1, 16, GameType.BLACKJACK, Direction.SOUTH, P.dealer(), P.guests(), 0.8);
        b.tableGame(28, 1, 16, GameType.BLACKJACK, Direction.SOUTH, P.dealer(), P.guests(), 0.8);
        b.tableGame(34, 1, 16, GameType.BLACKJACK, Direction.SOUTH, P.dealer(), P.guests(), 0.8);
        b.tableGame(22, 1, 21, GameType.ROULETTE, Direction.SOUTH, P.dealer(), P.guests(), 0.8);
        b.tableGame(28, 1, 21, GameType.CRAPS, Direction.SOUTH, P.dealer(), P.guests(), 0.8);
        b.tableGame(34, 1, 21, GameType.CRAPLESS_CRAPS, Direction.SOUTH, P.dealer(), P.guests(), 0.8);
        // Piano corner
        b.set(19, 1, 28, Blocks.DARK_OAK_PLANKS);
        b.set(20, 1, 28, Blocks.DARK_OAK_PLANKS);
        b.set(19, 1, 27, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.set(20, 1, 27, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.npc(20, 1, 26, Direction.SOUTH, NpcLook.PIANIST, NpcPose.PLAY_MUSIC);
        Deco.diningSet(b, 24, 1, 26, Blocks.SPRUCE_FENCE, Blocks.RED_CARPET, Blocks.SPRUCE_STAIRS, P.guests(), 0.5);
        for (int x : new int[]{22, 34}) for (int z : new int[]{18, 24}) wheel(b, x, CEIL + 1, z);
        wheel(b, 28, CEIL + 1, 24);
        Deco.picture(b, 28, 6, D - 1, true, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.BROWN_GLAZED_TERRACOTTA);
        b.set(SAL2 - 1, 1, FRONT + 1, Blocks.POTTED_DEAD_BUSH);
        Furnish.mingle(b, P, 1, new int[][]{{25, 13}, {31, 13}, {37, 13}, {25, 19}, {31, 19}, {37, 19}, {26, 24}, {32, 24}}, 0.5);
        b.walker(28, 1, 13, NpcLook.GUEST_PROSPECTOR, "gambler", 3);
        b.talker(31, 1, 25, Direction.NORTH, NpcLook.GUEST_RANCHER, NpcPose.DRINK, "local");

        // ---------------- General store
        b.fill(44, 1, 22, 55, 1, 22, Blocks.SPRUCE_PLANKS);
        b.fill(44, 2, 22, 55, 2, 22, Builder.slab(Blocks.SPRUCE_SLAB, false));
        b.set(46, 3, 22, Blocks.CANDLE);
        b.shopkeeper(50, 1, 23, Direction.NORTH, NpcLook.SMOKE_CLERK, Shop.SMOKE_SHOP);
        for (int x = 44; x <= 55; x++) {
            b.set(x, 1, BACK - 1, x % 2 == 0 ? Builder.facing(Blocks.BARREL, Direction.NORTH) : Blocks.CHISELED_BOOKSHELF.defaultBlockState());
            b.set(x, 2, BACK - 1, Blocks.BOOKSHELF);
        }
        for (int z = 13; z <= 20; z += 2) {
            b.set(STORE1 + 1, 1, z, Builder.facing(Blocks.BARREL, Direction.EAST));
            b.set(W - 1, 1, z, Blocks.HAY_BLOCK);
        }
        b.set(50, 1, 16, Blocks.CRAFTING_TABLE);
        b.set(51, 1, 16, Blocks.FLETCHING_TABLE);
        b.npc(48, 1, 18, Direction.SOUTH, NpcLook.GUEST_PROSPECTOR, NpcPose.STAND);

        // ---------------- Hallway (z 31..32)
        b.fill(SAL1 + 1, 0, HALL1 + 1, SAL2 - 1, 0, HALL2 - 1, Blocks.SPRUCE_PLANKS);
        for (int x = 18; x <= 40; x += 5) b.set(x, CEIL, 31, Builder.hangingLantern(Blocks.LANTERN));

        // ---------------- Jail (x 1..14, z 31..40)
        for (int x = 2; x <= 13; x += 4) {
            b.fill(x, 1, 35, x, 4, 40, Blocks.STONE_BRICKS);
            b.connectedLine(x + 1, 1, 35, 3, true, Blocks.IRON_BARS);
            b.connectedLine(x + 1, 2, 35, 3, true, Blocks.IRON_BARS);
            b.connectedLine(x + 1, 3, 35, 3, true, Blocks.IRON_BARS);
            b.set(x + 2, 1, 39, Blocks.HAY_BLOCK);
        }
        b.fill(14, 1, 35, 14, 4, 40, Blocks.STONE_BRICKS);
        b.npc(8, 1, 37, Direction.NORTH, NpcLook.GUEST_BIKER, NpcPose.SIT);
        b.set(3, 1, 32, Blocks.SPRUCE_PLANKS);
        b.set(3, 2, 32, Builder.slab(Blocks.SPRUCE_SLAB, false));
        b.npc(4, 1, 32, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND);

        // ---------------- Dance hall (x 17..40, z 34..46)
        for (int x = SAL1 + 1; x < SAL2; x++) for (int z = HALL2 + 1; z < D - 1; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.OAK_PLANKS);
        Furnish.stage(b, 20, 37, 1, 42, 44, P, CEIL + 1);
        for (int z = 35; z <= 41; z += 2) b.machine(SAL1 + 1, 1, z, GameType.KENO, Direction.EAST, Blocks.SPRUCE_SLAB, P.guests(), 0.4);
        for (int z = 35; z <= 41; z += 2) b.machine(SAL2 - 1, 1, z, GameType.VIDEO_POKER, Direction.WEST, Blocks.SPRUCE_SLAB, P.guests(), 0.4);
        // The race book: only the saloon runs the horses
        for (int x = 24; x <= 32; x += 2) b.machine(x, 1, 35, GameType.HORSE_RACING, Direction.SOUTH, Blocks.SPRUCE_SLAB, P.guests(), 0.5);
        Deco.tv(b, 26, 4, 34, true, Blocks.GREEN_CONCRETE);
        Deco.tv(b, 30, 4, 34, true, Blocks.GREEN_CONCRETE);
        b.set(28, 3, 34, Blocks.HAY_BLOCK);
        Deco.diningSet(b, 23, 1, 38, Blocks.SPRUCE_FENCE, Blocks.WHITE_CARPET, Blocks.SPRUCE_STAIRS, P.guests(), 0.5);
        Deco.diningSet(b, 33, 1, 38, Blocks.SPRUCE_FENCE, Blocks.WHITE_CARPET, Blocks.SPRUCE_STAIRS, P.guests(), 0.5);
        wheel(b, 28, CEIL + 1, 39);

        // ---------------- Corral with outhouses (x 42..57, z 30..47)
        b.fill(STORE1, 0, BACK + 1, W, 0, D, Blocks.COARSE_DIRT);
        b.connectedLine(STORE1 + 1, 1, D, W - STORE1, true, Blocks.SPRUCE_FENCE);
        b.connectedLine(W, 1, BACK + 1, D - BACK, false, Blocks.SPRUCE_FENCE);
        for (int[] c : new int[][]{{45, 35}, {46, 35}, {45, 36}}) b.set(c[0], 1, c[1], Blocks.HAY_BLOCK);
        b.set(48, 1, 40, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LEVEL_CAULDRON, 3));
        for (int x : new int[]{51, 54}) {
            b.walls(x, 1, 43, x + 2, 3, 45, Blocks.SPRUCE_PLANKS.defaultBlockState());
            b.fill(x, 4, 43, x + 2, 4, 45, Blocks.SPRUCE_SLAB);
            b.air(x + 1, 1, 44, x + 1, 2, 44);
            b.set(x + 1, 1, 44, Builder.stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
            b.air(x + 1, 1, 43, x + 1, 2, 43);
            b.door(x + 1, 1, 43, Blocks.SPRUCE_DOOR, Direction.NORTH, false);
            b.set(x + 1, 3, 43, Blocks.LANTERN);
        }
        // Water tower out back of the jail
        for (int[] c : new int[][]{{2, 42}, {6, 42}, {2, 46}, {6, 46}}) b.fill(c[0], 1, c[1], c[0], 7, c[1], Blocks.STRIPPED_SPRUCE_LOG);
        b.fill(2, 8, 42, 6, 8, 46, Blocks.SPRUCE_PLANKS);
        b.walls(2, 9, 42, 6, 12, 46, Blocks.SPRUCE_PLANKS.defaultBlockState());
        b.fill(3, 9, 43, 5, 11, 45, Blocks.WATER);
        b.fill(2, 13, 42, 6, 13, 46, Blocks.SPRUCE_SLAB);

        b.lightFill(1, 2, FRONT + 1, W - 1, CEIL, D - 1, 5, 14);
        b.lightFill(0, 2, 0, W, 4, FRONT - 1, 6, 12);
    }
}
