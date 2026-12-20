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
 * The Oasis, a resort hotel-casino: a casino podium (lobby with the front desk, buffet, cashier
 * hall, a big gaming floor, the high-limit room, a lounge and a bar) under a tower of suites with
 * an elevator, Jose's penthouse on top and a pool deck on the roof. Every game but the two race
 * books, which belong to the saloon and the grand.
 */
final class HotelCasino {
    private HotelCasino() {}

    static final Palette P = new Palette(
            Blocks.CYAN_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.BLUE_WOOL,
            Blocks.WHITE_CONCRETE, Blocks.QUARTZ_PILLAR, Blocks.CYAN_TERRACOTTA, Blocks.SMOOTH_QUARTZ, Blocks.SEA_LANTERN,
            Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.BIRCH_PLANKS, Blocks.BIRCH_STAIRS,
            Blocks.SMOOTH_QUARTZ_SLAB, Blocks.BIRCH_SLAB,
            Blocks.CYAN_WOOL, Blocks.BIRCH_PLANKS, Blocks.IRON_BARS, Blocks.POTTED_AZALEA,
            List.of(NpcLook.GUEST_HAWAIIAN, NpcLook.GUEST_SUNHAT, NpcLook.GUEST_ROBE, NpcLook.GUEST_SUIT_NAVY, NpcLook.GUEST_BLUE_DRESS,
                    NpcLook.GUEST_TOURIST, NpcLook.GUEST_CASUAL, NpcLook.GUEST_GOLD_DRESS, NpcLook.GUEST_BACHELORETTE, NpcLook.GUEST_TRUNKS,
                    NpcLook.GUEST_HIGH_ROLLER, NpcLook.GUEST_TUXEDO, NpcLook.GUEST_SUNDRESS, NpcLook.GUEST_BLAZER, NpcLook.GUEST_PURPLE_DRESS, NpcLook.GUEST_POLO),
            NpcLook.DEALER_VEST, NpcLook.CASHIER, NpcLook.MIXOLOGIST,
            List.of(NpcLook.SINGER, NpcLook.PIANIST, NpcLook.SAXOPHONIST));

