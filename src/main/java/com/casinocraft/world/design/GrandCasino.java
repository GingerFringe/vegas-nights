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
 * The white-and-gold grand casino: a fountain plaza, a marble lobby with a concierge, a keno
 * lounge with a snack bar, the cashier hall with a gift shop, a huge gaming floor under
 * chandeliers, and behind a hallway the high-limit room, the showroom and the bar with restrooms.
 */
final class GrandCasino {
    private GrandCasino() {}

    static final Palette P = new Palette(
            Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLACK_WOOL,
            Blocks.QUARTZ_BLOCK, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.SMOOTH_QUARTZ, Blocks.GLOWSTONE,
            Blocks.YELLOW_STAINED_GLASS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.DARK_OAK_SLAB,
            Blocks.RED_WOOL, Blocks.DARK_OAK_PLANKS, Blocks.IRON_BARS, Blocks.POTTED_AZALEA,
            List.of(NpcLook.GUEST_SUIT_NAVY, NpcLook.GUEST_SUIT_GREY, NpcLook.GUEST_RED_DRESS, NpcLook.GUEST_BLUE_DRESS,
                    NpcLook.GUEST_GOLD_DRESS, NpcLook.GUEST_TUXEDO, NpcLook.GUEST_HIGH_ROLLER, NpcLook.GUEST_GREEN_GOWN,
                    NpcLook.GUEST_GRANDMA, NpcLook.GUEST_CASUAL, NpcLook.GUEST_HAWAIIAN, NpcLook.GUEST_BACHELORETTE, NpcLook.GUEST_PURPLE_DRESS, NpcLook.GUEST_BLAZER, NpcLook.GUEST_SUNDRESS),
            NpcLook.DEALER_VEST, NpcLook.CASHIER, NpcLook.BARTENDER,
            List.of(NpcLook.SINGER, NpcLook.PIANIST, NpcLook.SHOWGIRL, NpcLook.SHOWGIRL, NpcLook.SAXOPHONIST));

    static Block gilded() {
        return ModBlocks.GILDED_BLOCK;
    }

