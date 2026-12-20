package com.casinocraft.world.design;

import com.casinocraft.GameType;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.shop.Shop;
import com.casinocraft.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * The Lucky 7, a run-down neighborhood casino: a cracked parking lot behind a chain-link fence,
 * a half-burned-out sign, stained carpet, boarded windows and only the basics - slots, blackjack,
 * roulette and both kinds of craps - plus a corner store counter selling gas station goods.
 */
final class RundownCasino {
    private RundownCasino() {}

    static final List<NpcLook> REGULARS = List.of(NpcLook.GUEST_HOODIE, NpcLook.GUEST_TANKTOP, NpcLook.GUEST_TRACKSUIT,
            NpcLook.GUEST_BIKER, NpcLook.GUEST_STONER, NpcLook.GUEST_GRANDMA, NpcLook.GUEST_CASUAL, NpcLook.GUEST_LEATHER, NpcLook.GUEST_JERSEY, NpcLook.GUEST_FLANNEL, NpcLook.GUEST_DENIM);

    static final Palette P = new Palette(
            Blocks.RED_WOOL, Blocks.BROWN_WOOL, Blocks.GRAY_WOOL,
            Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.BRICKS, Blocks.SMOOTH_STONE, Blocks.REDSTONE_LAMP,
            Blocks.BROWN_STAINED_GLASS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS,
            Blocks.SPRUCE_SLAB, Blocks.SPRUCE_SLAB,
            Blocks.RED_WOOL, Blocks.SPRUCE_PLANKS, Blocks.IRON_BARS, Blocks.POTTED_DEAD_BUSH,
            REGULARS, NpcLook.DEALER_VEST, NpcLook.CASHIER, NpcLook.BARTENDER, List.of(NpcLook.BUSKER));

