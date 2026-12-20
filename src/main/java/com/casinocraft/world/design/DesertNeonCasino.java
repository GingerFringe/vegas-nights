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
 * A sandstone desert casino glowing with neon: a pool deck with cabanas, a buffet, a cigar
 * lounge, the neon gaming floor, and past the hallway a nightclub, a showroom and restrooms.
 */
final class DesertNeonCasino {
    private DesertNeonCasino() {}

    static final Palette P = new Palette(
            Blocks.SMOOTH_SANDSTONE, Blocks.CYAN_TERRACOTTA, Blocks.PURPLE_TERRACOTTA,
            Blocks.CUT_SANDSTONE, Blocks.CHISELED_SANDSTONE, Blocks.PEARLESCENT_FROGLIGHT, Blocks.SMOOTH_SANDSTONE, Blocks.SEA_LANTERN,
            Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.CYAN_TERRACOTTA, Blocks.SMOOTH_SANDSTONE_STAIRS,
            Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.WARPED_SLAB,
            Blocks.MAGENTA_WOOL, Blocks.PURPUR_BLOCK, Blocks.IRON_BARS, Blocks.POTTED_CACTUS,
            List.of(NpcLook.GUEST_TOURIST, NpcLook.GUEST_SUNHAT, NpcLook.GUEST_HIGH_ROLLER, NpcLook.GUEST_GOLD_DRESS,
                    NpcLook.GUEST_TRACKSUIT, NpcLook.GUEST_CASUAL, NpcLook.GUEST_RED_DRESS, NpcLook.GUEST_LEATHER,
                    NpcLook.GUEST_BLUE_DRESS, NpcLook.GUEST_GRANDMA, NpcLook.GUEST_HAWAIIAN, NpcLook.CLUBBER_NEON, NpcLook.GUEST_JUMPSUIT, NpcLook.GUEST_JERSEY, NpcLook.GUEST_DENIM),
            NpcLook.DEALER_NEON, NpcLook.CASHIER, NpcLook.MIXOLOGIST,
            List.of(NpcLook.SHOWGIRL, NpcLook.SAXOPHONIST, NpcLook.DANCER, NpcLook.SHOWGIRL, NpcLook.MAGICIAN));

    static final List<NpcLook> POOL = List.of(NpcLook.GUEST_SWIMSUIT, NpcLook.GUEST_TRUNKS, NpcLook.GUEST_SUNHAT, NpcLook.GUEST_HAWAIIAN);
    static final List<NpcLook> CLUB = List.of(NpcLook.CLUBBER_NEON, NpcLook.CLUBBER_GLITTER, NpcLook.CLUBBER_LEATHER, NpcLook.CLUBBER_SEQUIN,
            NpcLook.GUEST_BACHELORETTE, NpcLook.GUEST_TRACKSUIT);

    static Block neon(String c) {
        return ModBlocks.NEON.get(c);
    }