    static void build(Builder b, CasinoDesign d) {
        final int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        final int F = 10, CEIL = 12; // front wall z, ceiling y
        Block marbleA = Blocks.SMOOTH_QUARTZ, marbleB = Blocks.POLISHED_DIORITE;
        b.air(0, 1, 0, W, H, D);
        b.fill(0, -CasinoDesign.FOUNDATION, 0, W, -1, D, Blocks.STONE_BRICKS);

        // ---------------- Plaza
        for (int x = 0; x <= W; x++)
            for (int z = 0; z < F; z++)
                b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE);
        b.fill(31, 0, 0, 40, 0, F - 1, Blocks.RED_WOOL);
        b.fill(30, 0, 0, 30, 0, F - 1, Blocks.YELLOW_WOOL);
        b.fill(41, 0, 0, 41, 0, F - 1, Blocks.YELLOW_WOOL);
        Deco.fountain(b, 13, 0, 2, Blocks.QUARTZ_BLOCK, Blocks.QUARTZ_PILLAR);
        Deco.fountain(b, 54, 0, 2, Blocks.QUARTZ_BLOCK, Blocks.QUARTZ_PILLAR);
        for (int x = 1; x < W; x++) {
            if (x >= 26 && x <= 45) continue;
            if (x % 6 == 3) Deco.palm(b, x, 1, 0, 6);
            else b.set(x, 1, 0, Deco.persistentLeaves(x % 2 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES));
        }
        for (int x : new int[]{27, 44}) {
            Deco.streetLamp(b, x, 1, 2, Direction.SOUTH, Blocks.DARK_OAK_FENCE, 4);
            Deco.streetLamp(b, x, 1, 7, Direction.NORTH, Blocks.DARK_OAK_FENCE, 4);
        }
        // Grand canopy over the entrance
        for (int x : new int[]{29, 42}) b.fill(x, 1, 2, x, 7, 2, Blocks.QUARTZ_PILLAR);
        b.fill(29, 8, 2, 42, 8, F - 1, Blocks.RED_WOOL);
        b.fill(29, 8, 2, 42, 8, 2, gilded());
        b.fill(29, 9, 2, 42, 9, 2, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        for (int x = 30; x <= 41; x += 2) b.set(x, 7, 4, Builder.hangingLantern(Blocks.LANTERN));
        // Valet stand and doormen
        b.set(24, 1, 5, Blocks.DARK_OAK_PLANKS);
        b.set(24, 2, 5, Builder.slab(Blocks.DARK_OAK_SLAB, false));
        b.npc(24, 1, 6, Direction.NORTH, NpcLook.VALET, NpcPose.WAVE);
        b.npc(29, 1, 8, Direction.NORTH, NpcLook.SECURITY, NpcPose.STAND);
        b.npc(42, 1, 8, Direction.NORTH, NpcLook.SECURITY, NpcPose.STAND);
        b.npc(35, 1, 3, Direction.SOUTH, b.pick(P.guests()), NpcPose.STAND);
        b.npc(37, 1, 5, Direction.WEST, b.pick(P.guests()), NpcPose.CHEER);
        b.npc(18, 1, 7, Direction.EAST, b.pick(P.guests()), NpcPose.SMOKE);

        // ---------------- Shell
        BlockState wall = Blocks.QUARTZ_BLOCK.defaultBlockState();
        b.walls(0, 1, F, W, CEIL, D, wall);
        for (int x = 0; x <= W; x += 6) {
            b.fill(x, 1, F, x, CEIL, F, Blocks.QUARTZ_PILLAR);
            b.fill(x, 1, D, x, CEIL, D, Blocks.QUARTZ_PILLAR);
        }
        for (int z = F; z <= D; z += 6) {
            b.fill(0, 1, z, 0, CEIL, z, Blocks.QUARTZ_PILLAR);
            b.fill(W, 1, z, W, CEIL, z, Blocks.QUARTZ_PILLAR);
        }
        // Tall windows
        for (int x = 2; x < W - 1; x++) {
            if (x % 6 == 0 || (x >= 28 && x <= 43)) continue;
            b.fill(x, 3, F, x, 8, F, Blocks.YELLOW_STAINED_GLASS);
        }
        for (int z = F + 2; z < D - 1; z++) {
            if ((z - F) % 6 == 0) continue;
            b.fill(0, 3, z, 0, 8, z, Blocks.YELLOW_STAINED_GLASS);
            b.fill(W, 3, z, W, 8, z, Blocks.YELLOW_STAINED_GLASS);
        }
        b.walls(0, 1, F, W, 1, D, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        b.walls(0, 9, F, W, 9, D, gilded().defaultBlockState());
        // Entrance: glass doors
        b.air(31, 1, F, 40, 7, F);
        for (int x = 31; x <= 40; x++) if (x == 31 || x == 40) b.fill(x, 1, F, x, 7, F, Blocks.QUARTZ_PILLAR);
        b.fill(32, 8, F, 39, 8, F, gilded());

        // Roof, parapet and the sign
        b.fill(1, CEIL, F + 1, W - 1, CEIL, D - 1, Blocks.SMOOTH_QUARTZ);
        b.walls(0, CEIL + 1, F, W, CEIL + 2, D, wall);
        for (int[] c : new int[][]{{0, F}, {W, F}, {0, D}, {W, D}}) {
            b.set(c[0], CEIL + 3, c[1], gilded());
            b.set(c[0], CEIL + 4, c[1], Blocks.OCHRE_FROGLIGHT);
        }
        for (int x = 4; x < W; x += 8) for (int z = F + 6; z < D; z += 8) b.set(x, CEIL, z, Blocks.GLASS);
        int sx1 = 14, sx2 = W - 14;
        b.fill(sx1, CEIL + 1, F, sx2, H - 1, F, Blocks.RED_CONCRETE);
        b.walls(sx1, CEIL + 1, F, sx2, H - 1, F, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        b.fill(sx1, H, F, sx2, H, F, Blocks.QUARTZ_SLAB);
        b.centeredText("GRAND", W / 2, H - 2, F - 1, new BlockState[]{Blocks.OCHRE_FROGLIGHT.defaultBlockState()}, 1);
        b.centeredText("CASINO", W / 2, H - 8, F - 1, new BlockState[]{gilded().defaultBlockState()}, 1);
        for (int x = sx1 + 1; x < sx2; x += 2) {
            b.set(x, H - 1, F - 1, Blocks.SEA_LANTERN);
            b.set(x, CEIL + 1, F - 1, Blocks.SEA_LANTERN);
        }

        // ---------------- Interior walls: front rooms z F+1..22, back rooms z 56..D-1, hallway z 52..54
        int ROW = 22, HALL1 = 52, HALL2 = 55;
        BlockState inner = Blocks.QUARTZ_BRICKS.defaultBlockState();
        b.fill(1, 1, ROW, W - 1, CEIL - 1, ROW, inner);       // front rooms / main floor
        b.fill(23, 1, F + 1, 23, CEIL - 1, ROW, inner);        // keno lounge | lobby
        b.fill(48, 1, F + 1, 48, CEIL - 1, ROW, inner);        // lobby | cashier hall
        b.fill(1, 1, 51, W - 1, CEIL - 1, 51, inner);          // main floor | hallway
        b.fill(1, 1, HALL2, W - 1, CEIL - 1, HALL2, inner);    // hallway | back rooms
        b.fill(22, 1, HALL2, 22, CEIL - 1, D - 1, inner);      // VIP | showroom
        b.fill(49, 1, HALL2, 49, CEIL - 1, D - 1, inner);      // showroom | bar
        b.fill(50, 1, 63, W - 1, CEIL - 1, 63, inner);         // bar | restrooms
        b.fill(60, 1, 63, 60, CEIL - 1, D - 1, inner);         // restroom | restroom
        // Doorways
        b.air(30, 1, ROW, 41, 8, ROW);       // lobby arch to the floor
        b.fill(30, 9, ROW, 41, 9, ROW, gilded());
        b.air(23, 1, 15, 23, 4, 18);         // lobby <-> keno lounge
        b.air(48, 1, 15, 48, 4, 18);         // lobby <-> cashier hall
        b.air(8, 1, ROW, 14, 5, ROW);        // keno lounge -> floor
        b.air(56, 1, ROW, 63, 5, ROW);       // cashier hall -> floor
        b.air(8, 1, 51, 13, 5, 51);          // floor -> hallway
        b.air(32, 1, 51, 39, 6, 51);
        b.air(58, 1, 51, 63, 5, 51);
        b.air(9, 1, HALL2, 12, 4, HALL2);    // hallway -> VIP
        b.air(32, 1, HALL2, 39, 5, HALL2);   // hallway -> showroom
        b.air(58, 1, HALL2, 61, 4, HALL2);   // hallway -> bar
        b.air(54, 1, 63, 55, 3, 63);         // bar -> restrooms
        b.air(65, 1, 63, 66, 3, 63);

        // ---------------- Lobby (x 24..47, z F+1..ROW-1)
        for (int x = 24; x <= 47; x++)
            for (int z = F + 1; z < ROW; z++)
                b.set(x, 0, z, ((x / 2 + z / 2) % 2 == 0) ? marbleA : marbleB);
        b.fill(31, 0, F, 40, 0, ROW, Blocks.RED_WOOL);
        for (int[] c : new int[][]{{26, F + 2}, {45, F + 2}, {26, ROW - 2}, {45, ROW - 2}}) b.fill(c[0], 1, c[1], c[0], CEIL - 1, c[1], Blocks.QUARTZ_PILLAR);
        Furnish.chandelier(b, 30, CEIL, 16, gilded());
        Furnish.chandelier(b, 41, CEIL, 16, gilded());
        Deco.sofaWithGuests(b, 25, 1, 15, Direction.EAST, 4, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_TRAPDOOR, P.guests(), 0.4);
        Deco.sofaWithGuests(b, 46, 1, 18, Direction.WEST, 4, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_TRAPDOOR, P.guests(), 0.4);
        Deco.table(b, 27, 1, 16, Blocks.DARK_OAK_FENCE, Blocks.WHITE_CARPET);
        Deco.table(b, 44, 1, 16, Blocks.DARK_OAK_FENCE, Blocks.WHITE_CARPET);
        // Concierge desk
        b.fill(33, 1, ROW - 4, 38, 1, ROW - 4, Blocks.DARK_OAK_PLANKS);
        b.fill(33, 2, ROW - 4, 38, 2, ROW - 4, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.air(35, 1, ROW - 4, 36, 2, ROW - 4);
        b.set(33, 3, ROW - 4, Blocks.LANTERN);
        b.set(38, 3, ROW - 4, Blocks.LANTERN);
        b.shopkeeper(34, 1, ROW - 3, Direction.NORTH, NpcLook.CONCIERGE, Shop.CONCIERGE);
        b.npc(37, 1, ROW - 3, Direction.NORTH, NpcLook.BELLHOP, NpcPose.WAVE);
        for (int x : new int[]{25, 46}) for (int z : new int[]{F + 1, ROW - 1}) Deco.bigPlant(b, x, 1, z, Blocks.DECORATED_POT);
        Deco.picture(b, 27, 6, F + 1, true, gilded(), Blocks.RED_GLAZED_TERRACOTTA);
        Deco.picture(b, 44, 6, F + 1, true, gilded(), Blocks.BLUE_GLAZED_TERRACOTTA);

        // ---------------- Keno lounge and race book (x 1..22): only the grand runs the race cars
        for (int x = 1; x <= 22; x++) for (int z = F + 1; z < ROW; z++) b.set(x, 0, z, (x + z) % 4 == 0 ? Blocks.BLUE_WOOL : Blocks.LIGHT_BLUE_WOOL);
        for (int x = 3; x <= 19; x += 4) Deco.tv(b, x, 5, F + 1, true, Blocks.LIGHT_BLUE_CONCRETE);
        for (int x = 3; x <= 19; x += 2) b.machine(x, 1, F + 1, x <= 9 ? GameType.KENO : GameType.CAR_RACING, Direction.SOUTH, Blocks.DARK_OAK_SLAB, P.guests(), 0.4);
        Deco.sofaWithGuests(b, 4, 1, 16, Direction.NORTH, 5, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_TRAPDOOR, P.guests(), 0.5);
        Deco.sofaWithGuests(b, 13, 1, 16, Direction.NORTH, 5, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_TRAPDOOR, P.guests(), 0.5);
        // Snack bar in the corner
        b.fill(1, 1, 19, 6, 1, 19, Blocks.WHITE_CONCRETE);
        b.fill(1, 2, 19, 6, 2, 19, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.set(1, 1, 20, Blocks.SMOKER);
        b.set(2, 1, 20, Blocks.FURNACE);
        b.shopkeeper(4, 1, 20, Direction.NORTH, NpcLook.CHEF, Shop.FOOD);
        Deco.diningSet(b, 9, 1, 19, Blocks.DARK_OAK_FENCE, Blocks.RED_CARPET, Blocks.DARK_OAK_STAIRS, P.guests(), 0.4);
        Deco.vending(b, 22, 1, 20, Direction.WEST, Blocks.RED_CONCRETE);
        Deco.plant(b, 22, 1, F + 1);

        // ---------------- Cashier hall and gift shop (x 49..70)
        for (int x = 49; x < W; x++) for (int z = F + 1; z < ROW; z++) b.set(x, 0, z, ((x / 2 + z / 2) % 2 == 0) ? marbleA : marbleB);
        Furnish.cashierCage(b, 52, 67, 1, F + 4, Direction.SOUTH, P);
        b.fill(51, 1, F + 1, 51, 4, F + 4, Blocks.QUARTZ_BLOCK);
        b.fill(68, 1, F + 1, 68, 4, F + 4, Blocks.QUARTZ_BLOCK);
        Deco.rope(b, 53, 1, F + 7, 13, true);
        for (int z = 15; z <= 19; z += 2) Deco.atm(b, W - 1, 1, z, Direction.WEST);
        // Gift shop counter
        b.fill(50, 1, 19, 55, 1, 19, Blocks.BIRCH_PLANKS);
        b.fill(50, 2, 19, 55, 2, 19, Builder.slab(Blocks.BIRCH_SLAB, false));
        b.set(51, 3, 19, Blocks.CANDLE);
        b.shopkeeper(52, 1, 20, Direction.NORTH, NpcLook.GIFT_CLERK, Shop.GIFT_SHOP);
        b.set(49, 1, 20, Blocks.BOOKSHELF);
        b.set(49, 2, 20, Blocks.BOOKSHELF);
        b.npc(60, 1, 17, Direction.NORTH, NpcLook.SECURITY, NpcPose.STAND);
        for (int x = 55; x <= 65; x += 3) b.npc(x, 1, F + 6, Direction.NORTH, b.pick(P.guests()), NpcPose.STAND);

        // ---------------- Main floor (x 1..70, z 23..50)
        for (int x = 1; x < W; x++) {
            for (int z = ROW + 1; z < 51; z++) {
                boolean lattice = (x + z) % 8 == 0 || Math.floorMod(x - z, 8) == 0;
                boolean border = x == 1 || x == W - 1 || z == ROW + 1 || z == 50;
                b.set(x, 0, z, border ? Blocks.BLACK_WOOL : lattice ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL);
            }
        }
        b.fill(30, 0, ROW + 1, 41, 0, 50, Blocks.RED_WOOL);
        Furnish.ceilingLights(b, 3, ROW + 3, W - 3, 49, CEIL, 4, Blocks.GLOWSTONE);
        for (int x : new int[]{14, 26, 45, 57}) for (int z : new int[]{30, 43}) Furnish.chandelier(b, x, CEIL, z, gilded());
        Furnish.chandelier(b, 35, CEIL, 36, gilded());
        // Slot banks on the west side
        for (int z = ROW + 2; z <= 49; z += 2) b.machine(1, 1, z, GameType.SLOTS, Direction.EAST, Blocks.DARK_OAK_SLAB, P.guests(), 0.45);
        for (int col : new int[]{6, 12}) {
            for (int z = ROW + 4; z <= 47; z += 2) {
                b.machine(col, 1, z, GameType.SLOTS, Direction.WEST, Blocks.DARK_OAK_SLAB, P.guests(), 0.35);
                b.machine(col + 1, 1, z, GameType.SLOTS, Direction.EAST, Blocks.DARK_OAK_SLAB, P.guests(), 0.35);
            }
            b.set(col, 1, ROW + 3, gilded());
            b.set(col + 1, 1, ROW + 3, gilded());
            b.set(col, 2, ROW + 3, Blocks.OCHRE_FROGLIGHT);
            b.set(col + 1, 2, ROW + 3, Blocks.OCHRE_FROGLIGHT);
        }
        // Table pit
        GameType[][] rows = {
                {GameType.BLACKJACK, GameType.BLACKJACK, GameType.THREE_CARD_POKER, GameType.BLACKJACK, GameType.BACCARAT, GameType.BLACKJACK},
                {GameType.ROULETTE, GameType.CRAPS, GameType.CRAPLESS_CRAPS, GameType.CRAPS, GameType.ROULETTE, GameType.ROULETTE},
                {GameType.THREE_CARD_POKER, GameType.BACCARAT, GameType.ROULETTE, GameType.BLACKJACK, GameType.THREE_CARD_POKER, GameType.BLACKJACK},
        };
        int[] cols = {19, 24, 29, 42, 47, 52};
        int[] rowZ = {28, 35, 42};
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < cols.length; c++)
                b.tableGame(cols[c], 1, rowZ[r], rows[r][c], Direction.SOUTH, P.dealer(), P.guests(), 0.7);
        for (int z : rowZ) {
            Deco.rope(b, 17, 1, z - 2, 4, true);
            Deco.rope(b, 51, 1, z - 2, 4, true);
        }
        // Video poker and keno along the east wall, Big Six wheels
        for (int z = ROW + 2; z <= 38; z += 2) b.machine(W - 1, 1, z, GameType.VIDEO_POKER, Direction.WEST, Blocks.DARK_OAK_SLAB, P.guests(), 0.4);
        for (int z = 40; z <= 49; z += 2) b.machine(W - 1, 1, z, GameType.KENO, Direction.WEST, Blocks.DARK_OAK_SLAB, P.guests(), 0.4);
        for (int z = ROW + 4; z <= 46; z += 2) b.machine(62, 1, z, GameType.SLOTS, Direction.EAST, Blocks.DARK_OAK_SLAB, P.guests(), 0.3);
        Furnish.bigSix(b, 35, 1, 47, Direction.NORTH, P);
        Furnish.bigSix(b, 57, 1, 49, Direction.NORTH, P);
        // Crowd
        int[][] spots = new int[34][];
        int i = 0;
        for (int x = 18; x <= 54 && i < 34; x += 3) spots[i++] = new int[]{x, 32};
        for (int x = 18; x <= 54 && i < 34; x += 3) spots[i++] = new int[]{x, 39};
        for (int x = 18; x <= 54 && i < 34; x += 4) spots[i++] = new int[]{x, 46};
        while (i < 34) spots[i++] = new int[]{36, 25 + i % 3};
        Furnish.mingle(b, P, 1, spots, 0.45);
        b.npc(33, 1, 26, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND);
        b.walker(36, 1, 31, NpcLook.GUEST_TOURIST, "tourist", 3);
        b.walker(35, 1, 40, NpcLook.GUEST_HIGH_ROLLER, "gambler", 3);
        b.talker(38, 1, 26, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND, "security");

        // ---------------- Hallway (z 52..54)
        for (int x = 1; x < W; x++) for (int z = HALL1; z < HALL2; z++) b.set(x, 0, z, z == HALL1 + 1 ? Blocks.RED_WOOL : Blocks.BLACK_WOOL);
        for (int x = 4; x < W; x += 6) {
            Deco.picture(b, x, 5, HALL2, true, gilded(), x % 12 == 4 ? Blocks.MAGENTA_GLAZED_TERRACOTTA : Blocks.ORANGE_GLAZED_TERRACOTTA);
            b.set(x + 3, 1, HALL1, Blocks.POTTED_BAMBOO);
        }
        for (int x = 3; x < W; x += 5) b.set(x, CEIL - 1, HALL1 + 1, Builder.hangingLantern(Blocks.LANTERN));

        // ---------------- High-limit room (x 1..21, z 56..68): every game, big bets, velvet rope at the door
        Deco.rug(b, 1, HALL2 + 1, 21, D - 1, 0, Blocks.PURPLE_WOOL, Blocks.BLACK_WOOL);
        List<NpcLook> rollers = List.of(NpcLook.GUEST_HIGH_ROLLER, NpcLook.GUEST_TUXEDO, NpcLook.GUEST_GOLD_DRESS, NpcLook.GUEST_GREEN_GOWN, NpcLook.GUEST_RED_DRESS);
        b.highLimit = true;
        b.machine(1, 1, 58, GameType.SLOTS, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(1, 1, 60, GameType.SLOTS, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(1, 1, 62, GameType.SLOTS, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(1, 1, 64, GameType.VIDEO_POKER, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(1, 1, 66, GameType.KENO, Direction.EAST, Blocks.BLACKSTONE_SLAB, rollers, 0.3);
        b.tableGame(7, 1, 60, GameType.BLACKJACK, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.8);
        b.tableGame(11, 1, 60, GameType.BACCARAT, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.8);
        b.tableGame(15, 1, 60, GameType.THREE_CARD_POKER, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.7);
        b.tableGame(7, 1, 65, GameType.ROULETTE, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.8);
        b.tableGame(11, 1, 65, GameType.CRAPS, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.8);
        b.tableGame(15, 1, 65, GameType.CRAPLESS_CRAPS, Direction.SOUTH, NpcLook.DEALER_RED_VEST, rollers, 0.6);
        b.machine(21, 1, 58, GameType.CAR_RACING, Direction.WEST, Blocks.BLACKSTONE_SLAB, rollers, 0.4);
        b.machine(21, 1, 60, GameType.CAR_RACING, Direction.WEST, Blocks.BLACKSTONE_SLAB, rollers, 0.3);
        Furnish.bigSix(b, 21, 1, 65, Direction.WEST, P);
        b.highLimit = false;
        Deco.sofaWithGuests(b, 4, 1, D - 1, Direction.NORTH, 4, Blocks.BLACKSTONE_STAIRS, Blocks.DARK_OAK_TRAPDOOR, rollers, 0.5);
        Deco.sofaWithGuests(b, 13, 1, D - 1, Direction.NORTH, 4, Blocks.BLACKSTONE_STAIRS, Blocks.DARK_OAK_TRAPDOOR, rollers, 0.5);
        Furnish.chandelier(b, 11, CEIL, 62, gilded());
        Deco.highLimitGate(b, 9, 1, HALL2, 4, true, Direction.SOUTH);
        b.fill(9, 5, HALL2, 12, 5, HALL2, gilded());
        b.storeSign(13, 8, HALL2 - 1, Direction.NORTH, 6, "HIGH LIMIT", 0xE8B730, "150,000+ credits to enter", 0xFFFFFF);
        b.npc(13, 1, HALL2 - 2, Direction.NORTH, NpcLook.SECURITY, NpcPose.STAND);
        b.talker(8, 1, HALL2 - 2, Direction.NORTH, NpcLook.CONCIERGE, NpcPose.STAND, "high_limit_host");
        b.set(19, 1, HALL2 + 1, Blocks.DARK_OAK_PLANKS);
        b.set(19, 2, HALL2 + 1, Blocks.BREWING_STAND);
        b.set(18, 1, HALL2 + 1, Blocks.DARK_OAK_PLANKS);
        b.set(18, 2, HALL2 + 1, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
        b.npc(17, 1, HALL2 + 2, Direction.EAST, NpcLook.GUEST_HIGH_ROLLER, NpcPose.SMOKE);
        Deco.picture(b, 4, 6, D, true, gilded(), Blocks.PURPLE_GLAZED_TERRACOTTA);
        Deco.picture(b, 16, 6, D, true, gilded(), Blocks.PURPLE_GLAZED_TERRACOTTA);

        // ---------------- Showroom (x 23..48)
        for (int x = 23; x <= 48; x++) for (int z = HALL2 + 1; z < D; z++) b.set(x, 0, z, Blocks.BLACK_WOOL);
        Furnish.stage(b, 26, 45, 1, 63, 66, P, CEIL);
        for (int z = 57; z <= 60; z++) {
            int y = 1;
            for (int x = 25; x <= 46; x++) {
                if (x >= 34 && x <= 37) continue; // aisle
                b.set(x, y, z, Builder.stair(Blocks.RED_NETHER_BRICK_STAIRS, Direction.NORTH, false));
                if (b.rnd.nextInt(3) == 0) b.npc(x, y, z, Direction.SOUTH, b.pick(P.guests()), b.rnd.nextInt(4) == 0 ? NpcPose.CHEER : NpcPose.SIT);
            }
        }
        for (int x = 24; x <= 47; x += 4) b.set(x, CEIL - 1, 61, Blocks.SHROOMLIGHT);

        // ---------------- Bar and lounge (x 50..70, z 56..62)
        Deco.rug(b, 50, HALL2 + 1, W - 1, 62, 0, Blocks.BROWN_WOOL, Blocks.BLACK_WOOL);
        Furnish.bar(b, 52, 60, 1, 60, Direction.NORTH, P, Shop.BAR);
        Deco.poolTable(b, 63, 1, 57, true);
        b.npc(66, 1, 59, Direction.WEST, b.pick(P.guests()), NpcPose.STAND);
        Deco.sofaWithGuests(b, 64, 1, 62, Direction.NORTH, 5, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_TRAPDOOR, P.guests(), 0.5);
        b.set(W - 1, 1, 57, Blocks.JUKEBOX);
        Deco.lamp(b, W - 1, 1, 60, Blocks.DARK_OAK_FENCE);

        // ---------------- Restrooms (x 50..59 and 61..70, z 64..68)
        Deco.restroom(b, 50, 64, 59, D - 1, 1, CEIL - 1, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        Deco.restroom(b, 61, 64, W - 1, D - 1, 1, CEIL - 1, Blocks.WHITE_CONCRETE, Blocks.PINK_CONCRETE);

        // Decorative stars set in the gaming floor ceiling, and full lighting
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 5, 14);
        b.lightFill(0, 2, 0, W, 6, F - 1, 6, 12);
    }
}
