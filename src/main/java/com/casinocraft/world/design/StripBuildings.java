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
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The buildings of a Vegas strip. Each faces the street at local -z. */
final class StripBuildings {
    private StripBuildings() {}

    static final List<NpcLook> TOURISTS = List.of(NpcLook.GUEST_TOURIST, NpcLook.GUEST_HAWAIIAN, NpcLook.GUEST_SUNHAT, NpcLook.GUEST_CASUAL,
            NpcLook.GUEST_TRACKSUIT, NpcLook.GUEST_BACHELORETTE, NpcLook.GUEST_LEATHER, NpcLook.GUEST_BIKER, NpcLook.GUEST_STONER,
            NpcLook.GUEST_SUIT_NAVY, NpcLook.GUEST_RED_DRESS, NpcLook.GUEST_BLUE_DRESS, NpcLook.GUEST_SUNDRESS, NpcLook.GUEST_DENIM, NpcLook.GUEST_POLO, NpcLook.GUEST_JERSEY, NpcLook.GUEST_FLANNEL);
    static final List<NpcLook> CLUB = List.of(NpcLook.CLUBBER_NEON, NpcLook.CLUBBER_GLITTER, NpcLook.CLUBBER_LEATHER, NpcLook.CLUBBER_SEQUIN,
            NpcLook.GUEST_BACHELORETTE, NpcLook.GUEST_TRACKSUIT, NpcLook.GUEST_LEATHER, NpcLook.GUEST_JUMPSUIT, NpcLook.GUEST_PURPLE_DRESS);
    static final List<NpcLook> LOUNGE_GUESTS = List.of(NpcLook.GUEST_SUIT_NAVY, NpcLook.GUEST_SUIT_GREY, NpcLook.GUEST_HIGH_ROLLER,
            NpcLook.GUEST_TUXEDO, NpcLook.GUEST_LEATHER, NpcLook.GUEST_BIKER, NpcLook.GUEST_CASUAL, NpcLook.GUEST_BLAZER, NpcLook.GUEST_POLO);
    static final List<NpcLook> DANCERS = List.of(NpcLook.LOUNGE_DANCER_RED, NpcLook.LOUNGE_DANCER_BLACK, NpcLook.LOUNGE_DANCER_SILVER);

    static Block neon(String c) {
        Block b = ModBlocks.NEON.get(c);
        if (b == null) throw new IllegalArgumentException("No neon color " + c);
        return b;
    }

    static BlockState[] inks(String... colors) {
        BlockState[] s = new BlockState[colors.length];
        for (int i = 0; i < colors.length; i++) s[i] = neon(colors[i]).defaultBlockState();
        return s;
    }

    /**
     * A storefront sign over the entrance: a glowing name row with a tagline under it, centered
     * on the facade, hung on the wall just behind z (text facing the street, -z). Sized to the text.
     */
    static void storefront(Builder b, int W, int z, int y, String name, int color, String tagline, int tagColor) {
        int span = Math.max(4, Math.min(W - 1, (int) Math.ceil(Math.max(name.length(), tagline.length() * 0.8) * 0.5) + 2));
        int anchor = (W + 1) / 2 + span / 2;
        b.storeSign(anchor, y, z, Direction.NORTH, span, name, color, tagline, tagColor);
    }

    /** Clears the lot, lays the foundation and floor, and the sidewalk in front (z 0..front-1). */
    static void lot(Builder b, CasinoDesign d, Block foundation, Block floor, int front) {
        int W = d.width - 1, D = d.depth - 1;
        b.air(0, 1, 0, W, d.height - 1, D);
        b.fill(0, -CasinoDesign.FOUNDATION, 0, W, -1, D, foundation);
        b.fill(0, 0, 0, W, 0, D, floor);
        for (int x = 0; x <= W; x++) for (int z = 0; z < front; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE);
    }

    /** A plain box building: walls, flat ceiling and roof. */
    static void shell(Builder b, int x1, int z1, int x2, int z2, int ceil, Block wall, Block roof) {
        b.walls(x1, 1, z1, x2, ceil, z2, wall.defaultBlockState());
        b.fill(x1, ceil, z1, x2, ceil, z2, roof);
        b.walls(x1, ceil + 1, z1, x2, ceil + 1, z2, wall.defaultBlockState());
    }

    static final String[] TALK_ROLES = {"tourist", "tourist", "gambler", "local"};

    /** People on the sidewalk at row z: some stroll up and down and chat when clicked, some stand around. */
    static void sidewalkCrowd(Builder b, int x1, int x2, int z, double chance) {
        for (int x = x1; x <= x2; x += 3) {
            if (b.rnd.nextDouble() > chance) continue;
            String role = TALK_ROLES[b.rnd.nextInt(TALK_ROLES.length)];
            int r = b.rnd.nextInt(10);
            if (r < 4) {
                b.walker(x, 1, z, b.pick(TOURISTS), role, 4);
                continue;
            }
            NpcPose pose = switch (b.rnd.nextInt(6)) {
                case 0 -> NpcPose.SMOKE;
                case 1 -> NpcPose.DRINK;
                case 2 -> NpcPose.CHEER;
                default -> NpcPose.STAND;
            };
            Direction dir = b.rnd.nextBoolean() ? Direction.EAST : Direction.WEST;
            if (r < 7) b.talker(x, 1, z, dir, b.pick(TOURISTS), pose, role);
            else b.npc(x, 1, z, dir, b.pick(TOURISTS), pose);
        }
    }

    /** A street act: a performer with a tip jar, and maybe a little audience. */
    static void streetAct(Builder b, int x, int z, Direction facing, NpcLook look, NpcPose pose) {
        b.talker(x, 1, z, facing, look, pose, "performer");
        Direction side = facing.getClockWise();
        b.set(x + side.getStepX(), 1, z + side.getStepZ(), Blocks.DECORATED_POT);
        for (int i = -1; i <= 1; i += 2) {
            if (b.rnd.nextBoolean()) continue;
            int ax = x + facing.getStepX() * 2 + side.getStepX() * i, az = z + facing.getStepZ() * 2 + side.getStepZ() * i;
            b.npc(ax, 1, az, facing.getOpposite(), b.pick(TOURISTS), b.rnd.nextBoolean() ? NpcPose.CHEER : NpcPose.STAND);
        }
    }

    /** Someone down on their luck, sitting against a wall with a cardboard sign. */
    static void beggar(Builder b, int x, int z, Direction facing) {
        b.talker(x, 1, z, facing, NpcLook.BEGGAR, NpcPose.SIT, "beggar");
        Direction side = facing.getClockWise();
        b.set(x + side.getStepX(), 1, z + side.getStepZ(), Builder.trapdoor(Blocks.BIRCH_TRAPDOOR, facing.getOpposite(), false, true));
    }