    static void build(Builder b, CasinoDesign d) {
        final int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        final int F = 8, CEIL = 12, ROW = 21, BACK = 48;
        final int TX1 = 20, TX2 = 51, TZ1 = 40, ROOF = 36; // tower walls, roof
        final int EX = 22, EZ = 54;                          // elevator shaft
        b.air(0, 1, 0, W, H, D);
        b.fill(0, -CasinoDesign.FOUNDATION, 0, W, -1, D, Blocks.STONE_BRICKS);
        b.fill(0, 0, 0, W, 0, D, Blocks.SMOOTH_QUARTZ);

        // ---------------- Drive and porte-cochere
        for (int x = 0; x <= W; x++) for (int z = 0; z < F; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.CUT_SANDSTONE);
        b.fill(30, 0, 0, 41, 0, F - 1, Blocks.CYAN_TERRACOTTA);
        Deco.fountain(b, 10, 0, 1, Blocks.SMOOTH_QUARTZ, Blocks.PRISMARINE_BRICKS);
        Deco.fountain(b, 57, 0, 1, Blocks.SMOOTH_QUARTZ, Blocks.PRISMARINE_BRICKS);
        for (int x = 4; x <= W - 4; x += 5) if (x < 26 || x > 45) Deco.palm(b, x, 1, 7, 6 + (x % 3));
        for (int x : new int[]{28, 43}) b.fill(x, 1, 1, x, 6, 1, Blocks.QUARTZ_PILLAR);
        b.fill(27, 7, 0, 44, 7, F - 1, Blocks.WHITE_CONCRETE);
        b.fill(27, 7, 0, 44, 7, 0, Deco.neon("cyan"));
        for (int x = 29; x <= 42; x += 3) b.set(x, 6, 4, Builder.hangingLantern(Blocks.LANTERN));
        StripBuildings.car(b, 31, 2, Blocks.WHITE_CONCRETE);
        StripBuildings.car(b, 37, 4, Blocks.YELLOW_CONCRETE);
        b.npc(29, 1, 6, Direction.NORTH, NpcLook.VALET, NpcPose.WAVE);
        b.npc(42, 1, 6, Direction.NORTH, NpcLook.BELLHOP, NpcPose.STAND);
        b.set(43, 1, 6, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(43, 2, 6, Blocks.BROWN_WOOL);
        b.walker(20, 1, 4, NpcLook.GUEST_TOURIST, "tourist", 5);
        b.walker(52, 1, 4, NpcLook.GUEST_HAWAIIAN, "tourist", 5);

        // ---------------- Podium shell
        BlockState wall = Blocks.WHITE_CONCRETE.defaultBlockState();
        b.walls(0, 1, F, W, CEIL, D, wall);
        b.walls(0, 1, F, W, 1, D, Blocks.CYAN_TERRACOTTA.defaultBlockState());
        b.walls(0, CEIL - 2, F, W, CEIL - 2, D, Blocks.CYAN_TERRACOTTA.defaultBlockState());
        for (int x = 2; x < W - 1; x++) if (x % 5 != 0 && (x < 30 || x > 41)) b.fill(x, 3, F, x, 8, F, Blocks.LIGHT_BLUE_STAINED_GLASS);
        for (int z = F + 2; z < D - 1; z++) if (z % 5 != 0) {
            b.fill(0, 3, z, 0, 8, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
            b.fill(W, 3, z, W, 8, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        b.air(31, 1, F, 40, 6, F);
        for (int x = 31; x <= 40; x += 3) b.fill(x, 1, F, x, 6, F, Blocks.QUARTZ_PILLAR);
        b.fill(31, 7, F, 40, 7, F, ModBlocks.GILDED_BLOCK);
        b.fill(1, CEIL, F + 1, W - 1, CEIL, D - 1, Blocks.SMOOTH_QUARTZ);
        // Podium roof terrace with a glass rail and a sign board
        b.walls(0, CEIL + 1, F, W, CEIL + 1, D, Blocks.WHITE_CONCRETE.defaultBlockState());
        for (int x = 0; x <= W; x++) {
            b.set(x, CEIL + 2, F, Blocks.GLASS_PANE);
            b.set(x, CEIL + 2, D, Blocks.GLASS_PANE);
        }
        for (int z = F; z <= D; z++) {
            b.set(0, CEIL + 2, z, Blocks.GLASS_PANE);
            b.set(W, CEIL + 2, z, Blocks.GLASS_PANE);
        }
        b.fill(8, CEIL + 2, F, 63, CEIL + 8, F, Blocks.BLACK_CONCRETE);
        b.centeredText("HOTEL & CASINO", W / 2, CEIL + 7, F - 1, StripBuildings.inks("cyan", "white"), 1);
        for (int x = 8; x <= 63; x++) b.set(x, CEIL + 9, F, x % 2 == 0 ? Deco.neon("cyan") : Blocks.WHITE_CONCRETE);
        for (int x = 4; x < W; x += 9) for (int z = F + 4; z < TZ1 - 2; z += 9) {
            b.set(x, CEIL + 1, z, Blocks.BIRCH_STAIRS);
            Deco.bigPlant(b, x + 2, CEIL + 1, z, Blocks.DECORATED_POT);
        }

        // ---------------- Interior walls
        BlockState inner = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        b.fill(1, 1, ROW, W - 1, CEIL - 1, ROW, inner);
        b.fill(23, 1, F + 1, 23, CEIL - 1, ROW, inner);
        b.fill(48, 1, F + 1, 48, CEIL - 1, ROW, inner);
        b.fill(1, 1, BACK, W - 1, CEIL - 1, BACK, inner);
        b.fill(20, 1, BACK, 20, CEIL - 1, D - 1, inner);
        b.fill(51, 1, BACK, 51, CEIL - 1, D - 1, inner);
        b.fill(52, 1, 61, W - 1, CEIL - 1, 61, inner);
        b.fill(61, 1, 61, 61, CEIL - 1, D - 1, inner);
        b.air(30, 1, ROW, 41, 7, ROW);
        b.fill(30, 8, ROW, 41, 8, ROW, ModBlocks.GILDED_BLOCK);
        b.air(23, 1, 13, 23, 4, 17);
        b.air(48, 1, 13, 48, 4, 17);
        b.air(8, 1, ROW, 14, 5, ROW);
        b.air(57, 1, ROW, 63, 5, ROW);
        b.air(30, 1, BACK, 41, 6, BACK);
        b.air(58, 1, BACK, 63, 5, BACK);
        b.air(55, 1, 61, 56, 3, 61);
        b.air(65, 1, 61, 66, 3, 61);

        // ---------------- Lobby with the front desk (x 24..47)
        for (int x = 24; x <= 47; x++) for (int z = F + 1; z < ROW; z++)
            b.set(x, 0, z, (x / 2 + z / 2) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE);
        b.fill(32, 0, F, 39, 0, ROW, Blocks.CYAN_WOOL);
        b.fill(29, 1, 17, 42, 1, 17, Blocks.BIRCH_PLANKS);
        b.fill(29, 2, 17, 42, 2, 17, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.air(35, 1, 17, 36, 2, 17);
        b.fill(29, 3, 20, 42, 6, 20, Blocks.BIRCH_PLANKS);
        b.centeredText("OASIS", 35, 7, 19, new BlockState[]{ModBlocks.GILDED_BLOCK.defaultBlockState()}, 1);
        b.shopkeeper(31, 1, 18, Direction.NORTH, NpcLook.CONCIERGE, Shop.CONCIERGE);
        b.talker(40, 1, 18, Direction.NORTH, NpcLook.CONCIERGE, NpcPose.STAND, "staff");
        b.npc(44, 1, 16, Direction.WEST, NpcLook.BELLHOP, NpcPose.STAND);
        b.set(45, 1, 16, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(45, 2, 16, Blocks.BLUE_WOOL);
        Deco.sofaWithGuests(b, 25, 1, 11, Direction.EAST, 4, Blocks.BIRCH_STAIRS, Blocks.BIRCH_TRAPDOOR, P.guests(), 0.5);
        Deco.sofaWithGuests(b, 46, 1, 14, Direction.WEST, 4, Blocks.BIRCH_STAIRS, Blocks.BIRCH_TRAPDOOR, P.guests(), 0.5);
        Deco.table(b, 27, 1, 13, Blocks.BIRCH_FENCE, Blocks.WHITE_CARPET);
        Deco.table(b, 44, 1, 12, Blocks.BIRCH_FENCE, Blocks.WHITE_CARPET);
        for (int[] c : new int[][]{{24, F + 1}, {47, F + 1}, {24, ROW - 1}, {47, ROW - 1}}) Deco.bigPlant(b, c[0], 1, c[1], Blocks.DECORATED_POT);
        Furnish.chandelier(b, 30, CEIL, 13, ModBlocks.GILDED_BLOCK);
        Furnish.chandelier(b, 41, CEIL, 13, ModBlocks.GILDED_BLOCK);
        Deco.picture(b, 28, 6, F + 1, true, ModBlocks.GILDED_BLOCK, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA);
        Deco.picture(b, 43, 6, F + 1, true, ModBlocks.GILDED_BLOCK, Blocks.CYAN_GLAZED_TERRACOTTA);

        // ---------------- Buffet (x 1..22)
        for (int x = 1; x <= 22; x++) for (int z = F + 1; z < ROW; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.BIRCH_PLANKS : Blocks.STRIPPED_BIRCH_WOOD);
        b.fill(2, 1, F + 2, 14, 1, F + 2, Blocks.WHITE_CONCRETE);
        b.fill(2, 2, F + 2, 14, 2, F + 2, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        for (int x = 3; x <= 13; x += 2) b.set(x, 3, F + 2, x % 4 == 1 ? Blocks.CAKE : Blocks.LANTERN);
        b.set(2, 1, F + 1, Blocks.SMOKER);
        b.set(14, 1, F + 1, Blocks.FURNACE);
        b.shopkeeper(8, 1, F + 1, Direction.SOUTH, NpcLook.CHEF, Shop.FOOD);
        b.npc(5, 1, F + 1, Direction.SOUTH, NpcLook.CHEF, NpcPose.STAND);
        for (int x = 4; x <= 18; x += 7) for (int z : new int[]{14, 18}) Deco.diningSet(b, x, 1, z, Blocks.BIRCH_FENCE, Blocks.WHITE_CARPET, Blocks.BIRCH_STAIRS, P.guests(), 0.5);
        Deco.vending(b, 22, 1, F + 1, Direction.WEST, Blocks.CYAN_CONCRETE);
        b.talker(20, 1, 12, Direction.WEST, NpcLook.WAITER, NpcPose.STAND, "staff");

        // ---------------- Cashier hall and gift shop (x 49..70)
        for (int x = 49; x < W; x++) for (int z = F + 1; z < ROW; z++) b.set(x, 0, z, (x / 2 + z / 2) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE);
        Furnish.cashierCage(b, 52, 67, 1, F + 3, Direction.SOUTH, P);
        b.fill(51, 1, F + 1, 51, 4, F + 3, Blocks.WHITE_CONCRETE);
        b.fill(68, 1, F + 1, 68, 4, F + 3, Blocks.WHITE_CONCRETE);
        Deco.rope(b, 53, 1, F + 6, 13, true);
        for (int z = 15; z <= 19; z += 2) Deco.atm(b, W - 1, 1, z, Direction.WEST);
        b.fill(50, 1, 18, 55, 1, 18, Blocks.BIRCH_PLANKS); // waist-high, so the clerk shows over it
        b.shopkeeper(52, 1, 19, Direction.NORTH, NpcLook.GIFT_CLERK, Shop.GIFT_SHOP);
        b.set(49, 1, 20, Blocks.BOOKSHELF);
        b.set(50, 1, 20, Blocks.BOOKSHELF);
        b.npc(60, 1, 17, Direction.NORTH, NpcLook.SECURITY, NpcPose.STAND);

        // ---------------- Gaming floor (z 22..47)
        for (int x = 1; x < W; x++) for (int z = ROW + 1; z < BACK; z++) {
            boolean wave = Math.floorMod(x + (int) (2 * Math.sin(z * 0.6)), 6) == 0;
            boolean border = x == 1 || x == W - 1 || z == ROW + 1 || z == BACK - 1;
            b.set(x, 0, z, border ? Blocks.BLUE_WOOL : wave ? Blocks.LIGHT_BLUE_WOOL : Blocks.CYAN_WOOL);
        }
        b.fill(31, 0, ROW + 1, 40, 0, BACK - 1, Blocks.BLUE_WOOL);
        Furnish.ceilingLights(b, 3, ROW + 3, W - 3, BACK - 2, CEIL, 4, Blocks.SEA_LANTERN);
        for (int x : new int[]{13, 25, 46, 58}) for (int z : new int[]{28, 41}) Furnish.chandelier(b, x, CEIL, z, ModBlocks.GILDED_BLOCK);
        for (int z = ROW + 2; z <= BACK - 2; z += 2) b.machine(1, 1, z, GameType.SLOTS, Direction.EAST, Blocks.BIRCH_SLAB, P.guests(), 0.4);
        for (int z = ROW + 4; z <= BACK - 4; z += 2) {
            b.machine(7, 1, z, GameType.SLOTS, Direction.WEST, Blocks.BIRCH_SLAB, P.guests(), 0.35);
            b.machine(8, 1, z, GameType.SLOTS, Direction.EAST, Blocks.BIRCH_SLAB, P.guests(), 0.35);
            b.machine(63, 1, z, GameType.SLOTS, Direction.WEST, Blocks.BIRCH_SLAB, P.guests(), 0.35);
            b.machine(64, 1, z, GameType.SLOTS, Direction.EAST, Blocks.BIRCH_SLAB, P.guests(), 0.35);
        }
        for (int z = ROW + 2; z <= 35; z += 2) b.machine(W - 1, 1, z, GameType.VIDEO_POKER, Direction.WEST, Blocks.BIRCH_SLAB, P.guests(), 0.4);
        for (int z = 37; z <= BACK - 2; z += 2) b.machine(W - 1, 1, z, GameType.KENO, Direction.WEST, Blocks.BIRCH_SLAB, P.guests(), 0.4);
        GameType[][] rows = {
                {GameType.BLACKJACK, GameType.BLACKJACK, GameType.THREE_CARD_POKER, GameType.BACCARAT, GameType.BLACKJACK, GameType.BLACKJACK},
                {GameType.ROULETTE, GameType.CRAPS, GameType.CRAPLESS_CRAPS, GameType.CRAPS, GameType.ROULETTE, GameType.BACCARAT},
                {GameType.THREE_CARD_POKER, GameType.BLACKJACK, GameType.ROULETTE, GameType.BLACKJACK, GameType.THREE_CARD_POKER, GameType.BLACKJACK},
        };
        int[] cols = {15, 20, 25, 46, 51, 56};
        int[] rowZ = {27, 34, 41};
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < cols.length; c++)
                b.tableGame(cols[c], 1, rowZ[r], rows[r][c], Direction.SOUTH, P.dealer(), P.guests(), 0.7);
        Furnish.bigSix(b, 33, 1, 36, Direction.NORTH, P);
        Furnish.bigSix(b, 38, 1, 36, Direction.NORTH, P);
        // A round center bar between the wheels and the lobby arch
        for (int x = 32; x <= 39; x++) {
            b.set(x, 1, 29, Blocks.BIRCH_PLANKS);
            b.set(x, 2, 29, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }
        b.shopkeeper(35, 1, 30, Direction.NORTH, NpcLook.BARTENDER, Shop.BAR);
        for (int x = 33; x <= 38; x += 2) {
            b.set(x, 1, 28, Builder.slab(Blocks.BIRCH_SLAB, false));
            if (b.rnd.nextBoolean()) b.npc(x, 1, 28, Direction.SOUTH, b.pick(P.guests()), NpcPose.SIT);
        }
        int[][] spots = new int[24][];
        int i = 0;
        for (int x = 14; x <= 57 && i < 24; x += 4) spots[i++] = new int[]{x, 31};
        for (int x = 14; x <= 57 && i < 24; x += 4) spots[i++] = new int[]{x, 38};
        while (i < 24) spots[i++] = new int[]{30 + (i % 3) * 5, 44};
        Furnish.mingle(b, P, 1, spots, 0.45);
        // Art and a gold band on the long walls so they are not bare
        Block[] arts = {Blocks.CYAN_GLAZED_TERRACOTTA, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA, Blocks.MAGENTA_GLAZED_TERRACOTTA};
        int k = 0;
        for (int x : new int[]{4, 19, 26, 45, 52, 67}) Deco.picture(b, x, 9, ROW, true, ModBlocks.GILDED_BLOCK, arts[k++ % 3]);
        for (int x : new int[]{4, 16, 25, 46, 54, 67}) Deco.picture(b, x, 9, BACK, true, ModBlocks.GILDED_BLOCK, arts[k++ % 3]);
        for (int x = 1; x < W; x++) {
            boolean rowOpen = (x >= 30 && x <= 41);
            if (!rowOpen) b.set(x, 6, ROW, Blocks.CUT_SANDSTONE);
            if (!(x >= 30 && x <= 41)) b.set(x, 7, BACK, Blocks.CUT_SANDSTONE);
        }
        b.walker(35, 1, 24, NpcLook.GUEST_TOURIST, "tourist", 4);
        b.walker(28, 1, 45, NpcLook.GUEST_HIGH_ROLLER, "gambler", 4);
        b.npc(43, 1, 24, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND);

        // ---------------- High-limit room (x 1..19, z 49..68)
        Deco.rug(b, 1, BACK + 1, 19, D - 1, 0, Blocks.PURPLE_WOOL, Blocks.BLACK_WOOL);
        List<NpcLook> rollers = List.of(NpcLook.GUEST_HIGH_ROLLER, NpcLook.GUEST_TUXEDO, NpcLook.GUEST_GOLD_DRESS, NpcLook.GUEST_GREEN_GOWN);
        b.highLimit = true;
        b.machine(1, 1, 51, GameType.SLOTS, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(1, 1, 53, GameType.SLOTS, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(1, 1, 55, GameType.SLOTS, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(1, 1, 57, GameType.VIDEO_POKER, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(1, 1, 59, GameType.VIDEO_POKER, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.3);
        b.machine(1, 1, 61, GameType.KENO, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.3);
        b.tableGame(6, 1, 53, GameType.BLACKJACK, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.8);
        b.tableGame(10, 1, 53, GameType.BACCARAT, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.8);
        b.tableGame(14, 1, 53, GameType.THREE_CARD_POKER, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.7);
        b.tableGame(6, 1, 59, GameType.ROULETTE, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.8);
        b.tableGame(10, 1, 59, GameType.CRAPS, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.8);
        b.tableGame(14, 1, 59, GameType.CRAPLESS_CRAPS, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.6);
        Furnish.bigSix(b, 19, 1, 64, Direction.WEST, P);
        b.highLimit = false;
        Deco.sofaWithGuests(b, 3, 1, D - 1, Direction.NORTH, 4, Blocks.BLACKSTONE_STAIRS, Blocks.DARK_OAK_TRAPDOOR, rollers, 0.5);
        Deco.sofaWithGuests(b, 10, 1, D - 1, Direction.NORTH, 4, Blocks.BLACKSTONE_STAIRS, Blocks.DARK_OAK_TRAPDOOR, rollers, 0.5);
        b.set(16, 1, D - 1, Blocks.DARK_OAK_PLANKS);
        b.set(16, 2, D - 1, Blocks.BREWING_STAND);
        Furnish.chandelier(b, 10, CEIL, 56, ModBlocks.GILDED_BLOCK);
        Furnish.chandelier(b, 10, CEIL, 64, ModBlocks.GILDED_BLOCK);
        for (int z : new int[]{52, 58}) Deco.picture(b, 20, 6, z, false, ModBlocks.GILDED_BLOCK, Blocks.PURPLE_GLAZED_TERRACOTTA);
        for (int x : new int[]{5, 14}) Deco.picture(b, x, 6, D - 1, true, ModBlocks.GILDED_BLOCK, Blocks.BLACK_GLAZED_TERRACOTTA);
        for (int z = BACK + 1; z < D; z++) b.set(20, 9, z, ModBlocks.GILDED_BLOCK);
        Deco.highLimitGate(b, 8, 1, BACK, 4, true, Direction.SOUTH);
        b.fill(8, 5, BACK, 11, 5, BACK, ModBlocks.GILDED_BLOCK);
        b.storeSign(12, 8, BACK - 1, Direction.NORTH, 6, "HIGH LIMIT", 0xE8B730, "150,000+ credits to enter", 0xFFFFFF);
        b.talker(7, 1, BACK - 1, Direction.NORTH, NpcLook.CONCIERGE, NpcPose.STAND, "high_limit_host");
        b.npc(12, 1, BACK - 1, Direction.NORTH, NpcLook.SECURITY, NpcPose.STAND);

        // ---------------- Elevator lobby and lounge (x 21..50, z 49..68)
        for (int x = 21; x <= 50; x++) for (int z = BACK + 1; z < D; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE);
        b.fill(31, 0, BACK, 40, 0, 58, Blocks.BLUE_WOOL);
        Hotels.elevator(b, EX, 0, EZ);
        b.fill(EX - 1, 1, EZ - 1, EX - 1, 4, EZ + 1, Blocks.IRON_BLOCK);
        b.set(EX, 4, EZ - 1, Blocks.IRON_BLOCK);
        b.set(EX, 4, EZ + 1, Blocks.IRON_BLOCK);
        b.set(EX, 3, EZ - 1, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true));
        b.talker(EX + 2, 1, EZ + 2, Direction.WEST, NpcLook.BELLHOP, NpcPose.STAND, "staff");
        // Lounge with a stage at the back
        Furnish.stage(b, 28, 43, 1, 65, 67, P, CEIL);
        for (int x = 27; x <= 44; x += 6) Deco.sofaWithGuests(b, x, 1, 61, Direction.SOUTH, 3, Blocks.BIRCH_STAIRS, Blocks.BIRCH_TRAPDOOR, P.guests(), 0.6);
        Deco.diningSet(b, 46, 1, 52, Blocks.BIRCH_FENCE, Blocks.CYAN_CARPET, Blocks.BIRCH_STAIRS, P.guests(), 0.5);
        Deco.diningSet(b, 46, 1, 58, Blocks.BIRCH_FENCE, Blocks.CYAN_CARPET, Blocks.BIRCH_STAIRS, P.guests(), 0.5);
        for (int[] c : new int[][]{{21, BACK + 1}, {50, BACK + 1}, {21, D - 1}, {50, D - 1}}) Deco.bigPlant(b, c[0], 1, c[1], Blocks.DECORATED_POT);
        Furnish.chandelier(b, 35, CEIL, 55, ModBlocks.GILDED_BLOCK);

        // ---------------- Bar (x 52..70, z 49..60)
        Deco.rug(b, 52, BACK + 1, W - 1, 60, 0, Blocks.BROWN_WOOL, Blocks.BLACK_WOOL);
        Furnish.bar(b, 54, 66, 1, 57, Direction.NORTH, P, Shop.BAR);
        Deco.poolTable(b, 54, 1, 51, true);
        b.set(W - 1, 1, BACK + 1, Blocks.JUKEBOX);
        Deco.tv(b, 67, 5, BACK, true, Blocks.LIGHT_BLUE_CONCRETE);
        Deco.sofaWithGuests(b, 65, 1, 52, Direction.WEST, 3, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_TRAPDOOR, P.guests(), 0.5);
        // Restrooms
        Deco.restroom(b, 52, 62, 60, D - 1, 1, CEIL - 1, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        Deco.restroom(b, 62, 62, W - 1, D - 1, 1, CEIL - 1, Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE);

        // ---------------- Tower: suites on three floors, Jose's penthouse, pool deck
        b.walls(TX1, CEIL + 1, TZ1, TX2, ROOF, D, wall);
        for (int y = CEIL + 2; y < ROOF; y++) {
            boolean band = (y - CEIL) % 6 != 0 && (y - CEIL) % 6 != 1;
            if (!band) continue;
            for (int x = TX1 + 1; x < TX2; x++) if (x % 4 != 0) {
                b.set(x, y, TZ1, Blocks.LIGHT_BLUE_STAINED_GLASS);
                b.set(x, y, D, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
            for (int z = TZ1 + 1; z < D; z++) if (z % 4 != 0) {
                b.set(TX1, y, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
                b.set(TX2, y, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
        }
        for (int y = CEIL + 6; y <= ROOF; y += 6) b.fill(TX1 + 1, y, TZ1 + 1, TX2 - 1, y, D - 1, Blocks.WHITE_CONCRETE);
        Block[] beds = {Blocks.CYAN_BED, Blocks.WHITE_BED, Blocks.LIGHT_BLUE_BED, Blocks.BLUE_BED};
        Block[] carpets = {Blocks.LIGHT_BLUE_WOOL, Blocks.WHITE_WOOL, Blocks.CYAN_WOOL, Blocks.LIGHT_GRAY_WOOL};
        for (int f = 0; f < 3; f++) {
            int y = CEIL + f * 6, top = y + 6;
            b.fill(TX1 + 1, y + 1, 52, TX2 - 1, top - 1, 52, Blocks.SMOOTH_QUARTZ);
            b.fill(TX1 + 1, y + 1, 56, TX2 - 1, top - 1, 56, Blocks.SMOOTH_QUARTZ);
            b.fill(35, y + 1, TZ1 + 1, 35, top - 1, 51, Blocks.SMOOTH_QUARTZ);
            b.fill(35, y + 1, 57, 35, top - 1, D - 1, Blocks.SMOOTH_QUARTZ);
            for (int x = TX1 + 1; x < TX2; x++) for (int z = 53; z <= 55; z++) b.set(x, y, z, z == 54 ? Blocks.CYAN_WOOL : Blocks.BLUE_WOOL);
            for (int x = 25; x < TX2; x += 6) b.set(x, top, 54, Blocks.SEA_LANTERN);
            Hotels.suite(b, TX1 + 1, 34, 51, TZ1 + 1, y, top, beds[f % 4], carpets[f % 4], Blocks.BIRCH_PLANKS, true);
            Hotels.suite(b, 36, TX2 - 1, 51, TZ1 + 1, y, top, beds[(f + 1) % 4], carpets[(f + 1) % 4], Blocks.DARK_OAK_PLANKS, true);
            Hotels.suite(b, TX1 + 1, 34, 57, D - 1, y, top, beds[(f + 2) % 4], carpets[(f + 2) % 4], Blocks.DARK_OAK_PLANKS, true);
            Hotels.suite(b, 36, TX2 - 1, 57, D - 1, y, top, beds[(f + 3) % 4], carpets[(f + 3) % 4], Blocks.BIRCH_PLANKS, true);
            Hotels.elevator(b, EX, y, EZ);
            Deco.bigPlant(b, TX2 - 1, y + 1, 53, Blocks.DECORATED_POT);
            Deco.picture(b, 39, y + 3, 52, true, ModBlocks.GILDED_BLOCK, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA);
            Deco.picture(b, 32, y + 3, 56, true, ModBlocks.GILDED_BLOCK, Blocks.CYAN_GLAZED_TERRACOTTA);
            if (b.rnd.nextBoolean()) b.talker(TX2 - 4, y + 1, 54, Direction.WEST, b.rnd.nextBoolean() ? NpcLook.MAID : NpcLook.BELLHOP, NpcPose.STAND, "staff");
        }
        int py = CEIL + 18;
        Hotels.penthouse(b, TX1 + 1, TX2 - 1, TZ1 + 1, D - 1, py, ROOF);
        Hotels.elevator(b, EX, py, EZ);
        Hotels.bossGate(b, TX1 + 6, py + 1, EZ, Direction.WEST, 20);

        // Roof: pool deck and the tower sign
        b.fill(TX1 + 1, ROOF, TZ1 + 1, TX2 - 1, ROOF, D - 1, Blocks.SMOOTH_SANDSTONE);
        Hotels.elevator(b, EX, ROOF, EZ);
        b.walls(TX1, ROOF + 1, TZ1, TX2, ROOF + 1, D, Blocks.WHITE_CONCRETE.defaultBlockState());
        for (int x = TX1; x <= TX2; x++) {
            b.set(x, ROOF + 2, TZ1, Blocks.GLASS_PANE);
            b.set(x, ROOF + 2, D, Blocks.GLASS_PANE);
        }
        for (int z = TZ1; z <= D; z++) {
            b.set(TX1, ROOF + 2, z, Blocks.GLASS_PANE);
            b.set(TX2, ROOF + 2, z, Blocks.GLASS_PANE);
        }
        // A raised pool on the roof slab, so nothing hangs into the penthouse below
        b.fill(28, ROOF + 1, 46, 45, ROOF + 1, 62, Blocks.SMOOTH_QUARTZ);
        // A glass bottom, so the penthouse looks up into the pool (and water can't drip through)
        b.fill(29, ROOF, 47, 44, ROOF, 61, Blocks.LIGHT_BLUE_STAINED_GLASS);
        b.fill(29, ROOF + 1, 47, 44, ROOF + 1, 61, Blocks.WATER);
        for (int x = 28; x <= 45; x += 17) for (int z = 50; z <= 58; z += 4) b.set(x, ROOF + 1, z, Blocks.SEA_LANTERN);
        for (int z = 48; z <= 60; z += 3) {
            b.set(TX2 - 3, ROOF + 1, z, Builder.stair(Blocks.BIRCH_STAIRS, Direction.EAST, false));
            b.set(TX2 - 2, ROOF + 1, z, Builder.slab(Blocks.BIRCH_SLAB, false));
            if (b.rnd.nextBoolean()) b.npc(TX2 - 3, ROOF + 1, z, Direction.WEST, b.rnd.nextBoolean() ? NpcLook.GUEST_SWIMSUIT : NpcLook.GUEST_TRUNKS, NpcPose.SIT);
        }
        b.npc(36, ROOF + 1, 50, Direction.EAST, NpcLook.GUEST_SWIMSUIT, NpcPose.STAND);
        b.npc(40, ROOF + 1, 58, Direction.WEST, NpcLook.GUEST_TRUNKS, NpcPose.CHEER);
        b.fill(24, ROOF + 1, D - 2, 30, ROOF + 1, D - 2, Blocks.BAMBOO_MOSAIC);
        b.fill(24, ROOF + 2, D - 2, 30, ROOF + 2, D - 2, Builder.slab(Blocks.BAMBOO_MOSAIC_SLAB, false));
        b.shopkeeper(27, ROOF + 1, D - 1, Direction.NORTH, NpcLook.MIXOLOGIST, Shop.CLUB_BAR);
        b.npc(TX1 + 3, ROOF + 1, 44, Direction.EAST, NpcLook.LIFEGUARD, NpcPose.STAND);
        for (int[] c : new int[][]{{TX1 + 2, TZ1 + 2}, {TX2 - 2, TZ1 + 2}, {TX2 - 2, D - 2}}) Deco.bigPlant(b, c[0], ROOF + 1, c[1], Blocks.DECORATED_POT);
        b.fill(TX1 + 4, ROOF + 2, TZ1, TX2 - 4, H - 1, TZ1, Blocks.BLACK_CONCRETE);
        b.centeredText("OASIS", (TX1 + TX2) / 2, H - 2, TZ1 - 1, StripBuildings.inks("cyan", "white", "cyan"), 1);
        for (int x = TX1 + 4; x <= TX2 - 4; x++) b.set(x, H, TZ1, x % 2 == 0 ? Deco.neon("cyan") : Blocks.BLACK_CONCRETE);

        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 5, 14);
        b.lightFill(TX1 + 1, CEIL + 2, TZ1 + 1, TX2 - 1, ROOF + 3, D - 1, 4, 13);
        b.lightFill(0, 2, 0, W, 6, F - 1, 6, 12);
        b.lightFill(1, CEIL + 2, F + 1, W - 1, CEIL + 3, TZ1 - 1, 6, 12);
    }
}