    static void build(Builder b, CasinoDesign d) {
        final int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        final int F = 12, CEIL = 10;
        b.air(0, 1, 0, W, H, D);
        b.fill(0, -CasinoDesign.FOUNDATION, 0, W, -1, D, Blocks.SANDSTONE);

        // ---------------- Pool deck
        b.fill(0, 0, 0, W, 0, F - 1, Blocks.SMOOTH_SANDSTONE);
        for (int x = 0; x <= W; x += 4) b.fill(x, 0, 0, x, 0, F - 1, Blocks.CUT_SANDSTONE);
        // The pool, with lit steps and a diving board
        b.fill(4, -2, 2, 22, -1, 8, Blocks.PRISMARINE_BRICKS);
        b.fill(5, -1, 3, 21, 0, 7, Blocks.WATER);
        b.walls(4, 0, 2, 22, 0, 8, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        for (int x = 6; x <= 20; x += 4) b.set(x, -2, 5, Blocks.SEA_LANTERN);
        b.set(13, 1, 2, Blocks.QUARTZ_BLOCK);
        b.set(13, 1, 3, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        b.npc(10, 0, 5, Direction.NORTH, b.pick(POOL), NpcPose.STAND);
        b.npc(17, 0, 4, Direction.WEST, b.pick(POOL), NpcPose.CHEER);
        // Hot tub
        b.fill(36, -1, 3, 40, -1, 7, Blocks.PRISMARINE_BRICKS);
        b.fill(37, 0, 4, 39, 0, 6, Blocks.WATER);
        b.walls(36, 0, 3, 40, 0, 7, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        b.set(38, -1, 5, Blocks.SEA_LANTERN);
        b.npc(37, 0, 4, Direction.EAST, b.pick(POOL), NpcPose.SIT);
        b.npc(39, 0, 6, Direction.WEST, b.pick(POOL), NpcPose.DRINK);
        // Lounge chairs and cabanas
        for (int x = 5; x <= 21; x += 4) {
            b.set(x, 1, 10, Builder.stair(Blocks.BIRCH_STAIRS, Direction.SOUTH, false));
            b.set(x, 1, 9, Builder.slab(Blocks.BIRCH_SLAB, false));
            if (b.rnd.nextBoolean()) b.npc(x, 1, 10, Direction.NORTH, b.pick(POOL), NpcPose.SIT);
        }
        for (int x : new int[]{44, 52}) {
            b.fill(x, 1, 2, x, 3, 2, Blocks.BIRCH_FENCE);
            b.fill(x + 4, 1, 2, x + 4, 3, 2, Blocks.BIRCH_FENCE);
            b.fill(x, 1, 6, x, 3, 6, Blocks.BIRCH_FENCE);
            b.fill(x + 4, 1, 6, x + 4, 3, 6, Blocks.BIRCH_FENCE);
            b.fill(x, 4, 2, x + 4, 4, 6, x == 44 ? Blocks.WHITE_WOOL : Blocks.CYAN_WOOL);
            Deco.sofaWithGuests(b, x + 1, 1, 5, Direction.NORTH, 3, Blocks.WARPED_STAIRS, null, POOL, 0.6);
        }
        b.npc(25, 1, 2, Direction.SOUTH, NpcLook.LIFEGUARD, NpcPose.STAND);
        b.set(25, 1, 1, Blocks.SMOOTH_SANDSTONE);
        for (int[] c : new int[][]{{1, 1}, {1, 9}, {29, 1}, {33, 1}, {W - 1, 1}, {W - 1, 9}, {42, 9}}) Deco.palm(b, c[0], 1, c[1], 6 + b.rnd.nextInt(2));
        // Pool bar
        b.fill(24, 1, 9, 30, 1, 9, Blocks.CUT_SANDSTONE);
        b.fill(24, 2, 9, 30, 2, 9, Builder.slab(Blocks.SMOOTH_SANDSTONE_SLAB, false));
        b.fill(24, 4, 8, 30, 4, 10, Blocks.BAMBOO_MOSAIC);
        for (int x : new int[]{24, 30}) b.fill(x, 1, 8, x, 3, 8, Blocks.BAMBOO_FENCE);
        b.shopkeeper(27, 1, 8, Direction.SOUTH, NpcLook.MIXOLOGIST, Shop.BAR);
        b.npc(26, 1, 10, Direction.NORTH, b.pick(POOL), NpcPose.DRINK);

        // ---------------- Shell with neon bands
        b.walls(0, 1, F, W, CEIL, D, Blocks.CUT_SANDSTONE.defaultBlockState());
        b.walls(0, 1, F, W, 1, D, Blocks.SMOOTH_RED_SANDSTONE.defaultBlockState());
        for (int x = 0; x <= W; x += 5) {
            b.fill(x, 1, F, x, CEIL, F, Blocks.CHISELED_SANDSTONE);
            b.fill(x, 1, D, x, CEIL, D, Blocks.CHISELED_SANDSTONE);
        }
        for (int z = F; z <= D; z += 5) {
            b.fill(0, 1, z, 0, CEIL, z, Blocks.CHISELED_SANDSTONE);
            b.fill(W, 1, z, W, CEIL, z, Blocks.CHISELED_SANDSTONE);
        }
        String[] band = {"pink", "cyan"};
        for (int x = 1; x < W; x++) b.set(x, 8, F, neon(band[(x / 5) % 2]));
        for (int z = F + 1; z < D; z++) {
            b.set(0, 8, z, neon(band[(z / 5) % 2]));
            b.set(W, 8, z, neon(band[(z / 5) % 2]));
            if ((z - F) % 5 != 0 && z > F + 1 && z < D - 1) {
                b.fill(0, 3, z, 0, 6, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
                b.fill(W, 3, z, W, 6, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
        }
        for (int x = 2; x < W - 1; x++) if (x % 5 != 0 && (x < 24 || x > 35)) b.fill(x, 3, F, x, 6, F, Blocks.LIGHT_BLUE_STAINED_GLASS);
        b.air(26, 1, F, 33, 6, F);
        b.fill(25, 7, F - 1, 34, 7, F - 1, neon("green"));
        b.fill(25, 1, F - 1, 25, 6, F - 1, Blocks.CHISELED_SANDSTONE);
        b.fill(34, 1, F - 1, 34, 6, F - 1, Blocks.CHISELED_SANDSTONE);

        // Roof and the sign
        b.fill(1, CEIL, F + 1, W - 1, CEIL, D - 1, Blocks.SMOOTH_SANDSTONE);
        b.walls(0, CEIL + 1, F, W, CEIL + 1, D, Blocks.CUT_SANDSTONE.defaultBlockState());
        int sx1 = 8, sx2 = W - 8;
        b.fill(sx1, CEIL + 1, F + 1, sx2, H, F + 1, Blocks.BLACK_CONCRETE);
        b.centeredText("NEON", W / 2, H - 1, F, new BlockState[]{neon("pink").defaultBlockState(), neon("cyan").defaultBlockState(),
                neon("yellow").defaultBlockState(), neon("green").defaultBlockState()}, 2);
        b.centeredText("CASINO", W / 2, CEIL + 6, F, neon("white").defaultBlockState());
        for (int x = sx1; x <= sx2; x++) {
            b.set(x, CEIL + 1, F, x % 2 == 0 ? neon("yellow") : Blocks.BLACK_CONCRETE);
            b.set(x, H, F, x % 2 == 1 ? neon("yellow") : Blocks.BLACK_CONCRETE);
        }
        for (int y = CEIL + 2; y < H; y++) {
            b.set(sx1, y, F, y % 2 == 0 ? neon("yellow") : Blocks.BLACK_CONCRETE);
            b.set(sx2, y, F, y % 2 == 1 ? neon("yellow") : Blocks.BLACK_CONCRETE);
        }
        b.fill(sx1, CEIL + 1, F + 2, sx1, H, F + 2, Blocks.POLISHED_BLACKSTONE_WALL);
        b.fill(sx2, CEIL + 1, F + 2, sx2, H, F + 2, Blocks.POLISHED_BLACKSTONE_WALL);

        // ---------------- Interior walls
        int ROW = 24, H1 = 45, H2 = 48;
        BlockState inner = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        b.fill(1, 1, ROW, W - 1, CEIL - 1, ROW, inner);
        b.fill(20, 1, F + 1, 20, CEIL - 1, ROW, inner);
        b.fill(39, 1, F + 1, 39, CEIL - 1, ROW, inner);
        b.fill(1, 1, H1, W - 1, CEIL - 1, H1, inner);
        b.fill(1, 1, H2, W - 1, CEIL - 1, H2, inner);
        b.fill(25, 1, H2, 25, CEIL - 1, D - 1, inner);
        b.fill(42, 1, H2, 42, CEIL - 1, D - 1, inner);
        b.fill(50, 1, H2, 50, CEIL - 1, D - 1, inner);
        b.air(28, 1, ROW, 31, 6, ROW);      // lobby -> floor
        b.air(20, 1, 16, 20, 4, 18);        // lobby <-> buffet
        b.air(39, 1, 16, 39, 4, 18);        // lobby <-> cigar lounge
        b.air(8, 1, ROW, 12, 4, ROW);       // buffet -> floor
        b.air(47, 1, ROW, 51, 4, ROW);      // lounge -> floor
        b.air(6, 1, H1, 10, 5, H1);
        b.air(27, 1, H1, 32, 5, H1);
        b.air(50, 1, H1, 54, 5, H1);
        b.air(10, 1, H2, 14, 5, H2);        // hallway -> club
        b.air(31, 1, H2, 36, 5, H2);        // hallway -> showroom
        b.air(45, 1, H2, 46, 3, H2);        // restrooms
        b.air(54, 1, H2, 55, 3, H2);

        // ---------------- Lobby (x 21..38) with the cashier cage on its back wall
        for (int x = 21; x <= 38; x++)
            for (int z = F + 1; z < ROW; z++)
                b.set(x, 0, z, (x % 6 == 0 || z % 6 == 0) ? Blocks.CYAN_TERRACOTTA : Blocks.SMOOTH_SANDSTONE);
        b.fill(26, 0, F, 33, 0, ROW, Blocks.PURPLE_TERRACOTTA);
        Furnish.cashierCage(b, 21, 26, 1, ROW - 2, Direction.NORTH, P);
        Furnish.cashierCage(b, 33, 38, 1, ROW - 2, Direction.NORTH, P);
        b.fill(27, 1, ROW - 2, 27, 4, ROW - 1, Blocks.CHISELED_SANDSTONE);
        b.fill(32, 1, ROW - 2, 32, 4, ROW - 1, Blocks.CHISELED_SANDSTONE);
        Deco.atm(b, 21, 1, F + 1, Direction.SOUTH);
        Deco.atm(b, 38, 1, F + 1, Direction.SOUTH);
        for (int x : new int[]{23, 36}) b.set(x, 1, F + 3, Blocks.POTTED_CACTUS);
        b.set(29, CEIL - 1, 17, neon("pink"));
        b.set(30, CEIL - 1, 17, neon("cyan"));
        b.npc(29, 1, F + 2, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND);

        // ---------------- Buffet (x 1..19)
        for (int x = 1; x <= 19; x++) for (int z = F + 1; z < ROW; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.ORANGE_TERRACOTTA : Blocks.SMOOTH_SANDSTONE);
        b.fill(2, 1, F + 1, 17, 1, F + 1, Blocks.SMOOTH_QUARTZ);
        for (int x = 2; x <= 17; x++) b.set(x, 2, F + 1, x % 3 == 0 ? Blocks.CAKE : x % 3 == 1 ? Blocks.CANDLE : Blocks.AIR);
        b.set(18, 1, F + 1, Blocks.SMOKER);
        b.shopkeeper(9, 1, F + 2, Direction.SOUTH, NpcLook.CHEF, Shop.FOOD);
        for (int x = 3; x <= 15; x += 4) for (int z : new int[]{17, 21}) Deco.diningSet(b, x, 1, z, Blocks.BIRCH_FENCE, Blocks.WHITE_CARPET, Blocks.BIRCH_STAIRS, P.guests(), 0.35);

        // ---------------- Cigar & vape lounge (x 40..58)
        Deco.rug(b, 40, F + 1, W - 1, ROW - 1, 0, Blocks.BROWN_WOOL, Blocks.BLACK_WOOL);
        b.fill(41, 1, F + 1, 52, 1, F + 1, Blocks.DARK_OAK_PLANKS);
        b.fill(41, 2, F + 1, 52, 2, F + 1, Builder.slab(Blocks.DARK_OAK_SLAB, false));
        b.fill(41, 3, F + 1, 52, 4, F + 1, Blocks.BOOKSHELF);
        b.shopkeeper(46, 1, F + 2, Direction.SOUTH, NpcLook.SMOKE_CLERK, Shop.SMOKE_SHOP);
        Deco.sofaWithGuests(b, 42, 1, 18, Direction.SOUTH, 4, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_TRAPDOOR, List.of(NpcLook.GUEST_HIGH_ROLLER, NpcLook.GUEST_TUXEDO, NpcLook.GUEST_LEATHER), 0.6);
        Deco.sofaWithGuests(b, 51, 1, 18, Direction.SOUTH, 4, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_TRAPDOOR, List.of(NpcLook.GUEST_SUIT_GREY, NpcLook.GUEST_STONER), 0.6);
        Deco.table(b, 44, 1, 20, Blocks.SPRUCE_FENCE, Blocks.BROWN_CARPET);
        Deco.table(b, 53, 1, 20, Blocks.SPRUCE_FENCE, Blocks.BROWN_CARPET);
        b.npc(48, 1, 21, Direction.NORTH, NpcLook.GUEST_HIGH_ROLLER, NpcPose.SMOKE);
        b.npc(56, 1, 15, Direction.WEST, NpcLook.GUEST_SUIT_GREY, NpcPose.SMOKE);
        Deco.lamp(b, W - 1, 1, ROW - 1, Blocks.SPRUCE_FENCE);
        Deco.lamp(b, 40, 1, ROW - 1, Blocks.SPRUCE_FENCE);

        // ---------------- Gaming floor (z 25..44)
        for (int x = 1; x < W; x++) {
            for (int z = ROW + 1; z < H1; z++) {
                Block f = Blocks.SMOOTH_SANDSTONE;
                if (x % 6 == 0 || z % 6 == 0) f = Blocks.CYAN_TERRACOTTA;
                if (x % 6 == 0 && z % 6 == 0) f = Blocks.PURPLE_TERRACOTTA;
                b.set(x, 0, z, f);
            }
        }
        b.fill(27, 0, ROW, 32, 0, H1, Blocks.PURPLE_TERRACOTTA);
        Furnish.ceilingLights(b, 2, ROW + 2, W - 2, H1 - 1, CEIL, 4, Blocks.SEA_LANTERN);
        String[] tones = {"pink", "cyan", "purple", "yellow"};
        for (int x = 4; x < W; x += 8) for (int z = ROW + 4; z < H1; z += 8) b.set(x, CEIL, z, neon(tones[b.rnd.nextInt(tones.length)]));
        // Neon slot islands
        for (int x = 3; x <= 23; x += 2) {
            b.machine(x, 1, 27, GameType.SLOTS, Direction.NORTH, Blocks.WARPED_SLAB, P.guests(), 0.4);
            b.machine(x, 1, 28, GameType.SLOTS, Direction.SOUTH, Blocks.WARPED_SLAB, P.guests(), 0.4);
        }
        for (int x = 36; x <= 56; x += 2) {
            b.machine(x, 1, 27, GameType.SLOTS, Direction.NORTH, Blocks.WARPED_SLAB, P.guests(), 0.4);
            b.machine(x, 1, 28, GameType.VIDEO_POKER, Direction.SOUTH, Blocks.WARPED_SLAB, P.guests(), 0.4);
        }
        for (int x = 2; x <= 24; x += 4) b.set(x, 1, 27, neon("green"));
        for (int x = 35; x <= 57; x += 4) b.set(x, 1, 27, neon("pink"));
        GameType[][] rows = {
                {GameType.BLACKJACK, GameType.ROULETTE, GameType.CRAPS, GameType.BACCARAT, GameType.ROULETTE, GameType.BLACKJACK},
                {GameType.BACCARAT, GameType.THREE_CARD_POKER, GameType.CRAPLESS_CRAPS, GameType.BLACKJACK, GameType.THREE_CARD_POKER, GameType.BLACKJACK},
        };
        int[] cols = {6, 14, 22, 37, 45, 53};
        int[] rowZ = {34, 40};
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < cols.length; c++)
                b.tableGame(cols[c], 1, rowZ[r], rows[r][c], Direction.SOUTH, P.dealer(), P.guests(), 0.7);
        Furnish.bigSix(b, 29, 1, 36, Direction.NORTH, P);
        for (int z = 31; z <= 43; z += 2) b.machine(1, 1, z, GameType.KENO, Direction.EAST, Blocks.WARPED_SLAB, P.guests(), 0.35);
        for (int z = 31; z <= 43; z += 2) b.machine(W - 1, 1, z, GameType.SLOTS, Direction.WEST, Blocks.WARPED_SLAB, P.guests(), 0.35);
        int[][] spots = new int[20][];
        for (int i = 0; i < 10; i++) spots[i] = new int[]{4 + i * 6, 31};
        for (int i = 10; i < 20; i++) spots[i] = new int[]{3 + (i - 10) * 6, 43};
        Furnish.mingle(b, P, 1, spots, 0.5);

        // ---------------- Hallway (z 46..47)
        for (int x = 1; x < W; x++) for (int z = H1 + 1; z < H2; z++) b.set(x, 0, z, Blocks.PURPLE_TERRACOTTA);
        for (int x = 3; x < W; x += 4) b.set(x, CEIL - 1, 46, neon(x % 8 == 3 ? "pink" : "cyan"));
        for (int x = 5; x < W; x += 9) b.set(x, 1, 47, Blocks.POTTED_CACTUS);

        // ---------------- Nightclub (x 1..24)
        for (int x = 1; x <= 24; x++) for (int z = H2 + 1; z < D; z++) b.set(x, 0, z, Blocks.BLACK_CONCRETE);
        for (int x = 7; x <= 18; x++) for (int z = 50; z <= 54; z++) b.set(x, 0, z, ModBlocks.DANCE_FLOOR);
        Deco.djBooth(b, 12, 1, 55, Direction.NORTH, Blocks.BLACK_CONCRETE);
        for (int x = 7; x <= 18; x += 2)
            for (int z = 50; z <= 54; z += 2)
                if (b.rnd.nextInt(3) > 0) b.npc(x, 1, z, Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(b.rnd.nextLong())),
                        b.pick(CLUB), b.rnd.nextBoolean() ? NpcPose.BOUNCE : NpcPose.DANCE);
        b.fill(2, 1, 50, 2, 1, 55, Blocks.BLACK_CONCRETE);
        b.fill(2, 2, 50, 2, 2, 55, Builder.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        b.shopkeeper(1, 1, 52, Direction.EAST, NpcLook.MIXOLOGIST, Shop.CLUB_BAR);
        Deco.pole(b, 21, 1, CEIL - 1, 51);
        b.npc(21, 1, 52, Direction.NORTH, NpcLook.GO_GO_DANCER, NpcPose.POLE);
        for (int x = 3; x <= 22; x += 3) b.set(x, CEIL - 1, 52 + (x % 2), neon(tones[x % tones.length]));
        b.npc(12, 1, H2 + 1, Direction.SOUTH, NpcLook.BOUNCER, NpcPose.STAND);

        // ---------------- Showroom (x 26..41)
        for (int x = 26; x <= 41; x++) for (int z = H2 + 1; z < D; z++) b.set(x, 0, z, Blocks.PURPLE_WOOL);
        Furnish.stage(b, 27, 40, 1, 53, 55, P, CEIL);
        for (int x = 27; x <= 40; x++) {
            if (x == 33 || x == 34) continue;
            b.set(x, 1, 50, Builder.stair(Blocks.PURPUR_STAIRS, Direction.NORTH, false));
            if (b.rnd.nextInt(3) == 0) b.npc(x, 1, 50, Direction.SOUTH, b.pick(P.guests()), NpcPose.SIT);
        }

        // ---------------- Restrooms (x 43..49 and 51..58)
        Deco.restroom(b, 43, H2 + 1, 49, D - 1, 1, CEIL - 1, Blocks.WHITE_TERRACOTTA, Blocks.CYAN_TERRACOTTA);
        Deco.restroom(b, 51, H2 + 1, W - 1, D - 1, 1, CEIL - 1, Blocks.WHITE_TERRACOTTA, Blocks.PINK_TERRACOTTA);

        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 5, 14);
        b.lightFill(0, 2, 0, W, 5, F - 1, 6, 12);
    }
}