    // ================================================================ Road
    static void road(Builder b, CasinoDesign d) {
        // The spawn strip's west extension is the same boulevard without the junction or the welcome sign.
        boolean main = d == CasinoDesign.ROAD;
        int W = d.width - 1, D = d.depth - 1;
        b.air(0, 1, 0, W, d.height - 1, D);
        b.fill(0, -CasinoDesign.FOUNDATION, 0, W, -1, D, Blocks.STONE);
        for (int x = 0; x <= W; x++) {
            for (int z = 0; z <= D; z++) {
                Block f;
                if (z <= 4 || z >= 25) f = (x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE;   // sidewalks
                else if (z == 5 || z == 24) f = Blocks.POLISHED_ANDESITE;                            // curbs
                else if (z == 14 || z == 15) f = Blocks.GRASS_BLOCK;                                // median
                else if ((z == 10 || z == 19) && x % 6 < 3) f = Blocks.WHITE_CONCRETE;              // lane dashes
                else f = (x * 7 + z * 13) % 11 == 0 ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE;
                b.set(x, 0, z, f);
            }
        }
        for (int x = 0; x <= W; x++) {
            b.set(x, 0, 13, Blocks.YELLOW_CONCRETE);
            b.set(x, 0, 16, Blocks.YELLOW_CONCRETE);
        }
        // Junction with the side street, which leaves the south sidewalk at x 168..191
        for (int x = JUNCTION; main && x < JUNCTION + 24; x++) {
            int across = x - JUNCTION;
            for (int z = 24; z <= D; z++) {
                Block f = across >= 5 && across <= 18 ? ((x * 7 + z * 13) % 11 == 0 ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE)
                        : across == 4 || across == 19 ? Blocks.POLISHED_ANDESITE : (x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE;
                if ((across == 11 || across == 12) && z >= 26) f = Blocks.YELLOW_CONCRETE;
                b.set(x, 0, z, f);
            }
        }
        // Crosswalks
        for (int cx : main ? new int[]{40, 103, 166} : new int[]{66}) {
            for (int x = cx; x < cx + 6; x++)
                for (int z = 6; z <= 23; z++)
                    if (z != 14 && z != 15) b.set(x, 0, z, z % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE);
            for (int x = cx; x < cx + 6; x++) {
                b.set(x, 0, 14, Blocks.SMOOTH_STONE);
                b.set(x, 0, 15, Blocks.SMOOTH_STONE);
            }
        }
        // Median palms and lamps
        for (int x = 6; x < W - 4; x += 9) {
            if (x < 40 || x % 63 < 8) continue;
            Deco.palm(b, x, 1, 14 + (x / 9) % 2, 7 + b.rnd.nextInt(3));
        }
        for (int x = 2; x <= W; x += 14) {
            Deco.streetLamp(b, x, 1, 1, Direction.SOUTH, Blocks.POLISHED_BLACKSTONE_WALL, 5);
            if (!main || !atJunction(x + 7, x + 7)) Deco.streetLamp(b, x + 7, 1, 28, Direction.NORTH, Blocks.POLISHED_BLACKSTONE_WALL, 5);
            b.set(x + 4, 1, 3, Blocks.POTTED_FLOWERING_AZALEA);
            if (!main || !atJunction(x + 11, x + 11)) b.set(x + 11, 1, 26, Blocks.POTTED_AZALEA);
        }
        if (main) {
            Deco.streetLamp(b, JUNCTION + 1, 1, 28, Direction.EAST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
            Deco.streetLamp(b, JUNCTION + 22, 1, 28, Direction.WEST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        }
        // Benches
        for (int x = 20; x < W; x += 28) {
            Deco.sofa(b, x, 1, 4, Direction.NORTH, 3, Blocks.SPRUCE_STAIRS, null);
            if (!main || !atJunction(x + 8, x + 13)) Deco.sofa(b, x + 10, 1, 25, Direction.SOUTH, 3, Blocks.SPRUCE_STAIRS, null);
        }
        // Cars and taxis
        Block[] bodies = {Blocks.YELLOW_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE};
        for (int x = 12; x < W - 6; x += 23 + b.rnd.nextInt(10)) {
            int lane = new int[]{7, 11, 17, 21}[b.rnd.nextInt(4)];
            car(b, x, lane, bodies[b.rnd.nextInt(bodies.length)]);
        }
        if (!main) {
            roadEnd(b, D);
            return;
        }
        // Welcome sign in the median at the west end, readable from both sidewalks
        b.fill(5, 1, 14, 5, 2, 15, Blocks.POLISHED_BLACKSTONE_WALL);
        b.fill(33, 1, 14, 33, 2, 15, Blocks.POLISHED_BLACKSTONE_WALL);
        b.fill(3, 3, 14, 35, 21, 15, Blocks.WHITE_CONCRETE);
        for (int x = 3; x <= 35; x++) {
            for (int z = 14; z <= 15; z++) {
                b.set(x, 3, z, x % 2 == 0 ? Blocks.SEA_LANTERN : Blocks.WHITE_CONCRETE);
                b.set(x, 21, z, x % 2 == 1 ? Blocks.SEA_LANTERN : Blocks.WHITE_CONCRETE);
            }
        }
        for (int[] line : new int[][]{{20, 0}, {14, 1}, {8, 2}}) {
            String t = new String[]{"WELCOME", "TO THE", "STRIP"}[line[1]];
            BlockState[] ink = line[1] == 1 ? inks("blue") : inks("red");
            b.centeredText(t, 19, line[0], 13, ink, 1);
            b.centeredTextSouth(t, 19, line[0], 16, ink, 1);
        }
        b.set(19, 22, 14, neon("red"));
        b.set(19, 23, 14, neon("yellow"));
        b.set(19, 22, 15, neon("red"));
        // Street life
        sidewalkCrowd(b, 6, W - 6, 2, 0.35);
        sidewalkCrowd(b, 7, JUNCTION - 3, 27, 0.35);
        sidewalkCrowd(b, JUNCTION + 26, W - 6, 27, 0.35);
        // Street acts and folks down on their luck
        streetAct(b, 50, 3, Direction.SOUTH, NpcLook.BUSKER, NpcPose.PLAY_MUSIC);
        streetAct(b, 118, 2, Direction.SOUTH, NpcLook.MIME, NpcPose.WAVE);
        streetAct(b, 82, 27, Direction.NORTH, NpcLook.JUGGLER, NpcPose.CHEER);
        streetAct(b, 154, 26, Direction.NORTH, NpcLook.BUSKER, NpcPose.PLAY_MUSIC);
        streetAct(b, 200, 3, Direction.SOUTH, NpcLook.MIME, NpcPose.STAND);
        beggar(b, 30, 4, Direction.SOUTH);
        beggar(b, 131, 25, Direction.NORTH);
        beggar(b, 186, 4, Direction.SOUTH);
        b.npc(60, 1, 3, Direction.SOUTH, NpcLook.STATUE_PERFORMER, NpcPose.STAND);
        b.set(60, 0, 3, Blocks.POLISHED_DIORITE);
        b.npc(140, 1, 26, Direction.NORTH, NpcLook.ROCK_CROONER, NpcPose.SING);
        b.npc(95, 1, 2, Direction.SOUTH, NpcLook.MAGICIAN, NpcPose.CHEER);
        b.npc(120, 1, 27, Direction.NORTH, NpcLook.SHOWGIRL, NpcPose.WAVE);
        b.lightFill(0, 2, 0, W, 2, D, 6, 12);
    }

    /** The far (west) end of the spawn strip's extension: the boulevard ends in a plaza, plus its street life. */
    private static void roadEnd(Builder b, int D) {
        int W = CasinoDesign.ROAD_WEST.width - 1;
        for (int x = 0; x <= 3; x++)
            for (int z = 5; z <= 24; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE);
        for (int z = 5; z <= 24; z++) b.set(4, 0, z, Blocks.POLISHED_ANDESITE);
        for (int z = 6; z <= 23; z += 4) {
            b.set(1, 0, z, Blocks.GRASS_BLOCK);
            b.set(1, 1, z, Blocks.POTTED_FLOWERING_AZALEA);
        }
        Deco.streetLamp(b, 1, 1, 10, Direction.EAST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        Deco.streetLamp(b, 1, 1, 19, Direction.EAST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        sidewalkCrowd(b, 6, W - 6, 2, 0.3);
        sidewalkCrowd(b, 6, W - 6, 27, 0.3);
        streetAct(b, 36, 3, Direction.SOUTH, NpcLook.JUGGLER, NpcPose.CHEER);
        streetAct(b, 96, 27, Direction.NORTH, NpcLook.BUSKER, NpcPose.PLAY_MUSIC);
        beggar(b, 110, 4, Direction.SOUTH);
        b.npc(50, 1, 26, Direction.NORTH, NpcLook.SHOWGIRL, NpcPose.WAVE);
        b.lightFill(0, 2, 0, W, 2, D, 6, 12);
    }

    /** Where the side street meets the road (road-local x of its west sidewalk). */
    static final int JUNCTION = com.casinocraft.world.StripLayout.SIDE_X;

    private static boolean atJunction(int x1, int x2) {
        return x2 >= JUNCTION - 1 && x1 <= JUNCTION + 24;
    }

    static void car(Builder b, int x, int z, Block body) {
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 2; j++) {
                boolean wheel = (i == 0 || i == 3);
                b.set(x + i, 1, z + j, wheel ? Blocks.BLACK_CONCRETE : body);
                if (i == 1 || i == 2) b.set(x + i, 2, z + j, Blocks.BLACK_STAINED_GLASS);
                else b.set(x + i, 2, z + j, Builder.slab(Blocks.SMOOTH_STONE_SLAB, false));
            }
        }
        if (body == Blocks.YELLOW_CONCRETE) {
            b.set(x + 1, 3, z, Blocks.WHITE_CARPET);
            b.set(x + 2, 3, z + 1, Blocks.WHITE_CARPET);
        }
        b.set(x + 3, 1, z, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true));
    }

    // ================================================================ Planter
    static void planter(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1;
        lot(b, d, Blocks.STONE, Blocks.GRASS_BLOCK, 3);
        for (int z = 4; z <= D; z += 3) b.set(1, 1, z, Deco.persistentLeaves(Blocks.AZALEA_LEAVES));
        b.set(0, 1, 3, Blocks.POPPY);
        b.set(2, 1, 3, Blocks.DANDELION);
        Deco.streetLamp(b, 1, 1, 1, Direction.SOUTH, Blocks.POLISHED_BLACKSTONE_WALL, 4);
        b.set(0, 1, D, Blocks.ROSE_BUSH);
    }

    // ================================================================ Billboard
    static void billboard(Builder b, CasinoDesign d) {
        int W = d.width - 1, H = d.height - 1;
        lot(b, d, Blocks.STONE, Blocks.GRASS_BLOCK, 2);
        // Two posts hold a 14 x 14 panel; each ad is two short words that fit the panel.
        for (int x : new int[]{3, W - 3}) b.fill(x, 1, 3, x, 4, 3, Blocks.POLISHED_BLACKSTONE_WALL);
        b.fill(0, 5, 3, W, H - 1, 3, Blocks.BLACK_CONCRETE);
        int kind = b.rnd.nextInt(6);
        String[][] ads = {{"777", "WIN"}, {"BIG", "WIN"}, {"BAR", "$5"}, {"ACE", "BET"}, {"WIN", "$$$"}, {"EAT", "24H"}};
        String[][] colors = {{"red", "yellow"}, {"yellow", "green"}, {"cyan", "pink"}, {"green", "white"}, {"yellow", "green"}, {"pink", "cyan"}};
        Block back = new Block[]{Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.MAGENTA_CONCRETE}[kind];
        b.fill(0, 5, 2, W, H - 1, 2, back);
        BlockState border = neon(colors[kind][1]).defaultBlockState();
        for (int x = 0; x <= W; x++) {
            if (x % 2 == 0) b.set(x, 5, 2, border);
            if (x % 2 == 1) b.set(x, H - 1, 2, border);
        }
        for (int y = 5; y <= H - 1; y++) {
            if (y % 2 == 0) b.set(0, y, 2, border);
            if (y % 2 == 1) b.set(W, y, 2, border);
        }
        b.centeredText(ads[kind][0], (W + 1) / 2, H - 3, 1, inks(colors[kind][0]), 1);
        b.centeredText(ads[kind][1], (W + 1) / 2, H - 9, 1, inks(colors[kind][1]), 1);
        b.fill(0, H, 2, W, H, 3, Builder.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        for (int x = 2; x <= W - 2; x += 4) b.set(x, 4, 1, Builder.facing(Blocks.END_ROD, Direction.UP)); // spotlights
    }

    // ================================================================ Hotel tower
    static void hotel(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 6, ROOF = 38;
        lot(b, d, Blocks.STONE_BRICKS, Blocks.SMOOTH_QUARTZ, F);
        // Drop-off: canopy, valet and a taxi
        b.fill(11, 0, 0, 22, 0, F - 1, Blocks.POLISHED_ANDESITE);
        for (int x : new int[]{11, 22}) b.fill(x, 1, 1, x, 5, 1, Blocks.WHITE_CONCRETE);
        b.fill(10, 6, 0, 23, 6, F - 1, Blocks.WHITE_CONCRETE);
        b.fill(10, 6, 0, 23, 6, 0, neon("white"));
        car(b, 2, 2, Blocks.YELLOW_CONCRETE);
        b.npc(13, 1, 3, Direction.NORTH, NpcLook.VALET, NpcPose.WAVE);
        b.npc(20, 1, 4, Direction.WEST, NpcLook.BELLHOP, NpcPose.STAND);
        b.set(19, 1, 4, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(19, 2, 4, Blocks.BROWN_WOOL);
        Deco.palm(b, 2, 1, 4, 7);
        Deco.palm(b, W - 2, 1, 4, 8);
        b.npc(16, 1, 2, Direction.SOUTH, b.pick(TOURISTS), NpcPose.STAND);

        // Tower shell with glass bands
        b.walls(1, 1, F, W - 1, ROOF, D, Blocks.WHITE_CONCRETE.defaultBlockState());
        for (int f = 0; f <= 5; f++) {
            int y0 = f == 0 ? 1 : 8 + (f - 1) * 6 + 1;
            int y1 = f == 0 ? 6 : y0 + 3;
            for (int x = 2; x < W - 1; x++) if (x % 4 != 1) b.fill(x, y0 + (f == 0 ? 1 : 0), F, x, y1, F, Blocks.LIGHT_BLUE_STAINED_GLASS);
            for (int x = 2; x < W - 1; x++) if (x % 4 != 1) b.fill(x, y0, D, x, y1, D, Blocks.LIGHT_BLUE_STAINED_GLASS);
            for (int z = F + 1; z < D; z++) {
                if ((z - F) % 4 == 0) continue;
                b.fill(1, y0, z, 1, y1, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
                b.fill(W - 1, y0, z, W - 1, y1, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
        }
        // Floor slabs
        for (int f = 1; f <= 6; f++) {
            int y = 8 + (f - 1) * 6;
            b.fill(2, y, F + 1, W - 2, y, D - 1, Blocks.WHITE_CONCRETE);
        }
        b.air(13, 1, F, 20, 4, F);

        // Lobby
        for (int x = 2; x <= W - 2; x++) for (int z = F + 1; z <= D - 1; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE);
        b.fill(13, 0, F, 20, 0, 20, Blocks.RED_WOOL);
        b.fill(10, 1, 24, 23, 1, 24, Blocks.DARK_OAK_PLANKS);
        b.fill(10, 2, 24, 23, 2, 24, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.fill(10, 3, D - 1, 23, 6, D - 1, Blocks.DARK_OAK_PLANKS);
        b.centeredText("HOTEL", 17, 6, D - 2, new BlockState[]{ModBlocks.GILDED_BLOCK.defaultBlockState()}, 1);
        b.shopkeeper(16, 1, 25, Direction.NORTH, NpcLook.CONCIERGE, Shop.CONCIERGE);
        b.npc(12, 1, 25, Direction.NORTH, NpcLook.CONCIERGE, NpcPose.STAND);
        b.npc(20, 1, 25, Direction.NORTH, NpcLook.BELLHOP, NpcPose.WAVE);
        Deco.sofaWithGuests(b, 4, 1, 10, Direction.EAST, 4, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_TRAPDOOR, TOURISTS, 0.5);
        Deco.table(b, 6, 1, 12, Blocks.DARK_OAK_FENCE, Blocks.WHITE_CARPET);
        for (int z = 9; z <= 21; z += 2) b.machine(W - 2, 1, z, GameType.SLOTS, Direction.WEST, Blocks.DARK_OAK_SLAB, TOURISTS, 0.4);
        // Gift shop corner
        b.fill(3, 1, 22, 7, 1, 22, Blocks.BIRCH_PLANKS);
        b.fill(3, 2, 22, 7, 2, 22, Builder.slab(Blocks.BIRCH_SLAB, false));
        b.shopkeeper(5, 1, 23, Direction.NORTH, NpcLook.GIFT_CLERK, Shop.GIFT_SHOP);
        b.fill(2, 1, D - 1, 8, 3, D - 1, Blocks.BOOKSHELF);
        Deco.fountain(b, 14, 1, 13, Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_PILLAR);
        b.fill(14, 0, 13, 18, 0, 17, Blocks.PRISMARINE_BRICKS);
        for (int[] c : new int[][]{{2, F + 1}, {W - 2, F + 1}, {9, 24}, {24, 24}}) Deco.bigPlant(b, c[0], 1, c[1], Blocks.DECORATED_POT);
        for (int x = 6; x <= 26; x += 10) Furnish.chandelier(b, x, 8, 16, ModBlocks.GILDED_BLOCK);

        // Stairwell: a ladder up through every floor in the west corner of the corridor
        for (int y = 1; y <= ROOF; y++) {
            b.set(2, y, 19, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
        }
        b.set(1, 1, 19, Blocks.WHITE_CONCRETE);

        // Guest floors: two suites each side of the corridor on floors 1-4, Jose's penthouse on 5
        Block[] beds = {Blocks.RED_BED, Blocks.BLUE_BED, Blocks.WHITE_BED, Blocks.PURPLE_BED, Blocks.CYAN_BED};
        Block[] carpets = {Blocks.GRAY_WOOL, Blocks.BROWN_WOOL, Blocks.LIGHT_GRAY_WOOL, Blocks.BLUE_WOOL, Blocks.WHITE_WOOL};
        Hotels.elevator(b, 4, 0, 19);
        for (int f = 1; f <= 5; f++) {
            int y = 8 + (f - 1) * 6; // floor level of this story
            int top = y + 6;          // the ceiling slab
            Hotels.elevator(b, 4, y, 19);
            if (f == 5) {
                Hotels.penthouse(b, 2, W - 2, F + 1, D - 1, y, top);
                Hotels.elevator(b, 4, y, 19);
                for (int ly = y; ly < top; ly++) b.set(2, ly, 19, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
                Hotels.bossGate(b, 7, y + 1, 19, Direction.WEST, 20);
                continue;
            }
            b.fill(2, y + 1, 17, W - 2, top - 1, 17, Blocks.SMOOTH_QUARTZ);
            b.fill(2, y + 1, 21, W - 2, top - 1, 21, Blocks.SMOOTH_QUARTZ);
            b.fill(17, y + 1, F + 1, 17, top - 1, 16, Blocks.SMOOTH_QUARTZ);
            b.fill(17, y + 1, 22, 17, top - 1, D - 1, Blocks.SMOOTH_QUARTZ);
            for (int x = 2; x <= W - 2; x++) for (int z = 18; z <= 20; z++) b.set(x, y, z, z == 19 ? Blocks.RED_WOOL : Blocks.BLACK_WOOL);
            Hotels.elevator(b, 4, y, 19);
            for (int x = 7; x <= W - 2; x += 6) b.set(x, top, 19, Blocks.GLOWSTONE);
            Hotels.suite(b, 3, 16, 16, F + 1, y, top, beds[f % 5], carpets[f % 5], Blocks.SPRUCE_PLANKS, true);
            Hotels.suite(b, 18, W - 2, 16, F + 1, y, top, beds[(f + 1) % 5], carpets[(f + 2) % 5], Blocks.DARK_OAK_PLANKS, true);
            Hotels.suite(b, 3, 16, 22, D - 1, y, top, beds[(f + 2) % 5], carpets[(f + 1) % 5], Blocks.DARK_OAK_PLANKS, true);
            Hotels.suite(b, 18, W - 2, 22, D - 1, y, top, beds[(f + 3) % 5], carpets[(f + 3) % 5], Blocks.SPRUCE_PLANKS, true);
            Deco.bigPlant(b, W - 2, y + 1, 18, Blocks.DECORATED_POT);
            Deco.picture(b, 12, y + 3, 17, true, ModBlocks.GILDED_BLOCK, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA);
            Deco.picture(b, 27, y + 3, 21, true, ModBlocks.GILDED_BLOCK, Blocks.ORANGE_GLAZED_TERRACOTTA);
            b.set(2, y, 19, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            if (b.rnd.nextBoolean()) b.talker(W - 5, y + 1, 19, Direction.WEST, b.rnd.nextBoolean() ? NpcLook.MAID : NpcLook.BELLHOP, NpcPose.STAND, "staff");
        }

        // Rooftop pool deck
        b.fill(2, ROOF, F + 1, W - 2, ROOF, D - 1, Blocks.SMOOTH_SANDSTONE);
        b.set(2, ROOF, 19, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
        Hotels.elevator(b, 4, ROOF, 19);
        b.fill(1, ROOF + 1, F, W - 1, ROOF + 1, D, Blocks.WHITE_CONCRETE);
        b.air(2, ROOF + 1, F + 1, W - 2, ROOF + 1, D - 1);
        for (int x = 1; x <= W - 1; x++) {
            b.set(x, ROOF + 2, F, Blocks.GLASS_PANE);
            b.set(x, ROOF + 2, D, Blocks.GLASS_PANE);
        }
        for (int z = F; z <= D; z++) {
            b.set(1, ROOF + 2, z, Blocks.GLASS_PANE);
            b.set(W - 1, ROOF + 2, z, Blocks.GLASS_PANE);
        }
        // A raised pool on the roof slab, so nothing hangs into the penthouse below
        b.fill(8, ROOF + 1, 12, 25, ROOF + 1, 24, Blocks.SMOOTH_QUARTZ);
        // A glass bottom, so the penthouse looks up into the pool (and water can't drip through)
        b.fill(9, ROOF, 13, 24, ROOF, 23, Blocks.LIGHT_BLUE_STAINED_GLASS);
        b.fill(9, ROOF + 1, 13, 24, ROOF + 1, 23, Blocks.WATER);
        for (int x = 8; x <= 25; x += 17) for (int z = 15; z <= 21; z += 3) b.set(x, ROOF + 1, z, Blocks.SEA_LANTERN);
        b.npc(13, ROOF + 1, 16, Direction.EAST, NpcLook.GUEST_SWIMSUIT, NpcPose.STAND);
        b.npc(19, ROOF + 1, 20, Direction.WEST, NpcLook.GUEST_TRUNKS, NpcPose.CHEER);
        for (int x = 9; x <= 24; x += 3) {
            b.set(x, ROOF + 1, 26, Builder.stair(Blocks.BIRCH_STAIRS, Direction.SOUTH, false));
            b.set(x, ROOF + 1, 27, Builder.slab(Blocks.BIRCH_SLAB, false));
            if (b.rnd.nextBoolean()) b.npc(x, ROOF + 1, 26, Direction.NORTH, b.rnd.nextBoolean() ? NpcLook.GUEST_SWIMSUIT : NpcLook.GUEST_TRUNKS, NpcPose.SIT);
        }
        b.fill(4, ROOF + 1, 29, 12, ROOF + 1, 29, Blocks.BAMBOO_MOSAIC);
        b.fill(4, ROOF + 2, 29, 12, ROOF + 2, 29, Builder.slab(Blocks.BAMBOO_MOSAIC_SLAB, false));
        b.shopkeeper(8, ROOF + 1, 30, Direction.NORTH, NpcLook.MIXOLOGIST, Shop.CLUB_BAR);
        b.npc(26, ROOF + 1, 10, Direction.WEST, NpcLook.LIFEGUARD, NpcPose.STAND);
        for (int[] c : new int[][]{{3, 8}, {W - 3, 8}, {3, D - 2}, {W - 3, D - 2}}) Deco.bigPlant(b, c[0], ROOF + 1, c[1], Blocks.DECORATED_POT);
        // Rooftop sign
        b.fill(6, ROOF + 2, F, 27, H - 1, F, Blocks.BLACK_CONCRETE);
        b.centeredText("HOTEL", 17, H - 1, F - 1, inks("white"), 1);
        for (int x = 6; x <= 27; x++) b.set(x, H, F, x % 2 == 0 ? neon("yellow") : Blocks.BLACK_CONCRETE);

        b.lightFill(2, 2, F + 1, W - 2, ROOF + 3, D - 1, 4, 13);
        b.lightFill(0, 2, 0, W, 4, F - 1, 6, 12);
    }

    /** A bar counter running along z at column x; staff at x - 1 (toward the wall), stools at x + 1. */
    static void barAlongZ(Builder b, int x, int z1, int z2, int y, Block counter, Block top, Block stool, List<NpcLook> guests, NpcLook staff, Shop shop) {
        for (int z = z1; z <= z2; z++) {
            b.set(x, y, z, counter);
            b.set(x, y + 1, z, Builder.slab(top, false));
            if ((z - z1) % 2 == 1) {
                b.set(x + 1, y, z, Builder.slab(stool, false));
                if (b.rnd.nextInt(3) > 0) b.npc(x + 1, y, z, Direction.WEST, b.pick(guests), b.rnd.nextBoolean() ? NpcPose.SIT : NpcPose.DRINK);
            }
            b.set(x - 2, y, z, Builder.facing(Blocks.BARREL, Direction.EAST));
            b.set(x - 2, y + 1, z, (z % 2 == 0) ? Blocks.BREWING_STAND.defaultBlockState() : Builder.lit(Blocks.CANDLE, 2));
        }
        b.shopkeeper(x - 1, y, (z1 + z2) / 2, Direction.EAST, staff, shop);
    }

    // ================================================================ Nightclub
    static void nightclub(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 6, CEIL = 10;
        lot(b, d, Blocks.STONE, Blocks.BLACK_CONCRETE, F);
        shell(b, 0, F, W, D, CEIL, Blocks.BLACK_CONCRETE, Blocks.BLACK_CONCRETE);
        b.fill(0, 1, F, W, CEIL + 1, F, Blocks.BLACK_CONCRETE);
        storefront(b, W, F - 1, 7, "CLUB NEON", 0xFF40C0, "Nightclub - DJ all night", 0x40E0FF);
        Deco.neonStrip(b, 0, W, 0, F - 1, "purple", "pink"); // in the pavement, so the doorway stays clear
        b.air(13, 1, F, 16, 3, F);
        for (int x = 0; x <= W; x++) b.set(x, H, F, x % 2 == 0 ? neon("pink") : Blocks.BLACK_CONCRETE);
        // Queue outside
        Deco.rope(b, 18, 1, 2, 10, true);
        b.npc(17, 1, 4, Direction.WEST, NpcLook.BOUNCER, NpcPose.STAND);
        b.npc(12, 1, 4, Direction.EAST, NpcLook.BOUNCER, NpcPose.STAND);
        for (int x = 19; x <= W - 1; x += 2) b.npc(x, 1, 3, Direction.WEST, b.pick(CLUB), b.rnd.nextBoolean() ? NpcPose.STAND : NpcPose.SMOKE);

        // Inside
        b.fill(1, 0, F + 1, W - 1, 0, D - 1, Blocks.BLACK_CONCRETE);
        for (int x = 8; x <= 21; x++) for (int z = 12; z <= 21; z++) b.set(x, 0, z, ModBlocks.DANCE_FLOOR);
        b.fill(9, 1, 23, 20, 1, D - 1, Blocks.BLACK_CONCRETE);
        Deco.djBooth(b, 14, 2, 25, Direction.NORTH, Blocks.BLACK_CONCRETE);
        b.set(14, 2, 24, neon("cyan"));
        for (int x : new int[]{9, 20}) {
            b.fill(x, 2, 23, x, 5, 23, Blocks.NOTE_BLOCK);
            b.set(x, 6, 23, neon("white"));
        }
        String[] tones = {"pink", "cyan", "purple", "yellow", "green", "blue"};
        for (int x = 2; x < W; x += 3) for (int z = F + 2; z < D; z += 3) b.set(x, CEIL, z, neon(tones[(x + z) % tones.length]));
        for (int x = 8; x <= 21; x += 2)
            for (int z = 12; z <= 21; z += 2)
                if (b.rnd.nextInt(4) > 0) b.npc(x, 1, z, Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(b.rnd.nextLong())),
                        b.pick(CLUB), switch (b.rnd.nextInt(4)) { case 0 -> NpcPose.BOUNCE; case 1 -> NpcPose.CHEER; default -> NpcPose.DANCE; });
        // Go-go poles
        int[][] goGo = {{5, 23}, {24, 12}};
        for (int i = 0; i < goGo.length; i++) {
            int[] c = goGo[i];
            b.fill(c[0] - 1, 1, c[1] - 1, c[0] + 1, 1, c[1] + 1, neon("purple"));
            Deco.pole(b, c[0], 2, CEIL - 1, c[1]);
            // Same swimsuits as the lounge's dancers.
            b.npc(c[0], 2, c[1], Direction.NORTH, i == 0 ? NpcLook.GO_GO_DANCER : DANCERS.get(b.rnd.nextInt(DANCERS.size())), NpcPose.POLE);
        }
        // Bar along the west wall
        barAlongZ(b, 3, 10, 20, 1, Blocks.BLACK_CONCRETE, Blocks.POLISHED_BLACKSTONE_SLAB, Blocks.CRIMSON_SLAB, CLUB, NpcLook.MIXOLOGIST, Shop.CLUB_BAR);
        // VIP booths along the east wall
        b.fill(25, 1, 15, W - 1, 1, D - 2, Blocks.PURPLE_CONCRETE);
        for (int z = 16; z <= D - 3; z += 4) {
            Deco.sofaWithGuests(b, W - 1, 2, z + 2, Direction.WEST, 3, Blocks.CRIMSON_STAIRS, null, CLUB, 0.7);
            Deco.table(b, 26, 2, z + 1, Blocks.CRIMSON_FENCE, Blocks.MAGENTA_CARPET);
        }
        Deco.rope(b, 24, 1, 15, D - 16, false);
        b.npc(24, 1, 14, Direction.WEST, NpcLook.BOUNCER, NpcPose.STAND);
        // Coat check and restroom by the door
        b.fill(1, 1, F + 3, 6, 1, F + 3, Blocks.POLISHED_BLACKSTONE);
        b.npc(3, 1, F + 1, Direction.SOUTH, NpcLook.GIFT_CLERK, NpcPose.STAND);
        b.fill(22, 1, F + 1, 22, CEIL - 1, F + 5, Blocks.BLACK_CONCRETE);
        b.fill(22, 1, F + 5, W - 1, CEIL - 1, F + 5, Blocks.BLACK_CONCRETE);
        b.air(22, 1, F + 2, 22, 2, F + 3);
        Deco.restroom(b, 23, F + 1, W - 1, F + 4, 1, CEIL - 1, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE);
        for (int x : new int[]{7, 22}) b.npc(x, 1, 22, Direction.NORTH, b.pick(CLUB), NpcPose.SMOKE);
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 5, 11);
    }

    // ================================================================ Velvet Lounge (gentlemen's club)
    static void lounge(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 6, CEIL = 9;
        lot(b, d, Blocks.STONE, Blocks.BLACK_CONCRETE, F);
        shell(b, 0, F, W, D, CEIL, Blocks.BLACK_CONCRETE, Blocks.BLACK_CONCRETE);
        b.fill(0, 1, F, W, CEIL + 1, F, Blocks.PURPLE_TERRACOTTA);
        storefront(b, W, F - 1, 7, "VELVET LOUNGE", 0xFF60C0, "Gentlemen's Club - 21+", 0xC080FF);
        b.air(12, 1, F, 15, 3, F);
        // Canopy and door staff
        b.fill(10, 4, 1, 17, 4, F - 2, Blocks.MAGENTA_WOOL);
        b.fill(10, 1, 1, 10, 3, 1, Blocks.POLISHED_BLACKSTONE_WALL);
        b.fill(17, 1, 1, 17, 3, 1, Blocks.POLISHED_BLACKSTONE_WALL);
        b.fill(12, 0, 0, 15, 0, F, Blocks.RED_WOOL);
        b.npc(11, 1, 4, Direction.NORTH, NpcLook.BOUNCER, NpcPose.STAND);
        b.npc(16, 1, 4, Direction.NORTH, NpcLook.BOUNCER, NpcPose.STAND);
        Deco.rope(b, 18, 1, 3, 9, true);
        for (int x = 19; x < W; x += 3) b.npc(x, 1, 2, Direction.WEST, b.pick(LOUNGE_GUESTS), NpcPose.STAND);

        // Interior: red carpet, dim pink light
        for (int x = 1; x < W; x++) for (int z = F + 1; z < D; z++) b.set(x, 0, z, (x + z) % 5 == 0 ? Blocks.MAGENTA_WOOL : Blocks.RED_WOOL);
        // Stage with runway and three poles
        b.fill(9, 1, 19, 18, 1, D - 2, Blocks.POLISHED_BLACKSTONE);
        b.fill(12, 1, 12, 15, 1, 18, Blocks.POLISHED_BLACKSTONE);
        b.fill(9, 0, 19, 18, 0, D - 2, Blocks.BLACK_CONCRETE);
        Deco.neonStrip(b, 9, 18, 1, 18, "pink", "purple");
        b.fill(9, 2, D - 1, 18, CEIL - 1, D - 1, Blocks.RED_WOOL);
        int[][] poles = {{13, 14}, {11, 22}, {16, 22}};
        for (int i = 0; i < poles.length; i++) {
            Deco.pole(b, poles[i][0], 2, CEIL - 1, poles[i][1]);
            b.npc(poles[i][0], 2, poles[i][1], Direction.NORTH, DANCERS.get(i % DANCERS.size()), NpcPose.POLE);
        }
        for (int x = 9; x <= 18; x += 3) b.set(x, CEIL, 22, neon("pink"));
        // Seating around the runway
        for (int z = 11; z <= 18; z += 2) {
            b.set(10, 1, z, Builder.stair(Blocks.CRIMSON_STAIRS, Direction.WEST, false));
            b.set(17, 1, z, Builder.stair(Blocks.CRIMSON_STAIRS, Direction.EAST, false));
            if (b.rnd.nextInt(3) > 0) b.npc(10, 1, z, Direction.EAST, b.pick(LOUNGE_GUESTS), b.rnd.nextBoolean() ? NpcPose.SIT : NpcPose.CHEER);
            if (b.rnd.nextInt(3) > 0) b.npc(17, 1, z, Direction.WEST, b.pick(LOUNGE_GUESTS), b.rnd.nextBoolean() ? NpcPose.SIT : NpcPose.CHEER);
        }
        for (int x = 11; x <= 16; x++) {
            b.set(x, 1, 10, Builder.stair(Blocks.CRIMSON_STAIRS, Direction.NORTH, false));
            if (b.rnd.nextInt(2) == 0) b.npc(x, 1, 10, Direction.SOUTH, b.pick(LOUNGE_GUESTS), NpcPose.SIT);
        }
        // Bar on the west wall
        barAlongZ(b, 3, 9, 20, 1, Blocks.DARK_OAK_PLANKS, Blocks.POLISHED_BLACKSTONE_SLAB, Blocks.CRIMSON_SLAB, LOUNGE_GUESTS, NpcLook.BARTENDER, Shop.BAR);
        // Private booths on the east wall, behind curtains
        for (int z = F + 2; z + 4 <= D - 1; z += 5) {
            b.fill(20, 1, z, 20, CEIL - 1, z + 4, Blocks.MAGENTA_WOOL);
            b.fill(20, 1, z, W - 1, CEIL - 1, z, Blocks.MAGENTA_WOOL);
            b.fill(20, 1, z + 4, W - 1, CEIL - 1, z + 4, Blocks.MAGENTA_WOOL);
            b.air(20, 1, z + 1, 20, 3, z + 2);
            Deco.sofa(b, W - 1, 1, z + 3, Direction.WEST, 3, Blocks.CRIMSON_STAIRS, null);
            Deco.table(b, 23, 1, z + 2, Blocks.CRIMSON_FENCE, Blocks.BLACK_CARPET);
            b.set(23, 3, z + 2, Builder.lit(Blocks.PINK_CANDLE, 2));
            b.npc(W - 1, 1, z + 2, Direction.WEST, b.pick(LOUNGE_GUESTS), NpcPose.SIT);
            b.npc(24, 1, z + 1, Direction.EAST, DANCERS.get(b.rnd.nextInt(DANCERS.size())), NpcPose.LOUNGE);
            b.set(22, CEIL - 1, z + 2, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true));
        }
        // Restroom at the back-left
        b.fill(1, 1, 22, 7, CEIL - 1, 22, Blocks.BLACK_CONCRETE);
        b.air(4, 1, 22, 5, 2, 22);
        Deco.restroom(b, 1, 23, 7, D - 1, 1, CEIL - 1, Blocks.BLACK_CONCRETE, Blocks.MAGENTA_CONCRETE);
        for (int x = 3; x < W; x += 4) b.set(x, CEIL, F + 3, neon("pink"));
        b.npc(14, 1, F + 2, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND);
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 5, 10);
    }

    // ================================================================ Lucky Pour bar
    static void bar(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 5, CEIL = 7;
        lot(b, d, Blocks.STONE, Blocks.SPRUCE_PLANKS, F);
        shell(b, 0, F, W, D, CEIL, Blocks.BRICKS, Blocks.SPRUCE_PLANKS);
        b.fill(0, CEIL + 1, F, W, CEIL + 1, F, Blocks.BRICKS);
        storefront(b, W, F - 1, 6, "LUCKY POUR", 0xFF3030, "Bar - Cold Beer - Shots", 0xFFD040);
        for (int x = 2; x < W - 1; x++) if (x % 4 != 0 && (x < 9 || x > 12)) b.fill(x, 2, F, x, 4, F, Blocks.YELLOW_STAINED_GLASS_PANE);
        b.doubleDoor(10, 1, F, Blocks.SPRUCE_DOOR, Direction.NORTH, Blocks.BRICKS);
        // Patio
        for (int x : new int[]{3, 17}) {
            Deco.diningSet(b, x, 1, 2, Blocks.SPRUCE_FENCE, Blocks.RED_CARPET, Blocks.SPRUCE_STAIRS, TOURISTS, 0.4);
            b.set(x, 3, 2, Blocks.SPRUCE_FENCE);
            b.fill(x - 1, 4, 1, x + 1, 4, 3, Blocks.RED_WOOL);
        }
        // Inside
        for (int x = 1; x < W; x++) for (int z = F + 1; z < D; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
        Palette pal = new Palette(Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.BRICKS, Blocks.BRICKS, Blocks.DARK_OAK_PLANKS,
                Blocks.SPRUCE_PLANKS, Blocks.LANTERN, Blocks.GLASS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.SPRUCE_SLAB,
                Blocks.RED_WOOL, Blocks.DARK_OAK_PLANKS, Blocks.IRON_BARS, Blocks.POTTED_FERN, TOURISTS, NpcLook.BARTENDER, NpcLook.CASHIER,
                NpcLook.BARTENDER, List.of(NpcLook.FIDDLER));
        Furnish.bar(b, 4, 15, 1, D - 3, Direction.NORTH, pal, Shop.BAR);
        b.fill(4, 3, D - 1, 15, 4, D - 1, Blocks.BOOKSHELF);
        // Booths on the west wall, pool table, darts, jukebox, TV
        for (int z = F + 2; z <= 13; z += 4) {
            Deco.sofaWithGuests(b, 2, 1, z, Direction.SOUTH, 2, Blocks.DARK_OAK_STAIRS, null, TOURISTS, 0.5);
            Deco.table(b, 1, 1, z + 1, Blocks.DARK_OAK_FENCE, Blocks.BROWN_CARPET);
            Deco.table(b, 2, 1, z + 1, Blocks.DARK_OAK_FENCE, Blocks.BROWN_CARPET);
            Deco.sofaWithGuests(b, 1, 1, z + 2, Direction.NORTH, 2, Blocks.DARK_OAK_STAIRS, null, TOURISTS, 0.5);
        }
        Deco.poolTable(b, 12, 1, 9, true);
        b.npc(16, 1, 10, Direction.WEST, b.pick(TOURISTS), NpcPose.STAND);
        b.set(W, 3, 9, Blocks.TARGET);
        b.npc(W - 3, 1, 9, Direction.EAST, b.pick(TOURISTS), NpcPose.CHEER);
        b.set(W - 1, 1, F + 1, Blocks.JUKEBOX);
        Deco.tv(b, 10, 4, F + 1, true, Blocks.GREEN_CONCRETE);
        for (int z = 13; z <= 15; z += 2) b.machine(W - 1, 1, z, GameType.VIDEO_POKER, Direction.WEST, Blocks.SPRUCE_SLAB, TOURISTS, 0.5);
        for (int x = 3; x < W; x += 5) b.set(x, CEIL - 1, 12, Builder.hangingLantern(Blocks.LANTERN));
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 5, 12);
    }

    // ================================================================ Dispensary
    static void dispensary(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 5, CEIL = 6;
        lot(b, d, Blocks.STONE, Blocks.SMOOTH_QUARTZ, F);
        shell(b, 0, F, W, D, CEIL, Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE);
        b.fill(1, 4, F, W - 1, CEIL + 1, F, Blocks.BLACK_CONCRETE);
        b.fill(0, CEIL + 1, F, W, CEIL + 1, F, neon("green"));
        storefront(b, W, F - 1, 5, "GREEN LEAF", 0x50F060, "Dispensary - 21+", 0xFFFFFF);
        // Storefront glass and door
        for (int x = 1; x < W; x++) if (x < 8 || x > 11) b.fill(x, 1, F, x, 3, F, Blocks.LIME_STAINED_GLASS_PANE);
        b.connectedLine(1, 1, F, 7, true, Blocks.LIME_STAINED_GLASS_PANE);
        b.connectedLine(12, 1, F, 7, true, Blocks.LIME_STAINED_GLASS_PANE);
        for (int y = 2; y <= 3; y++) {
            b.connectedLine(1, y, F, 7, true, Blocks.LIME_STAINED_GLASS_PANE);
            b.connectedLine(12, y, F, 7, true, Blocks.LIME_STAINED_GLASS_PANE);
        }
        b.doubleDoor(9, 1, F, Blocks.BIRCH_DOOR, Direction.NORTH, Blocks.WHITE_CONCRETE);
        // Planters out front
        for (int x : new int[]{2, 5, 14, 17}) {
            b.set(x, 1, 2, Blocks.MOSS_BLOCK);
            b.set(x, 2, 2, Blocks.LARGE_FERN.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF,
                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
            b.set(x, 3, 2, Blocks.LARGE_FERN.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF,
                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        }
        b.npc(7, 1, 3, Direction.NORTH, NpcLook.GUEST_STONER, NpcPose.SMOKE);
        b.npc(12, 1, 2, Direction.WEST, NpcLook.SECURITY, NpcPose.STAND);

        // Interior
        for (int x = 1; x < W; x++) for (int z = F + 1; z < D; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.BIRCH_PLANKS);
        BlockState crop = ModBlocks.CANNABIS_CROP.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE);
        // Grow cases along both side walls: plants under glass
        for (int z = F + 2; z <= D - 6; z++) {
            for (int x : new int[]{1, W - 1}) {
                b.set(x, 0, z, Blocks.FARMLAND);
                b.set(x, 1, z, crop);
                b.set(x, 2, z, Blocks.GLASS);
                b.set(x, 3, z, Blocks.SEA_LANTERN);
            }
            b.set(2, 1, z, Blocks.GLASS);
            b.set(W - 2, 1, z, Blocks.GLASS);
            b.set(2, 2, z, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
            b.set(W - 2, 2, z, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }
        // Waiting area by the door
        Deco.sofaWithGuests(b, 6, 1, F + 3, Direction.EAST, 3, Blocks.BIRCH_STAIRS, null, List.of(NpcLook.GUEST_STONER, NpcLook.GUEST_CASUAL, NpcLook.GUEST_BIKER), 0.6);
        Deco.table(b, 7, 1, F + 4, Blocks.BIRCH_FENCE, Blocks.LIME_CARPET);
        Deco.plant(b, 13, 1, F + 2);
        // Counter with two budtenders
        int cz = D - 5;
        for (int x = 4; x <= W - 4; x++) {
            b.set(x, 1, cz, Blocks.GLASS);
            b.set(x, 2, cz, Builder.slab(Blocks.BIRCH_SLAB, false));
        }
        b.set(6, 3, cz, Blocks.POTTED_FERN);
        b.set(13, 3, cz, Blocks.POTTED_BAMBOO);
        b.shopkeeper(7, 1, cz + 1, Direction.NORTH, NpcLook.BUDTENDER, Shop.DISPENSARY);
        b.shopkeeper(12, 1, cz + 1, Direction.NORTH, NpcLook.BUDTENDER, Shop.DISPENSARY);
        b.npc(7, 1, cz - 2, Direction.SOUTH, NpcLook.GUEST_STONER, NpcPose.STAND);
        b.npc(12, 1, cz - 2, Direction.SOUTH, b.pick(TOURISTS), NpcPose.STAND);
        // Back shelves: jars (decorated pots and green glass), a menu board
        for (int x = 3; x <= W - 3; x++) {
            b.set(x, 1, D - 1, Builder.facing(Blocks.BARREL, Direction.NORTH));
            b.set(x, 2, D - 1, x % 2 == 0 ? Blocks.DECORATED_POT.defaultBlockState() : Blocks.GREEN_STAINED_GLASS.defaultBlockState());
            b.set(x, 3, D - 1, Builder.slab(Blocks.BIRCH_SLAB, false));
        }
        b.fill(6, 4, D, 13, 5, D, Blocks.BLACK_CONCRETE);
        Deco.neonStrip(b, 6, 13, 4, D - 1, "green", "white");
        Deco.neonStrip(b, 1, W - 1, CEIL - 1, F + 1, "green");
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 4, 13);
    }

    // ================================================================ Smoke shop
    static void smokeShop(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 4, CEIL = 5;
        lot(b, d, Blocks.STONE, Blocks.POLISHED_DEEPSLATE, F);
        shell(b, 0, F, W, D, CEIL, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES);
        b.fill(0, 4, F, W, CEIL + 1, F, Blocks.BLACK_CONCRETE);
        storefront(b, W, F - 1, 5, "SMOKE & VAPE", 0xC060FF, "Liquor - Lighters - Cigars", 0x40E0FF);
        for (int y = 1; y <= 3; y++) {
            b.connectedLine(1, y, F, 5, true, Blocks.PURPLE_STAINED_GLASS_PANE);
            b.connectedLine(W - 5, y, F, 5, true, Blocks.PURPLE_STAINED_GLASS_PANE);
        }
        b.doubleDoor(7, 1, F, Blocks.DARK_OAK_DOOR, Direction.NORTH, Blocks.DEEPSLATE_BRICKS);
        b.npc(3, 1, 2, Direction.EAST, NpcLook.GUEST_BIKER, NpcPose.SMOKE);
        b.npc(12, 1, 1, Direction.WEST, b.pick(TOURISTS), NpcPose.SMOKE);

        for (int x = 1; x < W; x++) for (int z = F + 1; z < D; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DARK_OAK_PLANKS);
        // Glass display counter
        int cz = D - 4;
        for (int x = 3; x <= W - 3; x++) {
            b.set(x, 1, cz, x % 2 == 0 ? Blocks.CYAN_STAINED_GLASS : Blocks.PURPLE_STAINED_GLASS);
            b.set(x, 2, cz, Builder.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        }
        b.set(4, 3, cz, Blocks.BREWING_STAND);
        b.set(W - 4, 3, cz, Builder.lit(Blocks.PURPLE_CANDLE, 3));
        b.shopkeeper((W + 1) / 2, 1, cz + 1, Direction.NORTH, NpcLook.SMOKE_CLERK, Shop.SMOKE_SHOP);
        // Back wall: shelves of colored vapes
        String[] tones = {"pink", "cyan", "yellow", "green", "purple", "orange"};
        for (int x = 2; x <= W - 2; x++) {
            b.set(x, 1, D - 1, Builder.facing(Blocks.BARREL, Direction.NORTH));
            b.set(x, 2, D - 1, neon(tones[x % tones.length]));
            b.set(x, 3, D - 1, Builder.slab(Blocks.DARK_OAK_SLAB, false));
        }
        // Side walls: hookahs, a cigar humidor and a drinks fridge
        for (int z = F + 2; z < cz - 1; z += 2) {
            b.set(1, 1, z, Blocks.DARK_OAK_PLANKS);
            b.set(1, 2, z, Blocks.BREWING_STAND);
            b.set(W - 1, 1, z, Blocks.IRON_BLOCK);
            b.set(W - 1, 2, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
            b.set(W - 1, 1, z + 1, Blocks.IRON_BLOCK);
            b.set(W - 1, 2, z + 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        b.npc(6, 1, F + 4, Direction.WEST, NpcLook.GUEST_STONER, NpcPose.STAND);
        b.npc(9, 1, cz - 1, Direction.SOUTH, b.pick(TOURISTS), NpcPose.STAND);
        Deco.neonStrip(b, 1, W - 1, CEIL - 1, D - 1, "purple", "cyan");
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 4, 12);
    }

    // ================================================================ Wedding chapel
    static void chapel(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 4, CEIL = 9;
        lot(b, d, Blocks.STONE, Blocks.QUARTZ_BLOCK, F);
        shell(b, 0, F, W, D, CEIL, Blocks.WHITE_CONCRETE, Blocks.QUARTZ_BLOCK);
        // Gabled roof running front to back
        for (int i = 0; i <= W / 2; i++) {
            for (int z = F; z <= D; z++) {
                b.set(i, CEIL + 1 + i, z, Builder.stair(Blocks.QUARTZ_STAIRS, Direction.EAST, false));
                b.set(W - i, CEIL + 1 + i, z, Builder.stair(Blocks.QUARTZ_STAIRS, Direction.WEST, false));
            }
            if (i > 0) {
                b.fill(i, CEIL + 1, F, i, CEIL + i, F, Blocks.WHITE_CONCRETE);
                b.fill(W - i, CEIL + 1, F, W - i, CEIL + i, F, Blocks.WHITE_CONCRETE);
                b.fill(i, CEIL + 1, D, i, CEIL + i, D, Blocks.WHITE_CONCRETE);
                b.fill(W - i, CEIL + 1, D, W - i, CEIL + i, D, Blocks.WHITE_CONCRETE);
            }
        }
        // Steeple and bell over the door
        int sx = W / 2;
        b.walls(sx - 1, CEIL + 1, F, sx + 2, H - 4, F + 3, Blocks.WHITE_CONCRETE.defaultBlockState());
        b.air(sx, CEIL + 1, F + 1, sx + 1, H - 4, F + 2);
        b.air(sx, H - 6, F, sx + 1, H - 5, F);
        b.air(sx, H - 6, F + 3, sx + 1, H - 5, F + 3);
        b.air(sx - 1, H - 6, F + 1, sx - 1, H - 5, F + 2);
        b.air(sx + 2, H - 6, F + 1, sx + 2, H - 5, F + 2);
        b.set(sx, H - 7, F + 1, Blocks.QUARTZ_BLOCK);
        b.set(sx, H - 6, F + 1, Blocks.BELL);
        b.fill(sx - 1, H - 3, F, sx + 2, H - 3, F + 3, Blocks.QUARTZ_BLOCK);
        b.fill(sx, H - 2, F + 1, sx + 1, H - 2, F + 2, Blocks.QUARTZ_BLOCK);
        b.set(sx, H - 1, F + 1, Blocks.END_ROD);
        b.set(sx, H, F + 1, Blocks.END_ROD);
        // Front: double door, LOVE in pink neon, a heart window
        b.doubleDoor(sx, 1, F, Blocks.BIRCH_DOOR, Direction.NORTH, Blocks.WHITE_CONCRETE);
        b.centeredText("LOVE", sx + 1, CEIL - 1, F - 1, inks("pink", "red"), 1);
        for (int x = sx - 1; x <= sx + 2; x++) b.set(x, 3, F - 1, Blocks.PINK_WOOL);
        // Front walk: arch of flowers, white carpet
        for (int z = 0; z < F; z++) b.fill(sx, 0, z, sx + 1, 0, z, Blocks.WHITE_WOOL);
        for (int y = 1; y <= 4; y++) {
            b.set(sx - 1, y, 1, Deco.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES));
            b.set(sx + 2, y, 1, Deco.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES));
        }
        b.fill(sx - 1, 4, 1, sx + 2, 4, 1, Deco.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES));
        b.npc(sx - 3, 1, 2, Direction.EAST, NpcLook.GUEST_BACHELORETTE, NpcPose.CHEER);
        b.npc(sx + 5, 1, 2, Direction.WEST, NpcLook.GUEST_TOURIST, NpcPose.STAND);

        // Interior: stained glass, pews, aisle and altar
        for (int x = 1; x < W; x++) for (int z = F + 1; z < D; z++) b.set(x, 0, z, Blocks.SMOOTH_QUARTZ);
        for (int z = F + 2; z < D - 1; z += 3) {
            for (int y = 3; y <= 6; y++) {
                b.set(0, y, z, y % 2 == 0 ? Blocks.PINK_STAINED_GLASS : Blocks.WHITE_STAINED_GLASS);
                b.set(W, y, z, y % 2 == 0 ? Blocks.PINK_STAINED_GLASS : Blocks.WHITE_STAINED_GLASS);
            }
        }
        for (int z = F + 1; z <= D - 4; z++) b.fill(sx, 0, z, sx + 1, 0, z, Blocks.RED_WOOL);
        List<NpcLook> family = List.of(NpcLook.GUEST_SUIT_NAVY, NpcLook.GUEST_RED_DRESS, NpcLook.GUEST_BLUE_DRESS, NpcLook.GUEST_TUXEDO,
                NpcLook.GUEST_BACHELORETTE, NpcLook.GUEST_HAWAIIAN, NpcLook.GUEST_SUIT_GREY);
        for (int z = F + 3; z <= D - 6; z += 2) {
            Deco.sofaWithGuests(b, sx - 2, 1, z, Direction.SOUTH, sx - 2, Blocks.BIRCH_STAIRS, null, family, 0.45);
            Deco.sofaWithGuests(b, W - 1, 1, z, Direction.SOUTH, W - 1 - (sx + 3) + 1, Blocks.BIRCH_STAIRS, null, family, 0.45);
            b.set(sx - 1, 1, z, Blocks.POTTED_ALLIUM);
            b.set(sx + 2, 1, z, Blocks.POTTED_PINK_TULIP);
        }
        // Altar platform
        b.fill(2, 1, D - 3, W - 2, 1, D - 1, Blocks.QUARTZ_BLOCK);
        b.fill(sx - 1, 1, D - 4, sx + 2, 1, D - 4, Builder.stair(Blocks.QUARTZ_STAIRS, Direction.NORTH, false));
        Deco.rug(b, sx - 2, D - 3, sx + 3, D - 1, 2, Blocks.WHITE_CARPET, Blocks.PINK_CARPET);
        for (int y = 2; y <= CEIL - 1; y++) {
            b.set(sx - 3, y, D - 1, Deco.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES));
            b.set(sx + 4, y, D - 1, Deco.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES));
        }
        b.fill(sx - 3, CEIL - 1, D - 1, sx + 4, CEIL - 1, D - 1, Deco.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES));
        b.fill(sx - 1, 5, D, sx + 2, 6, D, Blocks.PINK_STAINED_GLASS);
        b.set(2, 2, D - 1, Builder.lit(Blocks.WHITE_CANDLE, 4));
        b.set(W - 2, 2, D - 1, Builder.lit(Blocks.WHITE_CANDLE, 4));
        b.shopkeeper(sx, 2, D - 1, Direction.NORTH, NpcLook.OFFICIANT, Shop.CHAPEL);
        b.npc(sx, 2, D - 3, Direction.EAST, NpcLook.BRIDE, NpcPose.STAND);
        b.npc(sx + 1, 2, D - 3, Direction.WEST, NpcLook.GROOM, NpcPose.STAND);
        b.npc(W - 3, 2, D - 2, Direction.WEST, NpcLook.ROCK_CROONER, NpcPose.SING);
        b.set(W - 2, 2, D - 3, Blocks.NOTE_BLOCK);
        for (int z = F + 3; z < D; z += 4) b.set(sx, CEIL - 1, z, Builder.hangingLantern(Blocks.LANTERN));
        for (int z = F + 3; z < D; z += 4) b.set(sx + 1, CEIL - 1, z, Builder.hangingLantern(Blocks.LANTERN));
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 4, 13);
    }

    // ================================================================ Diner
    static void diner(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 5, CEIL = 5;
        lot(b, d, Blocks.STONE, Blocks.WHITE_CONCRETE, F);
        shell(b, 0, F, W, D, CEIL, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(0, 1, F, W, 1, F, Blocks.RED_CONCRETE);
        b.fill(0, 4, F, W, 4, F, Blocks.IRON_BLOCK);
        b.fill(0, CEIL + 1, F, W, CEIL + 1, F, Blocks.RED_CONCRETE);
        storefront(b, W, F - 1, 6, "DINER", 0xFFE040, "Burgers - Shakes - 24 Hours", 0x40E0FF);
        for (int y = 2; y <= 3; y++) {
            b.connectedLine(1, y, F, 7, true, Blocks.GLASS_PANE);
            b.connectedLine(W - 7, y, F, 7, true, Blocks.GLASS_PANE);
        }
        b.doubleDoor(9, 1, F, Blocks.IRON_DOOR, Direction.NORTH, Blocks.WHITE_CONCRETE);
        b.fill(7, 3, 1, 12, 3, F - 1, Blocks.RED_WOOL); // awning below the sign so the whole "EAT" shows
        Deco.diningSet(b, 3, 1, 2, Blocks.IRON_BARS, Blocks.WHITE_CARPET, Blocks.RED_NETHER_BRICK_STAIRS, TOURISTS, 0.5);
        Deco.diningSet(b, 16, 1, 2, Blocks.IRON_BARS, Blocks.WHITE_CARPET, Blocks.RED_NETHER_BRICK_STAIRS, TOURISTS, 0.5);

        for (int x = 1; x < W; x++) for (int z = F + 1; z < D; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE);
        // Booths along both side walls
        for (int z = F + 1; z <= F + 7; z += 3) {
            Deco.sofaWithGuests(b, 2, 1, z, Direction.SOUTH, 2, Blocks.RED_NETHER_BRICK_STAIRS, null, TOURISTS, 0.5);
            Deco.table(b, 1, 1, z + 1, Blocks.IRON_BARS, Blocks.WHITE_CARPET);
            Deco.table(b, 2, 1, z + 1, Blocks.IRON_BARS, Blocks.WHITE_CARPET);
            Deco.sofaWithGuests(b, 1, 1, z + 2, Direction.NORTH, 2, Blocks.RED_NETHER_BRICK_STAIRS, null, TOURISTS, 0.5);
            Deco.sofaWithGuests(b, W - 1, 1, z, Direction.SOUTH, 2, Blocks.RED_NETHER_BRICK_STAIRS, null, TOURISTS, 0.5);
            Deco.table(b, W - 1, 1, z + 1, Blocks.IRON_BARS, Blocks.WHITE_CARPET);
            Deco.table(b, W - 2, 1, z + 1, Blocks.IRON_BARS, Blocks.WHITE_CARPET);
            Deco.sofaWithGuests(b, W - 2, 1, z + 2, Direction.NORTH, 2, Blocks.RED_NETHER_BRICK_STAIRS, null, TOURISTS, 0.5);
        }
        // Counter with stools, the chef behind it
        int cz = D - 5;
        for (int x = 4; x <= W - 4; x++) {
            b.set(x, 1, cz, Blocks.RED_CONCRETE);
            b.set(x, 2, cz, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
            if (x % 2 == 0) {
                b.set(x, 1, cz - 1, Builder.slab(Blocks.RED_NETHER_BRICK_SLAB, false));
                if (b.rnd.nextInt(3) > 0) b.npc(x, 1, cz - 1, Direction.SOUTH, b.pick(TOURISTS), NpcPose.SIT);
            }
        }
        b.set(6, 3, cz, Blocks.CAKE);
        b.shopkeeper((W + 1) / 2, 1, cz + 1, Direction.NORTH, NpcLook.CHEF, Shop.FOOD);
        // Kitchen line on the back wall
        for (int x = 2; x <= W - 2; x++) {
            Block k = switch (x % 4) { case 0 -> Blocks.SMOKER; case 1 -> Blocks.FURNACE; case 2 -> Blocks.IRON_BLOCK; default -> Blocks.CAULDRON; };
            b.set(x, 1, D - 1, k == Blocks.SMOKER || k == Blocks.FURNACE ? Builder.facing(k, Direction.NORTH) : k.defaultBlockState());
            b.set(x, 3, D - 1, Builder.trapdoor(Blocks.IRON_TRAPDOOR, Direction.NORTH, true, false));
        }
        b.npc(4, 1, D - 2, Direction.SOUTH, NpcLook.CHEF, NpcPose.STAND);
        b.set(W - 1, 1, F + 10, Blocks.JUKEBOX);
        Deco.vending(b, 1, 1, F + 10, Direction.EAST, Blocks.RED_CONCRETE);
        Deco.neonStrip(b, 1, W - 1, CEIL - 1, F + 1, "pink", "cyan");
        b.lightFill(1, 2, F + 1, W - 1, CEIL - 1, D - 1, 4, 13);
    }

    // ================================================================ Back alley (black market)
    static void alley(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        b.air(0, 1, 0, W, H, D);
        b.fill(0, -CasinoDesign.FOUNDATION, 0, W, -1, D, Blocks.STONE);
        for (int x = 0; x <= W; x++)
            for (int z = 0; z <= D; z++) {
                int r = b.rnd.nextInt(10);
                b.set(x, 0, z, z < 4 ? ((x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE)
                        : r < 4 ? Blocks.ANDESITE : r < 7 ? Blocks.COBBLESTONE : r < 9 ? Blocks.GRAVEL : Blocks.MOSSY_COBBLESTONE);
            }
        // Brick walls on both sides and the back
        b.fill(0, 1, 4, 0, H - 2, D, Blocks.BRICKS);
        b.fill(W, 1, 4, W, H - 2, D, Blocks.BRICKS);
        b.fill(0, 1, D, W, H - 2, D, Blocks.BRICKS);
        for (int z = 4; z <= D; z++) {
            if (b.rnd.nextInt(4) == 0) b.set(0, 1 + b.rnd.nextInt(3), z, Blocks.CRACKED_STONE_BRICKS);
            if (b.rnd.nextInt(4) == 0) b.set(W, 1 + b.rnd.nextInt(3), z, Blocks.MOSSY_STONE_BRICKS);
        }
        // Graffiti
        Block[] paint = {Blocks.LIME_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE};
        for (int i = 0; i < 26; i++) {
            int z = 6 + b.rnd.nextInt(D - 8), y = 2 + b.rnd.nextInt(3);
            b.set(b.rnd.nextBoolean() ? 0 : W, y, z, paint[b.rnd.nextInt(paint.length)]);
        }
        b.centeredTextWest("BAD", W, 5, 12, new BlockState[]{Blocks.MAGENTA_CONCRETE.defaultBlockState()}, 1);
        // Fire escape ladders
        for (int y = 5; y <= H - 3; y++) b.set(W - 1, y, 8, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        b.fill(W - 2, 4, 7, W - 1, 4, 9, Blocks.IRON_TRAPDOOR.defaultBlockState());
        // Dumpsters, trash, a burn barrel
        for (int[] c : new int[][]{{1, 6}, {1, 7}}) {
            b.set(c[0], 1, c[1], Blocks.GREEN_TERRACOTTA);
            b.set(c[0], 2, c[1], Builder.trapdoor(Blocks.DARK_OAK_TRAPDOOR, Direction.EAST, false, false));
        }
        b.set(W - 1, 1, 12, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(W - 1, 1, 13, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(W - 1, 2, 13, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(1, 1, 11, Blocks.COMPOSTER);
        b.set(4, 1, 11, Blocks.CAULDRON);
        b.set(4, 2, 11, Blocks.CAMPFIRE);
        b.npc(3, 1, 10, Direction.SOUTH, NpcLook.GUEST_BIKER, NpcPose.SMOKE);
        b.npc(5, 1, 12, Direction.WEST, NpcLook.GUEST_LEATHER, NpcPose.STAND);
        // Chain-link fence with an open gate
        b.connectedLine(1, 1, 15, W - 1, true, Blocks.IRON_BARS);
        b.connectedLine(1, 2, 15, W - 1, true, Blocks.IRON_BARS);
        b.air(4, 1, 15, 5, 2, 15);
        b.set(4, 3, 15, Blocks.IRON_BARS);
        b.set(5, 3, 15, Blocks.IRON_BARS);
        b.npc(6, 1, 14, Direction.NORTH, NpcLook.BOUNCER, NpcPose.STAND);
        // The dealer's spot: crates, a work table, a lamp
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 2; y++) b.set(x, y, D - 1, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(1, 1, D - 2, Blocks.CHEST.defaultBlockState());
        b.set(W - 3, 1, D - 2, Blocks.SMITHING_TABLE);
        b.set(W - 2, 1, D - 2, Blocks.FLETCHING_TABLE);
        b.set(W - 1, 1, D - 2, Blocks.ANVIL);
        b.shopkeeper(4, 1, D - 3, Direction.NORTH, NpcLook.BLACK_MARKET_DEALER, Shop.BLACK_MARKET);
        b.talker(W - 3, 1, D - 4, Direction.NORTH, NpcLook.LOAN_SHARK, NpcPose.SMOKE, "loan_shark");
        b.set(W - 1, 4, D - 3, Blocks.SOUL_LANTERN);
        b.set(W - 1, 3, D - 3, Blocks.IRON_BARS);
        Deco.streetLamp(b, 1, 1, 9, Direction.EAST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        // Clotheslines across the top
        for (int z : new int[]{10, 17})
            for (int x = 1; x < W; x++)
                b.set(x, H - 3, z, Blocks.IRON_CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        b.set(3, H - 4, 10, Blocks.WHITE_WOOL);
        b.set(5, H - 4, 10, Blocks.LIGHT_BLUE_WOOL);
        b.set(6, H - 4, 17, Blocks.RED_WOOL);
        b.lightFill(1, 1, 4, W - 1, 3, D - 1, 4, 9);
    }
}