    static void build(Builder b, CasinoDesign d) {
        final int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        final int F = 12, CEIL = 7;
        b.air(0, 1, 0, W, H, D);
        b.fill(0, -CasinoDesign.FOUNDATION, 0, W, -1, D, Blocks.COBBLESTONE);

        // ---------------- Parking lot: cracked asphalt, faded lines, a fence and some junk
        for (int x = 0; x <= W; x++)
            for (int z = 0; z < F; z++) {
                int r = b.rnd.nextInt(14);
                Block a = r == 0 ? Blocks.COBBLESTONE : r == 1 ? Blocks.GRAVEL : r == 2 ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE;
                b.set(x, 0, z, a);
            }
        for (int x = 4; x < W - 4; x += 5) for (int z = 5; z <= 9; z++) if (b.rnd.nextInt(4) > 0) b.set(x, 0, z, Blocks.LIGHT_GRAY_CONCRETE);
        for (int z = 0; z < F; z++) {
            b.set(0, 1, z, Blocks.IRON_BARS);
            b.set(W, 1, z, Blocks.IRON_BARS);
            if (b.rnd.nextBoolean()) b.set(0, 2, z, Blocks.IRON_BARS);
            if (b.rnd.nextBoolean()) b.set(W, 2, z, Blocks.IRON_BARS);
        }
        StripBuildings.car(b, 6, 6, Blocks.BROWN_CONCRETE);
        StripBuildings.car(b, 36, 6, Blocks.GRAY_CONCRETE);
        b.set(39, 1, 7, Blocks.AIR); // the one with a missing wheel
        b.set(39, 1, 6, Blocks.COBBLESTONE);
        // Dumpster and trash
        b.fill(44, 1, 1, 47, 2, 2, Blocks.GREEN_TERRACOTTA);
        b.fill(44, 3, 1, 47, 3, 2, Builder.trapdoor(Blocks.IRON_TRAPDOOR, Direction.NORTH, false, false));
        b.set(48, 1, 1, Blocks.COMPOSTER);
        b.set(43, 1, 2, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(2, 1, 2, Blocks.DEAD_BUSH);
        b.set(2, 0, 2, Blocks.COARSE_DIRT);
        b.set(30, 1, 3, Blocks.DEAD_BUSH);
        b.set(30, 0, 3, Blocks.COARSE_DIRT);
        // A tall pole sign with letters out
        // Tall enough to stand above the CASINO sign on the building behind it
        b.fill(20, 1, 2, 20, 16, 2, Blocks.IRON_BARS);
        b.fill(9, 17, 2, 31, 23, 2, Blocks.BLACK_CONCRETE);
        BlockState red = Deco.neon("red").defaultBlockState(), yellow = Deco.neon("yellow").defaultBlockState(), dead = Blocks.BROWN_CONCRETE.defaultBlockState();
        b.centeredText("LUCKY", 20, 22, 1, new BlockState[]{yellow, yellow, dead, yellow, yellow}, 1);
        b.set(12, 16, 2, Builder.hangingLantern(Blocks.LANTERN));
        b.set(28, 16, 2, Builder.hangingLantern(Blocks.LANTERN));
        // Streetlight that still works
        Deco.streetLamp(b, 12, 1, 10, Direction.NORTH, Blocks.IRON_BARS, 5);
        // Who hangs out here
        b.talker(25, 1, 10, Direction.SOUTH, NpcLook.BEGGAR, NpcPose.SIT, "beggar");
        b.talker(31, 1, 9, Direction.WEST, NpcLook.GUEST_HOODIE, NpcPose.SMOKE, "local");
        b.walker(16, 1, 5, NpcLook.GUEST_TANKTOP, "local", 5);

        // ---------------- Shell: patched brick, boarded windows, a flat tar roof
        for (int x = 0; x <= W; x++)
            for (int y = 1; y <= CEIL; y++)
                for (int z = F; z <= D; z++) {
                    boolean shellBlock = x == 0 || x == W || z == F || z == D;
                    if (!shellBlock) continue;
                    int r = b.rnd.nextInt(10);
                    b.set(x, y, z, r < 2 ? Blocks.CRACKED_STONE_BRICKS : r < 3 ? Blocks.MOSSY_STONE_BRICKS : r < 4 ? Blocks.STONE_BRICKS : Blocks.BRICKS);
                }
        b.fill(0, CEIL, F, W, CEIL, D, Blocks.BLACK_CONCRETE);
        b.walls(0, CEIL + 1, F, W, CEIL + 1, D, Blocks.STONE_BRICKS.defaultBlockState());
        for (int x = 4; x < W; x += 6) {
            if (x >= 21 && x <= 29) continue;
            b.fill(x, 2, F, x + 2, 4, F, Blocks.BROWN_STAINED_GLASS);
            for (int i = 0; i < 3; i++) if (b.rnd.nextBoolean()) b.set(x + i, 3, F - 1, Builder.trapdoor(Blocks.SPRUCE_TRAPDOOR, Direction.NORTH, false, true));
        }
        // Roof junk: AC units, a satellite dish, puddles of gravel
        for (int x : new int[]{8, 20, 36}) {
            b.fill(x, CEIL + 1, F + 8, x + 2, CEIL + 2, F + 9, Blocks.IRON_BLOCK);
            b.set(x + 1, CEIL + 3, F + 8, Blocks.IRON_TRAPDOOR);
        }
        b.set(44, CEIL + 1, D - 4, Blocks.IRON_BARS);
        b.set(44, CEIL + 2, D - 4, Blocks.LIGHTNING_ROD);
        b.set(44, CEIL + 3, D - 4, Builder.slab(Blocks.SMOOTH_STONE_SLAB, false));
        // The sign over the door
        b.fill(14, CEIL + 1, F, 37, CEIL + 7, F, Blocks.BLACK_CONCRETE);
        b.centeredText("CASINO", 25, CEIL + 6, F - 1, new BlockState[]{red, red, red, dead, red, red}, 1);
        // Entrance: a framed pair of doors
        b.air(24, 1, F, 27, 3, F);
        b.fill(23, 1, F, 23, 4, F, Blocks.STONE_BRICKS);
        b.fill(28, 1, F, 28, 4, F, Blocks.STONE_BRICKS);
        b.fill(24, 4, F, 27, 4, F, Blocks.STONE_BRICKS);
        b.doubleDoor(25, 1, F, Blocks.DARK_OAK_DOOR, Direction.NORTH, Blocks.STONE_BRICKS);
        b.set(24, 5, F - 1, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, false));

        // ---------------- Interior: stained carpet, buzzing lamps
        for (int x = 1; x < W; x++)
            for (int z = F + 1; z < D; z++) {
                int r = b.rnd.nextInt(9);
                b.set(x, 0, z, r == 0 ? Blocks.BROWN_WOOL : r == 1 ? Blocks.GRAY_WOOL : (x + z) % 5 == 0 ? Blocks.ORANGE_WOOL : Blocks.RED_WOOL);
            }
        for (int x = 4; x < W; x += 6)
            for (int z = F + 4; z < D; z += 6)
                b.set(x, CEIL, z, b.rnd.nextInt(5) == 0 ? Blocks.REDSTONE_LAMP.defaultBlockState() : Blocks.REDSTONE_LAMP.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true));
        for (int[] c : new int[][]{{1, F + 1}, {W - 1, F + 1}, {1, D - 1}, {W - 1, D - 1}, {12, F + 1}, {38, D - 1}})
            b.set(c[0], CEIL - 1, c[1], Blocks.COBWEB);

        // Corner store counter: same stock as a gas station
        b.fill(2, 1, F + 4, 9, 1, F + 4, Blocks.SPRUCE_PLANKS);
        b.fill(2, 2, F + 4, 9, 2, F + 4, Builder.slab(Blocks.SMOOTH_STONE_SLAB, false));
        b.set(3, 3, F + 4, Blocks.LANTERN);
        b.shopkeeper(5, 1, F + 3, Direction.SOUTH, NpcLook.GAS_CLERK, Shop.GAS_STATION);
        for (int x = 2; x <= 9; x++) {
            b.set(x, 1, F + 1, Builder.facing(Blocks.BARREL, Direction.UP));
            b.set(x, 2, F + 1, (x % 2 == 0) ? Blocks.DECORATED_POT : Blocks.FLOWER_POT);
        }
        b.set(10, 1, F + 1, Blocks.IRON_BLOCK);
        b.set(10, 2, F + 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        b.set(10, 3, F + 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        Deco.atm(b, 12, 1, F + 1, Direction.SOUTH);

        // Cashier window behind bulletproof bars
        Furnish.cashierCage(b, 40, 48, 1, F + 4, Direction.SOUTH, P);
        b.fill(39, 1, F + 1, 39, 4, F + 4, Blocks.STONE_BRICKS);
        b.fill(49, 1, F + 1, 49, 4, F + 4, Blocks.STONE_BRICKS);
        b.npc(37, 1, F + 6, Direction.EAST, NpcLook.BOUNCER, NpcPose.STAND);

        // Slots along the walls and in two rows
        for (int z = F + 7; z <= D - 9; z += 2) {
            b.machine(1, 1, z, GameType.SLOTS, Direction.EAST, Blocks.SPRUCE_SLAB, REGULARS, 0.45);
            b.machine(W - 1, 1, z, GameType.SLOTS, Direction.WEST, Blocks.SPRUCE_SLAB, REGULARS, 0.45);
        }
        for (int z = F + 9; z <= D - 11; z += 2) {
            b.machine(7, 1, z, GameType.SLOTS, Direction.WEST, Blocks.SPRUCE_SLAB, REGULARS, 0.35);
            b.machine(8, 1, z, GameType.SLOTS, Direction.EAST, Blocks.SPRUCE_SLAB, REGULARS, 0.35);
            b.machine(43, 1, z, GameType.SLOTS, Direction.WEST, Blocks.SPRUCE_SLAB, REGULARS, 0.35);
            b.machine(44, 1, z, GameType.SLOTS, Direction.EAST, Blocks.SPRUCE_SLAB, REGULARS, 0.35);
        }
        // The pit: blackjack, roulette and craps
        b.tableGame(15, 1, F + 10, GameType.BLACKJACK, Direction.SOUTH, P.dealer(), REGULARS, 0.7);
        b.tableGame(21, 1, F + 10, GameType.BLACKJACK, Direction.SOUTH, P.dealer(), REGULARS, 0.6);
        b.tableGame(29, 1, F + 10, GameType.ROULETTE, Direction.SOUTH, P.dealer(), REGULARS, 0.7);
        b.tableGame(35, 1, F + 10, GameType.BLACKJACK, Direction.SOUTH, P.dealer(), REGULARS, 0.6);
        b.tableGame(17, 1, F + 17, GameType.CRAPS, Direction.SOUTH, P.dealer(), REGULARS, 0.8);
        b.tableGame(25, 1, F + 17, GameType.CRAPLESS_CRAPS, Direction.SOUTH, P.dealer(), REGULARS, 0.6);
        b.tableGame(33, 1, F + 17, GameType.ROULETTE, Direction.SOUTH, P.dealer(), REGULARS, 0.6);
        Furnish.mingle(b, P, 1, new int[][]{{18, F + 13}, {25, F + 13}, {32, F + 13}, {21, F + 20}, {29, F + 20}, {14, F + 21}, {37, F + 14}}, 0.5);
        b.walker(25, 1, F + 23, NpcLook.GUEST_TRACKSUIT, "gambler", 4);
        b.talker(12, 1, F + 13, Direction.EAST, NpcLook.GUEST_GRANDMA, NpcPose.STAND, "gambler");

        // ---------------- Back: a dive bar, a pool table, the restroom
        int BAR = D - 7;
        b.fill(1, 1, BAR, 11, CEIL - 1, BAR, Blocks.STONE_BRICKS);
        b.fill(11, 1, BAR, 11, CEIL - 1, D - 1, Blocks.STONE_BRICKS);
        b.air(5, 1, BAR, 6, 3, BAR);
        Deco.restroom(b, 1, BAR + 1, 10, D - 1, 1, CEIL - 1, Blocks.WHITE_CONCRETE, Blocks.GRAY_CONCRETE);
        b.set(9, 1, BAR + 1, Blocks.COBWEB);
        for (int x = 18; x <= 32; x++) {
            b.set(x, 1, D - 3, Blocks.SPRUCE_PLANKS);
            b.set(x, 2, D - 3, Builder.slab(Blocks.SPRUCE_SLAB, false));
            b.set(x, 1, D - 1, Builder.facing(Blocks.BARREL, Direction.NORTH));
            if (x % 3 == 0) b.set(x, 2, D - 1, Blocks.BREWING_STAND);
            if (x % 2 == 0) {
                b.set(x, 1, D - 4, Builder.slab(Blocks.SPRUCE_SLAB, false));
                if (b.rnd.nextInt(3) > 0) b.npc(x, 1, D - 4, Direction.SOUTH, b.pick(REGULARS), b.rnd.nextBoolean() ? NpcPose.DRINK : NpcPose.SIT);
            }
        }
        b.shopkeeper(25, 1, D - 2, Direction.NORTH, NpcLook.BARTENDER, Shop.BAR);
        Deco.tv(b, 25, 4, D - 1, true, Blocks.GREEN_CONCRETE);
        Deco.poolTable(b, 38, 1, D - 5, true);
        b.npc(37, 1, D - 3, Direction.EAST, b.pick(REGULARS), NpcPose.STAND);
        b.npc(42, 1, D - 4, Direction.WEST, NpcLook.GUEST_BIKER, NpcPose.SMOKE);
        b.set(W - 1, 1, D - 1, Blocks.JUKEBOX);
        b.set(W - 1, 1, D - 2, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(W - 1, 2, D - 2, Blocks.POTTED_DEAD_BUSH);

        // Bright enough inside and out that nothing spawns
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 5, 13);
        b.lightFill(1, 2, 0, W - 1, 5, F - 1, 6, 12);
    }
}
