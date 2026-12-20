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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

import static com.casinocraft.world.design.StripBuildings.TOURISTS;
import static com.casinocraft.world.design.StripBuildings.car;
import static com.casinocraft.world.design.StripBuildings.inks;
import static com.casinocraft.world.design.StripBuildings.lot;
import static com.casinocraft.world.design.StripBuildings.neon;
import static com.casinocraft.world.design.StripBuildings.shell;

/** The strip's side street (it leaves the boulevard, then turns into a back street) and the shops along it. */
final class SideStreet {
    private SideStreet() {}

    static final Block[] CAR_COLORS = {Blocks.YELLOW_CONCRETE, Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE,
            Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.PINK_CONCRETE};
    static final List<NpcLook> DINERS = List.of(NpcLook.GUEST_SUIT_NAVY, NpcLook.GUEST_SUIT_GREY, NpcLook.GUEST_RED_DRESS, NpcLook.GUEST_BLUE_DRESS,
            NpcLook.GUEST_TUXEDO, NpcLook.GUEST_GOLD_DRESS, NpcLook.GUEST_HIGH_ROLLER, NpcLook.GUEST_CASUAL, NpcLook.GUEST_TOURIST, NpcLook.GUEST_BLAZER, NpcLook.GUEST_PURPLE_DRESS, NpcLook.GUEST_POLO, NpcLook.GUEST_DENIM);

    static Block carColor(Builder b) {
        return CAR_COLORS[b.rnd.nextInt(CAR_COLORS.length)];
    }

    /** A car pointing along z: 2 wide (x), 4 long (z). Same look as {@link StripBuildings#car}. */
    static void carZ(Builder b, int x, int z, Block body) {
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 2; j++) {
                boolean wheel = i == 0 || i == 3;
                b.set(x + j, 1, z + i, wheel ? Blocks.BLACK_CONCRETE : body);
                if (i == 1 || i == 2) b.set(x + j, 2, z + i, Blocks.BLACK_STAINED_GLASS);
                else b.set(x + j, 2, z + i, Builder.slab(Blocks.SMOOTH_STONE_SLAB, false));
            }
        }
        if (body == Blocks.YELLOW_CONCRETE) {
            b.set(x, 3, z + 1, Blocks.WHITE_CARPET);
            b.set(x + 1, 3, z + 2, Blocks.WHITE_CARPET);
        }
        b.set(x, 1, z + 3, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
    }

    private static BlockState gilded() {
        return ModBlocks.GILDED_BLOCK.defaultBlockState();
    }

    private static BlockState lit(Block b) {
        return b.defaultBlockState().setValue(BlockStateProperties.LIT, true);
    }

    /** Checkered floor inside x1..x2, z1..z2. */
    private static void checker(Builder b, int x1, int z1, int x2, int z2, Block a, Block c) {
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) b.set(x, 0, z, (x + z) % 2 == 0 ? a : c);
    }

    /** Glass in the front wall at z between x1..x2, rows y1..y2. */
    private static void windows(Builder b, int x1, int x2, int y1, int y2, int z, Block pane) {
        for (int y = y1; y <= y2; y++) b.connectedLine(x1, y, z, x2 - x1 + 1, true, pane);
    }

    /** A framed double door at x, x+1 in the front wall at z; any gap around it is filled with `frame`. */
    private static void entrance(Builder b, int x, int z, Block door, Block frame) {
        b.doubleDoor(x, 1, z, door, Direction.NORTH, frame);
    }

    // ================================================================ The side street
    /**
     * Local coordinates: the street arrives from the boulevard at z = 0 (x 148..171), runs to the corner
     * and turns toward x = 0 as the back street (z 100..123). It's drawn by distance from the center
     * line, so the outside of the bend is rounded.
     */
    /** A pedestrian: some stroll and chat when clicked, the rest stand around. */
    private static void person(Builder b, int x, int y, int z, Direction dir) {
        int r = b.rnd.nextInt(10);
        String role = r % 3 == 0 ? "local" : "tourist";
        if (r < 4) b.walker(x, y, z, b.pick(TOURISTS), role, 3);
        else if (r < 6) b.talker(x, y, z, dir, b.pick(TOURISTS), walkPose(b), role);
        else b.npc(x, y, z, dir, b.pick(TOURISTS), walkPose(b));
    }

    static void street(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        final double cx = 159.5, cz = 111.5; // center lines: x = cx (z <= cz) and z = cz (x <= cx)
        for (int x = 0; x <= W; x++) {
            for (int z = 0; z <= D; z++) {
                double dist = distance(x, z, cx, cz);
                if (dist > 12) continue;
                b.air(x, 1, z, x, H, z);
                b.fill(x, -CasinoDesign.FOUNDATION, z, x, -1, z, Blocks.STONE);
                Block f;
                if (dist <= 0.6) f = Blocks.YELLOW_CONCRETE;
                else if (dist <= 7) f = (x * 7 + z * 13) % 11 == 0 ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE;
                else if (dist <= 8) f = Blocks.POLISHED_ANDESITE;
                else f = (x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE;
                b.set(x, 0, z, f);
            }
        }
        // Crosswalks: across the side street by the boulevard, and across the back street
        for (int z = 1; z <= 6; z++) for (int x = 153; x <= 166; x++) if (x % 2 == 0) b.set(x, 0, z, Blocks.WHITE_CONCRETE);
        for (int x = 124; x <= 129; x++) for (int z = 105; z <= 118; z++) if (z % 2 == 0 && z != 111 && z != 112) b.set(x, 0, z, Blocks.WHITE_CONCRETE);
        for (int x = 153; x <= 159; x++) b.set(x, 0, 8, Blocks.WHITE_CONCRETE); // stop line

        // Street lamps on both sidewalks
        for (int z = 12; z <= 92; z += 12) {
            Deco.streetLamp(b, 149, 1, z, Direction.EAST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
            Deco.streetLamp(b, 170, 1, z + 6, Direction.WEST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        }
        for (int x = 4; x <= 140; x += 12) {
            Deco.streetLamp(b, x, 1, 101, Direction.SOUTH, Blocks.POLISHED_BLACKSTONE_WALL, 5);
            Deco.streetLamp(b, x + 6, 1, 122, Direction.NORTH, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        }
        Deco.streetLamp(b, 165, 1, 118, Direction.NORTH, Blocks.POLISHED_BLACKSTONE_WALL, 5); // outside of the bend

        // Parked cars along both curbs, and traffic in the lanes
        for (int z = 14; z < 92; z += 8 + b.rnd.nextInt(5)) {
            if (b.rnd.nextInt(3) > 0) carZ(b, 153, z, carColor(b));
            if (b.rnd.nextInt(3) > 0) carZ(b, 165, z + 3, carColor(b));
        }
        for (int x = 8; x < 136; x += 9 + b.rnd.nextInt(6)) {
            if (x >= 120 && x <= 131) continue; // keep the crosswalk clear
            if (b.rnd.nextInt(3) > 0) car(b, x, 105, carColor(b));
            if (b.rnd.nextInt(3) > 0) car(b, x + 4, 117, carColor(b));
        }
        carZ(b, 156, 30, Blocks.YELLOW_CONCRETE); // taxis on the move
        carZ(b, 162, 60, Blocks.YELLOW_CONCRETE);
        car(b, 70, 109, Blocks.WHITE_CONCRETE);
        car(b, 100, 113, Blocks.BLACK_CONCRETE);

        // Street furniture
        for (int z = 20; z <= 88; z += 34) {
            b.set(150, 1, z, Blocks.RED_NETHER_BRICK_WALL);                    // fire hydrants
            b.set(169, 1, z + 9, Blocks.CAULDRON);                             // trash cans
            b.set(169, 1, z + 10, Blocks.BLUE_TERRACOTTA);                     // newspaper box
        }
        for (int x = 20; x <= 130; x += 40) {
            b.set(x, 1, 102, Blocks.CAULDRON);
            b.set(x + 3, 1, 121, Blocks.RED_NETHER_BRICK_WALL);
            b.set(x + 9, 1, 102, Blocks.POTTED_AZALEA);
        }
        // Bus stop on the back street
        b.fill(60, 1, 123, 66, 1, 123, Blocks.POLISHED_BLACKSTONE_WALL);
        b.fill(60, 4, 121, 66, 4, 123, Builder.slab(Blocks.SMOOTH_STONE_SLAB, false));
        for (int x : new int[]{60, 66}) b.fill(x, 2, 123, x, 3, 123, Blocks.POLISHED_BLACKSTONE_WALL);
        b.connectedLine(61, 2, 123, 5, true, Blocks.GLASS_PANE);
        b.connectedLine(61, 3, 123, 5, true, Blocks.GLASS_PANE);
        Deco.sofa(b, 61, 1, 122, Direction.NORTH, 5, Blocks.SPRUCE_STAIRS, null);
        b.npc(62, 1, 122, Direction.NORTH, b.pick(TOURISTS), NpcPose.SIT);
        b.npc(64, 1, 122, Direction.NORTH, NpcLook.GUEST_GRANDMA, NpcPose.SIT);

        // People out and about
        for (int z = 10; z < 96; z += 4) {
            if (b.rnd.nextInt(3) == 0 && b.isAir(150, 1, z)) person(b, 150, 1, z, b.rnd.nextBoolean() ? Direction.NORTH : Direction.SOUTH);
            if (b.rnd.nextInt(3) == 0 && b.isAir(169, 1, z + 2)) person(b, 169, 1, z + 2, b.rnd.nextBoolean() ? Direction.NORTH : Direction.SOUTH);
        }
        for (int x = 6; x < 144; x += 4) {
            if (b.rnd.nextInt(3) == 0 && b.isAir(x, 1, 102)) person(b, x, 1, 102, b.rnd.nextBoolean() ? Direction.EAST : Direction.WEST);
            if (b.rnd.nextInt(3) == 0 && b.isAir(x + 2, 1, 121)) person(b, x + 2, 1, 121, b.rnd.nextBoolean() ? Direction.EAST : Direction.WEST);
        }
        b.npc(158, 1, 4, Direction.EAST, NpcLook.SECURITY, NpcPose.WAVE); // a traffic cop at the crossing
        StripBuildings.beggar(b, 150, 58, Direction.EAST);
        StripBuildings.streetAct(b, 100, 102, Direction.SOUTH, NpcLook.JUGGLER, NpcPose.CHEER);
        StripBuildings.beggar(b, 40, 121, Direction.NORTH);
        park(b, d, cx, cz);
        b.lightFill(0, 2, 0, W, 2, D, 6, 12);
    }

    private static NpcPose walkPose(Builder b) {
        return switch (b.rnd.nextInt(6)) {
            case 0 -> NpcPose.SMOKE;
            case 1 -> NpcPose.DRINK;
            case 2 -> NpcPose.WAVE;
            default -> NpcPose.STAND;
        };
    }

    /** Distance from (x, z) to the L-shaped center line, with straight ends past the box edges. */
    /**
     * Paves the open ground in the middle of the block, where nothing else is built, and lays it out
     * as a little park. Bare grass there grew trees over the streets; trees can't take root on this.
     */
    private static void park(Builder b, CasinoDesign d, double cx, double cz) {
        int H = d.height - 1;
        int PW = (int) cx - 12, PD = (int) cz - 12; // the block inside the sidewalks: x 0..PW, z 0..PD
        // 0 = open, 1 = next to a building (paved only), 2 = a building's lot (left alone)
        byte[][] use = new byte[PW + 1][PD + 1];
        for (com.casinocraft.world.StripLayout.Slot slot : com.casinocraft.world.StripLayout.slots(net.minecraft.util.RandomSource.create(0))) {
            CasinoDesign sd = slot.design();
            if (sd == CasinoDesign.ROAD || sd == CasinoDesign.SIDE_STREET) continue;
            int w = com.casinocraft.world.CasinoPlacer.sizeX(sd, slot.rot()), dd = com.casinocraft.world.CasinoPlacer.sizeZ(sd, slot.rot());
            if (sd == CasinoDesign.DESERT_NEON || sd == CasinoDesign.SALOON) { // either can stand there
                w = Math.max(CasinoDesign.DESERT_NEON.width, CasinoDesign.SALOON.width);
                dd = Math.max(CasinoDesign.DESERT_NEON.depth, CasinoDesign.SALOON.depth);
            }
            int x1 = slot.x() - (com.casinocraft.world.StripLayout.SIDE_X - 148), z1 = slot.z() - com.casinocraft.world.StripLayout.SOUTH_Z;
            for (int x = x1 - 3; x < x1 + w + 3; x++)
                for (int z = z1 - 3; z < z1 + dd + 3; z++) {
                    if (x < 0 || z < 0 || x > PW || z > PD) continue;
                    boolean inside = x >= x1 && x < x1 + w && z >= z1 && z < z1 + dd;
                    use[x][z] = (byte) Math.max(use[x][z], inside ? 2 : 1);
                }
        }
        for (int x = 0; x <= PW; x++)
            for (int z = 0; z <= PD; z++) {
                if (use[x][z] == 2 || distance(x, z, cx, cz) <= 12) continue;
                b.air(x, 1, z, x, H, z);
                b.fill(x, -CasinoDesign.FOUNDATION, z, x, -1, z, Blocks.STONE);
                int i = Math.floorMod(x, 16), j = Math.floorMod(z, 16);
                boolean lawn = use[x][z] == 0 && i >= 2 && i <= 13 && j >= 2 && j <= 13;
                if (lawn) {
                    b.set(x, 0, z, Blocks.GREEN_TERRACOTTA);
                    b.set(x, 1, z, Blocks.MOSS_CARPET);
                } else {
                    boolean edge = i == 1 || i == 14 || j == 1 || j == 14;
                    b.set(x, 0, z, edge ? Blocks.POLISHED_DIORITE : (x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS);
                }
            }
        // Each lawn square that is clear of buildings gets something: the middle one a fountain.
        List<int[]> squares = new java.util.ArrayList<>();
        for (int x0 = 0; x0 + 15 <= PW; x0 += 16)
            for (int z0 = 0; z0 + 15 <= PD; z0 += 16) {
                boolean clear = true;
                for (int x = x0; x <= x0 + 15 && clear; x++)
                    for (int z = z0; z <= z0 + 15 && clear; z++) clear = use[x][z] == 0 && distance(x, z, cx, cz) > 12;
                if (clear) squares.add(new int[]{x0, z0});
            }
        if (squares.isEmpty()) return;
        double mx = 0, mz = 0;
        for (int[] q : squares) { mx += q[0]; mz += q[1]; }
        mx /= squares.size();
        mz /= squares.size();
        int[] middle = squares.get(0);
        for (int[] q : squares) if (Math.hypot(q[0] - mx, q[1] - mz) < Math.hypot(middle[0] - mx, middle[1] - mz)) middle = q;
        for (int[] q : squares) {
            int x = q[0] + 8, z = q[1] + 8;
            if (q == middle) {
                Deco.fountain(b, x - 2, 1, z - 2, Blocks.QUARTZ_BLOCK, Blocks.GOLD_BLOCK);
                b.npc(x - 4, 1, z, Direction.EAST, NpcLook.SINGER, NpcPose.WAVE);
                for (int k = -1; k <= 1; k++) b.npc(x + 4, 1, z + k * 2, Direction.WEST, b.pick(TOURISTS), NpcPose.STAND);
                continue;
            }
            switch (b.rnd.nextInt(3)) {
                case 0 -> { // a palm ringed with flowers
                    Deco.palm(b, x, 1, z, 6 + b.rnd.nextInt(3));
                    for (int[] f : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) b.set(x + f[0], 1, z + f[1], Blocks.POTTED_RED_TULIP);
                }
                case 1 -> { // benches facing each other under a lamp
                    Deco.sofa(b, x - 2, 1, z - 2, Direction.SOUTH, 4, Blocks.SPRUCE_STAIRS, null);
                    Deco.sofa(b, x - 2, 1, z + 2, Direction.NORTH, 4, Blocks.SPRUCE_STAIRS, null);
                    Deco.lamp(b, x + 3, 1, z, Blocks.POLISHED_BLACKSTONE_WALL);
                    if (b.rnd.nextBoolean()) b.npc(x - 1, 1, z - 2, Direction.SOUTH, b.pick(TOURISTS), NpcPose.SIT);
                    if (b.rnd.nextBoolean()) b.npc(x, 1, z + 2, Direction.NORTH, b.pick(TOURISTS), NpcPose.SIT);
                }
                default -> { // a flower bed with a hedge around it
                    for (int i = -3; i <= 3; i++)
                        for (int j = -3; j <= 3; j++) {
                            boolean rim = Math.abs(i) == 3 || Math.abs(j) == 3;
                            if (rim) b.set(x + i, 1, z + j, Deco.persistentLeaves(Blocks.AZALEA_LEAVES));
                            else b.set(x + i, 1, z + j, FLOWERS[b.rnd.nextInt(FLOWERS.length)]);
                        }
                    b.set(x, 1, z, Blocks.MOSS_BLOCK);
                    b.set(x, 2, z, Blocks.FLOWERING_AZALEA);
                }
            }
            if (b.rnd.nextInt(3) == 0) person(b, q[0] + 1, 1, q[1] + 1 + b.rnd.nextInt(14), b.rnd.nextBoolean() ? Direction.NORTH : Direction.SOUTH);
        }
    }

    private static final Block[] FLOWERS = {Blocks.POTTED_POPPY, Blocks.POTTED_DANDELION, Blocks.POTTED_BLUE_ORCHID, Blocks.POTTED_ALLIUM,
            Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_CORNFLOWER, Blocks.POTTED_PINK_TULIP};

    private static double distance(double x, double z, double cx, double cz) {
        double dv = segment(x, z, cx, -40, cx, cz);
        double dh = segment(x, z, -40, cz, cx, cz);
        return Math.min(dv, dh);
    }

    private static double segment(double px, double pz, double ax, double az, double bx, double bz) {
        double vx = bx - ax, vz = bz - az;
        double t = ((px - ax) * vx + (pz - az) * vz) / (vx * vx + vz * vz);
        t = Math.max(0, Math.min(1, t));
        double dx = px - (ax + vx * t), dz = pz - (az + vz * t);
        return Math.sqrt(dx * dx + dz * dz);
    }

    // ================================================================ Bank
    static void bank(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 6, CEIL = 7;
        lot(b, d, Blocks.STONE, Blocks.POLISHED_DIORITE, F);
        shell(b, 0, F, W, D, CEIL, Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_QUARTZ);
        // Portico: steps, columns, a frieze and a pediment with the name in gilt letters
        b.fill(2, 0, 1, W - 2, 0, F - 1, Blocks.QUARTZ_BLOCK);
        for (int x : new int[]{3, 7, 11, 14, 18, 22}) b.fill(x, 1, 2, x, CEIL - 1, 2, Blocks.QUARTZ_PILLAR);
        b.fill(2, CEIL, 1, W - 2, CEIL, F, Blocks.SMOOTH_QUARTZ);
        b.fill(2, CEIL + 1, 1, W - 2, CEIL + 3, 1, Blocks.QUARTZ_BRICKS);
        b.fill(2, CEIL, 0, W - 2, CEIL, 0, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        StripBuildings.storefront(b, W, 0, CEIL + 3, "FIRST CASINO BANK", 0xE8B730, "Credits - Cash - Since 1931", 0xFFFFFF);
        // Front wall: tall windows and bronze doors
        windows(b, 2, 6, 2, 5, F, Blocks.GLASS_PANE);
        windows(b, W - 6, W - 2, 2, 5, F, Blocks.GLASS_PANE);
        b.doubleDoor(12, 1, F, Blocks.WAXED_COPPER_DOOR, Direction.NORTH, Blocks.SMOOTH_QUARTZ);
        b.fill(10, 4, F, 15, 4, F, gilded());
        Deco.atm(b, 8, 1, F, Direction.NORTH);
        Deco.atm(b, W - 8, 1, F, Direction.NORTH);
        b.npc(9, 1, 3, Direction.SOUTH, NpcLook.GUEST_SUIT_GREY, NpcPose.STAND);
        b.npc(16, 1, 4, Direction.WEST, b.pick(TOURISTS), NpcPose.STAND);
        for (int x : new int[]{1, W - 1}) b.set(x, 1, 1, Blocks.POTTED_FERN);

        // Banking hall
        checker(b, 1, F + 1, W - 1, D - 1, Blocks.POLISHED_DIORITE, Blocks.POLISHED_ANDESITE);
        Deco.rug(b, 10, F + 1, 15, D - 9, 0, Blocks.GREEN_WOOL, Blocks.YELLOW_WOOL);
        Palette pal = new Palette(Blocks.POLISHED_DIORITE, Blocks.POLISHED_ANDESITE, Blocks.QUARTZ_BLOCK,
                Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_PILLAR, ModBlocks.GILDED_BLOCK, Blocks.SMOOTH_QUARTZ, Blocks.SEA_LANTERN,
                Blocks.GLASS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_SLAB,
                Blocks.GREEN_WOOL, Blocks.DARK_OAK_PLANKS, Blocks.IRON_BARS, Blocks.POTTED_FERN,
                DINERS, NpcLook.BANK_TELLER, NpcLook.BANK_TELLER, NpcLook.BANK_TELLER, List.of());
        int cz = D - 8;
        Furnish.cashierCage(b, 3, W - 3, 1, cz, Direction.NORTH, pal); // working cashier windows
        b.fill(1, 1, cz, 2, CEIL - 1, cz, Blocks.SMOOTH_QUARTZ);
        b.fill(W - 2, 1, cz, W - 1, CEIL - 1, cz, Blocks.SMOOTH_QUARTZ);
        // Queue ropes and customers
        Deco.rope(b, 7, 1, cz - 4, 13, true);
        for (int x = 8; x <= 18; x += 3) b.npc(x, 1, cz - 2, Direction.SOUTH, b.pick(DINERS), NpcPose.STAND);
        // Waiting benches, a desk and plants
        Deco.sofaWithGuests(b, 2, 1, F + 2, Direction.EAST, 4, Blocks.DARK_OAK_STAIRS, null, DINERS, 0.5);
        Deco.sofaWithGuests(b, W - 2, 1, F + 5, Direction.WEST, 4, Blocks.DARK_OAK_STAIRS, null, DINERS, 0.5);
        b.set(W - 4, 1, F + 1, Blocks.DARK_OAK_PLANKS);
        b.set(W - 4, 2, F + 1, Blocks.LANTERN);
        b.npc(W - 4, 1, F + 2, Direction.NORTH, NpcLook.CONCIERGE, NpcPose.STAND);
        b.npc(11, 1, F + 1, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND);
        b.npc(14, 1, F + 1, Direction.SOUTH, NpcLook.SECURITY, NpcPose.STAND);
        for (int[] p : new int[][]{{1, F + 1}, {W - 1, F + 1}, {1, cz - 1}, {W - 1, cz - 1}}) Deco.bigPlant(b, p[0], 1, p[1], Blocks.POLISHED_ANDESITE);
        for (int x : new int[]{7, 18}) Furnish.chandelier(b, x, CEIL, F + 5, ModBlocks.GILDED_BLOCK);
        // A staff door at the end of the counter lets people behind it.
        b.frontDoor(2, 1, cz, Blocks.DARK_OAK_DOOR, Direction.NORTH, Direction.WEST);
        // Behind the counter: a corridor of safe deposit boxes, then the vault wall
        int vz = D - 4; // the vault wall; the vault room is behind it
        for (int z = cz + 1; z < vz; z++) {
            for (int y = 1; y <= 4; y++) {
                b.set(1, y, z, Builder.trapdoor(Blocks.IRON_TRAPDOOR, Direction.EAST, y % 2 == 0, false));
                b.set(W - 1, y, z, Builder.trapdoor(Blocks.IRON_TRAPDOOR, Direction.WEST, y % 2 == 0, false));
            }
        }
        b.fill(1, 1, vz, W - 1, CEIL - 1, vz, Blocks.POLISHED_DEEPSLATE);
        int vx = (W + 1) / 2;
        // The vault door in a heavy steel frame
        for (int x = vx - 2; x <= vx + 2; x++) {
            for (int y = 1; y <= 4; y++) {
                boolean corner = (x == vx - 2 || x == vx + 2) && y == 4;
                if (!corner) b.set(x, y, vz, Blocks.IRON_BLOCK);
            }
        }
        b.set(vx, 1, vz, ModBlocks.VAULT_DOOR.defaultBlockState().setValue(com.casinocraft.block.VaultDoorBlock.FACING, Direction.NORTH));
        b.set(vx, 2, vz, ModBlocks.VAULT_DOOR.defaultBlockState().setValue(com.casinocraft.block.VaultDoorBlock.FACING, Direction.NORTH)
                .setValue(com.casinocraft.block.VaultDoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        b.set(vx - 2, 4, vz, neon("red")); // alarm lights
        b.set(vx + 2, 4, vz, neon("red"));
        b.set(vx - 3, 4, vz - 1, Builder.facing(Blocks.OBSERVER, Direction.NORTH)); // cameras
        b.set(vx + 3, 4, vz - 1, Builder.facing(Blocks.OBSERVER, Direction.NORTH));
        for (int x : new int[]{vx - 5, vx + 5}) b.set(x, 1, vz - 1, Builder.facing(Blocks.BARREL, Direction.UP));
        // The vault room: steel walls, cages of cash and bullion (decor only: the real loot is in the heist)
        b.fill(1, 1, vz + 1, W - 1, CEIL - 1, D - 1, Blocks.AIR);
        b.fill(1, 0, vz + 1, W - 1, 0, D - 1, Blocks.POLISHED_DEEPSLATE);
        b.fill(vx - 7, 1, vz + 1, vx - 7, CEIL - 1, D - 1, Blocks.POLISHED_DEEPSLATE);
        b.fill(vx + 7, 1, vz + 1, vx + 7, CEIL - 1, D - 1, Blocks.POLISHED_DEEPSLATE);
        b.fill(1, 1, vz + 1, vx - 8, CEIL - 1, D - 1, Blocks.SMOOTH_QUARTZ);
        b.fill(vx + 8, 1, vz + 1, W - 1, CEIL - 1, D - 1, Blocks.SMOOTH_QUARTZ);
        for (int x = vx - 6; x <= vx + 6; x++) {
            if (Math.abs(x - vx) <= 1) continue;
            Block bot = (x + vx) % 3 == 0 ? ModBlocks.GILDED_BLOCK : Blocks.GREEN_TERRACOTTA;
            b.set(x, 1, D - 1, bot);
            b.set(x, 2, D - 1, (x % 2 == 0) ? Blocks.LIME_TERRACOTTA : bot);
            b.set(x, 3, D - 1, Builder.slab(Blocks.POLISHED_DEEPSLATE_SLAB, false));
            if (Math.abs(x - vx) >= 4) b.set(x, 1, vz + 1, Builder.facing(Blocks.BARREL, Direction.UP));
        }
        for (int x : new int[]{vx - 6, vx + 6}) {
            b.connectedLine(x, 1, vz + 2, 1, true, Blocks.IRON_BARS);
            b.set(x, 2, vz + 2, Blocks.IRON_BARS);
        }
        b.set(vx, CEIL - 1, D - 2, Blocks.SEA_LANTERN);
        b.set(vx - 4, CEIL - 1, D - 2, Blocks.SEA_LANTERN);
        b.set(vx + 4, CEIL - 1, D - 2, Blocks.SEA_LANTERN);
        b.npc(vx + 4, 1, vz - 2, Direction.NORTH, NpcLook.SECURITY, NpcPose.STAND);
        b.lightFill(1, 1, F + 1, W - 1, CEIL - 1, D - 1, 4, 13);
        b.lightFill(0, 1, 0, W, 2, F - 1, 4, 12);
    }

    // ================================================================ Pawn shop
    static void pawnShop(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 4, CEIL = 5;
        lot(b, d, Blocks.STONE, Blocks.DARK_OAK_PLANKS, F);
        shell(b, 0, F, W, D, CEIL, Blocks.BRICKS, Blocks.DARK_OAK_PLANKS);
        b.fill(0, 4, F, W, CEIL + 1, F, Blocks.BLACK_CONCRETE);
        StripBuildings.storefront(b, W, F - 1, 5, "PAWN SHOP", 0xFFE040, "We Buy Gold - Loans", 0xFFFFFF);
        for (int y = 1; y <= 3; y++) {
            b.connectedLine(1, y, F, 6, true, Blocks.IRON_BARS);
            b.connectedLine(W - 6, y, F, 6, true, Blocks.IRON_BARS);
        }
        entrance(b, 9, F, Blocks.IRON_DOOR, Blocks.BRICKS);
        b.npc(3, 1, 2, Direction.EAST, NpcLook.GUEST_BIKER, NpcPose.SMOKE);
        b.npc(15, 1, 1, Direction.WEST, NpcLook.GUEST_LEATHER, NpcPose.STAND);

        checker(b, 1, F + 1, W - 1, D - 1, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS);
        int cz = D - 4;
        for (int x = 3; x <= W - 3; x++) {
            b.set(x, 1, cz, Blocks.GLASS);
            b.set(x, 2, cz, Builder.slab(Blocks.DARK_OAK_SLAB, false));
        }
        b.set(4, 3, cz, Blocks.LANTERN);
        b.set(W - 4, 3, cz, Blocks.SKELETON_SKULL);
        b.shopkeeper((W + 1) / 2, 1, cz + 1, Direction.NORTH, NpcLook.PAWNBROKER, Shop.PAWN_SHOP);
        // The loan shark keeps a stool at the end of the counter.
        b.talker((W + 1) / 2 - 4, 1, cz + 1, Direction.NORTH, NpcLook.LOAN_SHARK, NpcPose.STAND, "loan_shark");
        // Back wall: everything people pawned after a bad night
        Block[] junk = {Blocks.JUKEBOX, Blocks.NOTE_BLOCK, Blocks.BELL, Blocks.ANVIL, Blocks.LECTERN, Blocks.DECORATED_POT,
                Blocks.TARGET, Blocks.CAULDRON, Blocks.BREWING_STAND, Blocks.SKELETON_SKULL, Blocks.CHISELED_BOOKSHELF};
        for (int x = 1; x < W; x++) {
            b.set(x, 1, D - 1, junk[(x * 5) % junk.length]);
            b.set(x, 2, D - 1, Builder.slab(Blocks.DARK_OAK_SLAB, true));
            b.set(x, 3, D - 1, x % 3 == 0 ? Blocks.FLOWER_POT : junk[(x * 3 + 1) % junk.length]);
        }
        b.set(1, 4, D - 1, gilded());
        b.set(W - 1, 4, D - 1, gilded());
        // Side racks behind bars
        for (int z = F + 2; z < cz - 1; z++) {
            b.set(1, 1, z, Blocks.CHISELED_BOOKSHELF);
            b.set(1, 2, z, Blocks.IRON_BARS);
            b.set(W - 1, 1, z, z % 2 == 0 ? Blocks.JUKEBOX : Blocks.NOTE_BLOCK);
            b.set(W - 1, 2, z, Blocks.IRON_BARS);
        }
        b.set(W - 1, 4, F + 1, Builder.facing(Blocks.OBSERVER, Direction.SOUTH)); // the security camera
        b.npc(7, 1, cz - 2, Direction.SOUTH, NpcLook.GUEST_PROSPECTOR, NpcPose.STAND);
        b.npc(12, 1, cz - 1, Direction.SOUTH, b.pick(TOURISTS), NpcPose.STAND);
        b.npc(W - 3, 1, cz + 1, Direction.WEST, NpcLook.SECURITY, NpcPose.STAND);
        b.lightFill(1, 1, F + 1, W - 1, CEIL - 1, D - 1, 4, 12);
    }

    // ================================================================ Pizzeria
    static void pizzeria(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 5, CEIL = 5;
        lot(b, d, Blocks.STONE, Blocks.WHITE_TERRACOTTA, F);
        shell(b, 0, F, W, D, CEIL, Blocks.BRICKS, Blocks.BRICKS);
        b.fill(0, CEIL + 1, F, W, CEIL + 1, F, Blocks.WHITE_CONCRETE);
        StripBuildings.storefront(b, W, F - 1, 6, "PIZZERIA", 0xFF4040, "Fresh Slices - Hot Ovens", 0x50E050);
        windows(b, 1, 6, 2, 3, F, Blocks.GLASS_PANE);
        windows(b, W - 6, W - 1, 2, 3, F, Blocks.GLASS_PANE);
        entrance(b, 9, F, Blocks.SPRUCE_DOOR, Blocks.BRICKS);
        // Striped awning and a little patio
        Block[] stripes = {Blocks.GREEN_WOOL, Blocks.WHITE_WOOL, Blocks.RED_WOOL};
        for (int x = 0; x <= W; x++) b.fill(x, 3, 2, x, 3, F - 2, stripes[x % 3]);
        Deco.diningSet(b, 3, 1, 2, Blocks.SPRUCE_FENCE, Blocks.RED_CARPET, Blocks.SPRUCE_STAIRS, TOURISTS, 0.5);
        Deco.diningSet(b, W - 3, 1, 2, Blocks.SPRUCE_FENCE, Blocks.RED_CARPET, Blocks.SPRUCE_STAIRS, TOURISTS, 0.5);

        checker(b, 1, F + 1, W - 1, D - 1, Blocks.WHITE_TERRACOTTA, Blocks.RED_TERRACOTTA);
        // Brick oven with a fire, and a chimney that smokes
        b.fill(1, 1, D - 4, 5, 3, D - 1, Blocks.BRICKS);
        b.air(2, 1, D - 3, 4, 2, D - 2);
        b.set(3, 1, D - 3, lit(Blocks.CAMPFIRE));
        b.set(3, 1, D - 4, Blocks.AIR);
        b.fill(3, 4, D - 2, 3, H, D - 2, Blocks.BRICKS);
        b.set(3, H + 0, D - 2, lit(Blocks.CAMPFIRE));
        // Counter with pizzas (cakes) and the pizza chef
        int cz = D - 6;
        for (int x = 8; x <= W - 2; x++) {
            b.set(x, 1, cz, Blocks.SMOOTH_QUARTZ);
            b.set(x, 2, cz, x % 3 == 0 ? Blocks.CAKE.defaultBlockState() : Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }
        b.shopkeeper(13, 1, cz + 1, Direction.NORTH, NpcLook.PIZZA_CHEF, Shop.PIZZERIA);
        b.npc(6, 1, D - 5, Direction.WEST, NpcLook.CHEF, NpcPose.STAND);
        for (int x = 9; x <= W - 2; x += 2) b.set(x, 1, D - 1, Builder.facing(Blocks.BARREL, Direction.NORTH));
        b.fill(9, 2, D - 1, W - 2, 2, D - 1, Blocks.BROWN_CARPET); // stacks of pizza boxes
        // Tables
        for (int x = 3; x <= W - 3; x += 5) {
            Deco.diningSet(b, x, 1, F + 3, Blocks.DARK_OAK_FENCE, Blocks.RED_CARPET, Blocks.DARK_OAK_STAIRS, TOURISTS, 0.6);
            Deco.diningSet(b, x + 2, 1, F + 7, Blocks.DARK_OAK_FENCE, Blocks.WHITE_CARPET, Blocks.DARK_OAK_STAIRS, TOURISTS, 0.6);
        }
        Deco.picture(b, 1, 3, F + 6, false, Blocks.DARK_OAK_PLANKS, Blocks.GREEN_TERRACOTTA);
        Deco.picture(b, W - 1, 3, F + 6, false, Blocks.DARK_OAK_PLANKS, Blocks.RED_TERRACOTTA);
        b.npc(16, 1, F + 4, Direction.WEST, NpcLook.WAITER, NpcPose.STAND);
        b.lightFill(1, 1, F + 1, W - 1, CEIL - 1, D - 1, 4, 12);
    }

    // ================================================================ Coffee shop
    static void coffeeShop(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 4, CEIL = 5;
        lot(b, d, Blocks.STONE, Blocks.SPRUCE_PLANKS, F);
        shell(b, 0, F, W, D, CEIL, Blocks.WHITE_TERRACOTTA, Blocks.SPRUCE_PLANKS);
        b.fill(0, CEIL + 1, F, W, CEIL + 1, F, Blocks.BROWN_TERRACOTTA);
        StripBuildings.storefront(b, W, F - 1, 6, "COFFEE", 0xFFA040, "Espresso - Donuts", 0xFFFFFF);
        windows(b, 1, 5, 1, 3, F, Blocks.GLASS_PANE);
        windows(b, W - 5, W - 1, 1, 3, F, Blocks.GLASS_PANE);
        entrance(b, 7, F, Blocks.SPRUCE_DOOR, Blocks.WHITE_TERRACOTTA);
        b.fill(0, 3, 1, W, 3, F - 2, Blocks.BROWN_WOOL);
        Deco.diningSet(b, 2, 1, 1, Blocks.SPRUCE_FENCE, Blocks.WHITE_CARPET, Blocks.SPRUCE_STAIRS, TOURISTS, 0.5);
        b.npc(W - 2, 1, 2, Direction.WEST, NpcLook.GUEST_CASUAL, NpcPose.DRINK);

        // Espresso bar along the back
        int cz = D - 3;
        for (int x = 2; x <= W - 2; x++) {
            b.set(x, 1, cz, Blocks.SPRUCE_PLANKS);
            b.set(x, 2, cz, Builder.slab(Blocks.POLISHED_DEEPSLATE_SLAB, false));
        }
        b.set(3, 2, cz, Blocks.CAKE);                      // pastry
        b.set(4, 2, cz, Blocks.GLASS);
        b.set(W - 3, 2, cz, Blocks.BREWING_STAND);         // the espresso machine
        b.set(W - 4, 2, cz, Blocks.CAULDRON);
        b.shopkeeper((W + 1) / 2, 1, cz + 1, Direction.NORTH, NpcLook.BARISTA, Shop.COFFEE_SHOP);
        for (int x = 2; x <= W - 2; x++) {
            b.set(x, 1, D - 1, Builder.facing(Blocks.BARREL, Direction.NORTH));
            b.set(x, 3, D - 1, x % 2 == 0 ? Blocks.FLOWER_POT : Blocks.DECORATED_POT);
        }
        b.fill(5, 3, D, 10, 4, D, Blocks.BLACK_CONCRETE); // menu board
        // Seating: armchairs, a big table and a bookcase
        Deco.sofaWithGuests(b, 1, 1, F + 2, Direction.EAST, 3, Blocks.SPRUCE_STAIRS, null, TOURISTS, 0.6);
        Deco.table(b, 3, 1, F + 3, Blocks.SPRUCE_FENCE, Blocks.BROWN_CARPET);
        for (int x = 6; x <= 10; x++) Deco.table(b, x, 1, F + 4, Blocks.SPRUCE_FENCE, Blocks.WHITE_CARPET);
        for (int x = 6; x <= 10; x += 2) {
            b.set(x, 1, F + 3, Builder.stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
            if (b.rnd.nextBoolean()) b.npc(x, 1, F + 3, Direction.SOUTH, b.pick(TOURISTS), NpcPose.DRINK);
        }
        b.fill(W - 1, 1, F + 1, W - 1, 3, F + 4, Blocks.BOOKSHELF);
        b.set(1, 1, D - 1, Blocks.POTTED_BAMBOO);
        b.lightFill(1, 1, F + 1, W - 1, CEIL - 1, D - 1, 4, 12);
    }

    // ================================================================ Steakhouse
    static void steakhouse(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 5, CEIL = 6;
        lot(b, d, Blocks.STONE, Blocks.DARK_OAK_PLANKS, F);
        shell(b, 0, F, W, D, CEIL, Blocks.BRICKS, Blocks.DARK_OAK_PLANKS);
        b.walls(0, CEIL + 1, F, W, CEIL + 3, F, neon("red").defaultBlockState());
        b.fill(1, CEIL + 2, F, W - 1, CEIL + 2, F, Blocks.BLACK_CONCRETE);
        StripBuildings.storefront(b, W, F - 1, CEIL + 2, "THE STEAKHOUSE", 0xFF4030, "Prime Cuts - Fine Wine", 0xFFFFFF);
        windows(b, 1, 9, 2, 4, F, Blocks.BROWN_STAINED_GLASS_PANE);
        windows(b, W - 9, W - 1, 2, 4, F, Blocks.BROWN_STAINED_GLASS_PANE);
        entrance(b, 13, F, Blocks.DARK_OAK_DOOR, Blocks.BRICKS);
        // Black canopy, red carpet and a valet stand
        b.fill(11, 5, 1, 16, 5, F - 1, Blocks.BLACK_WOOL);
        for (int x : new int[]{11, 16}) b.fill(x, 1, 1, x, 4, 1, Blocks.DARK_OAK_FENCE);
        b.fill(12, 0, 0, 15, 0, F - 1, Blocks.RED_WOOL);
        b.set(18, 1, 2, Blocks.DARK_OAK_PLANKS);
        b.set(18, 2, 2, Blocks.LANTERN);
        b.npc(19, 1, 2, Direction.NORTH, NpcLook.VALET, NpcPose.WAVE);
        car(b, 2, 1, Blocks.BLACK_CONCRETE);

        Deco.rug(b, 11, F + 1, 16, D - 7, 0, Blocks.RED_WOOL, Blocks.BLACK_WOOL);
        // Host stand with the waiter
        b.set(14, 1, F + 2, Blocks.DARK_OAK_PLANKS);
        b.set(14, 2, F + 2, Builder.lit(Blocks.CANDLE, 1));
        b.shopkeeper(13, 1, F + 3, Direction.NORTH, NpcLook.WAITER, Shop.STEAKHOUSE);
        // Booths along the walls
        for (int z = F + 2; z <= D - 8; z += 4) {
            Deco.sofaWithGuests(b, 1, 1, z, Direction.EAST, 2, Blocks.RED_NETHER_BRICK_STAIRS, null, DINERS, 0.7);
            Deco.table(b, 2, 1, z + 1, Blocks.DARK_OAK_FENCE, Blocks.WHITE_CARPET);
            Deco.sofaWithGuests(b, W - 1, 1, z + 1, Direction.WEST, 2, Blocks.RED_NETHER_BRICK_STAIRS, null, DINERS, 0.7);
            Deco.table(b, W - 2, 1, z, Blocks.DARK_OAK_FENCE, Blocks.WHITE_CARPET);
        }
        // Tables with white cloths and candles
        for (int x : new int[]{6, 20}) {
            for (int z = F + 3; z <= D - 8; z += 4) {
                Deco.diningSet(b, x, 1, z, Blocks.DARK_OAK_FENCE, Blocks.WHITE_CARPET, Blocks.DARK_OAK_STAIRS, DINERS, 0.6);
                b.set(x, 3, z, Builder.lit(Blocks.WHITE_CANDLE, 2));
            }
        }
        for (int x : new int[]{8, 19}) Furnish.chandelier(b, x, CEIL, F + 6, Blocks.DARK_OAK_PLANKS);
        // Open kitchen behind glass with the grill
        int kz = D - 5;
        for (int x = 1; x < W; x++) {
            b.set(x, 1, kz, Blocks.POLISHED_BLACKSTONE_BRICKS);
            b.set(x, 2, kz, Blocks.GLASS_PANE);
            b.set(x, 3, kz, Blocks.GLASS_PANE);
        }
        b.air(13, 1, kz, 14, 3, kz);
        for (int x = 3; x <= 10; x++) {
            b.set(x, 1, D - 2, x % 2 == 0 ? lit(Blocks.SMOKER) : Blocks.MAGMA_BLOCK.defaultBlockState());
            b.set(x, 2, D - 2, Blocks.IRON_BARS);
        }
        b.fill(3, 1, D - 1, 10, 1, D - 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
        b.npc(6, 1, D - 3, Direction.SOUTH, NpcLook.CHEF, NpcPose.STAND);
        b.npc(9, 1, D - 3, Direction.SOUTH, NpcLook.CHEF, NpcPose.STAND);
        // Wine wall
        for (int x = 16; x < W; x++) {
            for (int y = 1; y <= 4; y++) b.set(x, y, D - 1, (x + y) % 2 == 0 ? Builder.facing(Blocks.BARREL, Direction.NORTH) : Blocks.CHISELED_BOOKSHELF.defaultBlockState());
        }
        b.npc(20, 1, D - 3, Direction.SOUTH, NpcLook.MIXOLOGIST, NpcPose.STAND);
        b.npc(17, 1, F + 5, Direction.EAST, NpcLook.WAITER, NpcPose.STAND);
        b.npc(PIANO_X, 1, D - 7, Direction.SOUTH, NpcLook.PIANIST, NpcPose.PLAY_MUSIC);
        b.set(PIANO_X, 1, D - 6, Blocks.BLACK_CONCRETE);
        b.set(PIANO_X + 1, 1, D - 6, Blocks.BLACK_CONCRETE);
        b.lightFill(1, 1, F + 1, W - 1, CEIL - 1, D - 1, 4, 11);
    }

    private static final int PIANO_X = 22;

    // ================================================================ Sushi bar
    static void sushiBar(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 5, CEIL = 5;
        lot(b, d, Blocks.STONE, Blocks.BAMBOO_PLANKS, F);
        shell(b, 0, F, W, D, CEIL, Blocks.STRIPPED_BAMBOO_BLOCK, Blocks.DEEPSLATE_TILES);
        b.fill(0, CEIL + 1, F, W, CEIL + 2, F, Blocks.BLACK_CONCRETE);
        StripBuildings.storefront(b, W, F - 1, CEIL + 2, "SUSHI BAR", 0xFF70C0, "Rolls - Sashimi - Sake", 0xFFFFFF);
        // Tiled eave with lanterns, and a red curtain over the door
        b.fill(0, 5, F - 1, W, 5, F - 1, Builder.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        for (int x = 2; x <= W - 2; x += 4) b.set(x, 4, F - 1, Builder.hangingLantern(Blocks.LANTERN));
        windows(b, 1, 6, 2, 3, F, Blocks.WHITE_STAINED_GLASS_PANE);
        windows(b, W - 6, W - 1, 2, 3, F, Blocks.WHITE_STAINED_GLASS_PANE);
        entrance(b, 9, F, Blocks.BAMBOO_DOOR, Blocks.STRIPPED_BAMBOO_BLOCK);
        b.fill(8, 3, F, 11, 3, F, Blocks.RED_WOOL);
        b.set(1, 1, 1, Blocks.POTTED_CHERRY_SAPLING);
        b.set(W - 1, 1, 1, Blocks.POTTED_BAMBOO);

        // U-shaped sushi counter with a belt and stools
        int x1 = 5, x2 = W - 5, z1 = F + 4, z2 = D - 3;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean edge = x == x1 || x == x2 || z == z1;
                if (!edge) continue;
                b.set(x, 1, z, Blocks.SMOOTH_QUARTZ);
                b.set(x, 2, z, (x + z) % 3 == 0 ? Blocks.PINK_CARPET : Blocks.CYAN_CARPET); // plates on the belt
            }
        }
        for (int x = x1; x <= x2; x += 2) {
            b.set(x, 1, z1 - 1, Builder.slab(Blocks.BAMBOO_SLAB, false));
            if (b.rnd.nextInt(3) > 0) b.npc(x, 1, z1 - 1, Direction.SOUTH, b.pick(TOURISTS), NpcPose.SIT);
        }
        for (int z = z1 + 2; z <= z2; z += 2) {
            b.set(x1 - 1, 1, z, Builder.slab(Blocks.BAMBOO_SLAB, false));
            b.set(x2 + 1, 1, z, Builder.slab(Blocks.BAMBOO_SLAB, false));
            if (b.rnd.nextBoolean()) b.npc(x1 - 1, 1, z, Direction.EAST, b.pick(TOURISTS), NpcPose.SIT);
            if (b.rnd.nextBoolean()) b.npc(x2 + 1, 1, z, Direction.WEST, b.pick(TOURISTS), NpcPose.SIT);
        }
        b.shopkeeper((x1 + x2) / 2, 1, z1 + 1, Direction.NORTH, NpcLook.SUSHI_CHEF, Shop.SUSHI_BAR);
        b.npc((x1 + x2) / 2 + 2, 1, z1 + 2, Direction.WEST, NpcLook.SUSHI_CHEF, NpcPose.STAND);
        // Fish tank along the back wall
        for (int x = 2; x <= W - 2; x++) {
            b.set(x, 1, D - 1, Blocks.SMOOTH_QUARTZ);
            b.set(x, 2, D - 1, x % 4 == 0 ? Blocks.KELP_PLANT : Blocks.WATER);
            b.set(x, 3, D - 1, Blocks.WATER);
            b.set(x, 4, D - 1, Blocks.SEA_LANTERN);
            b.set(x, 2, D - 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
            b.set(x, 3, D - 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        // Low tables with cushions by the windows
        for (int x : new int[]{2, W - 2}) {
            Deco.table(b, x, 1, F + 2, Blocks.BAMBOO_FENCE, Blocks.RED_CARPET);
            b.set(x, 1, F + 1, Blocks.RED_CARPET);
            b.set(x, 1, F + 3, Blocks.RED_CARPET);
            b.npc(x, 1, F + 1, Direction.SOUTH, b.pick(TOURISTS), NpcPose.SIT);
        }
        for (int x = 3; x <= W - 3; x += 4) b.set(x, CEIL - 1, F + 3, Builder.hangingLantern(Blocks.LANTERN));
        b.lightFill(1, 1, F + 1, W - 1, CEIL - 1, D - 1, 4, 12);
    }

    // ================================================================ Taco truck
    static void tacoTruck(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        lot(b, d, Blocks.STONE, Blocks.SMOOTH_STONE, D + 1);
        // The truck: wheels, body, a serving window toward the street and a sign on the roof
        int x1 = 2, x2 = W - 2, z1 = 6, z2 = 9;
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) {
            boolean wheel = (x == x1 + 1 || x == x2 - 1) && (z == z1 || z == z2);
            b.set(x, 1, z, wheel ? Blocks.BLACK_CONCRETE : Blocks.GRAY_CONCRETE);
        }
        b.walls(x1, 2, z1, x2, 4, z2, Blocks.WHITE_CONCRETE.defaultBlockState());
        b.fill(x1, 5, z1, x2, 5, z2, Blocks.WHITE_CONCRETE);
        for (int x = x1; x <= x2; x++) {
            b.set(x, 2, z1, x % 2 == 0 ? Blocks.LIME_CONCRETE : Blocks.ORANGE_CONCRETE);
            b.set(x, 2, z2, x % 2 == 0 ? Blocks.LIME_CONCRETE : Blocks.ORANGE_CONCRETE);
        }
        b.fill(x1 + 1, 2, z1 + 1, x2 - 1, 4, z2 - 1, Blocks.AIR);
        b.fill(x1 + 1, 1, z1 + 1, x2 - 1, 1, z2 - 1, Blocks.SMOOTH_STONE);
        b.fill(5, 3, z1, 10, 3, z1, Blocks.AIR);                                          // the window
        b.fill(5, 2, z1 - 1, 10, 2, z1 - 1, Builder.slab(Blocks.SMOOTH_STONE_SLAB, true)); // counter
        b.fill(4, 4, z1 - 1, 11, 4, z1 - 2, Blocks.ORANGE_WOOL);                          // awning
        b.set(x2, 3, z1 + 1, Blocks.BLACK_STAINED_GLASS);
        b.set(x2, 3, z1 + 2, Blocks.BLACK_STAINED_GLASS);
        b.set(x2, 2, z1, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        b.shopkeeper(7, 2, z1 + 1, Direction.NORTH, NpcLook.TACO_VENDOR, Shop.TACO_TRUCK);
        b.npc(9, 2, z1 + 2, Direction.EAST, NpcLook.CHEF, NpcPose.STAND);
        b.set(4, 2, z2 - 1, lit(Blocks.SMOKER));
        b.fill(2, 6, z1 + 1, W - 2, 7, z1 + 1, Blocks.BLACK_CONCRETE);
        StripBuildings.storefront(b, W, z1, 7, "TACOS", 0xFFA030, "Al Pastor - Asada", 0x60E060);
        // Picnic tables with string lights
        Deco.diningSet(b, 2, 1, 2, Blocks.SPRUCE_FENCE, Blocks.ORANGE_CARPET, Blocks.SPRUCE_STAIRS, TOURISTS, 0.5);
        Deco.diningSet(b, W - 2, 1, 2, Blocks.SPRUCE_FENCE, Blocks.LIME_CARPET, Blocks.SPRUCE_STAIRS, TOURISTS, 0.5);
        for (int x : new int[]{0, W}) {
            b.fill(x, 1, 0, x, 4, 0, Blocks.SPRUCE_FENCE);
            b.set(x, 5, 0, Blocks.LANTERN);
        }
        b.fill(1, 5, 0, W - 1, 5, 0, Blocks.SPRUCE_FENCE);
        for (int x = 2; x < W; x += 3) b.set(x, 4, 0, Builder.hangingLantern(Blocks.LANTERN));
        b.npc(7, 1, 3, Direction.SOUTH, b.pick(TOURISTS), NpcPose.STAND);
        b.npc(9, 1, 3, Direction.SOUTH, NpcLook.MARIACHI, NpcPose.PLAY_MUSIC);
        b.lightFill(0, 1, 0, W, 2, z1 - 1, 4, 12);
    }

    // ================================================================ Gas station
    static void gasStation(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 14, CEIL = 5;
        lot(b, d, Blocks.STONE, Blocks.SMOOTH_STONE, F);
        for (int x = 0; x <= W; x++) for (int z = 2; z < F; z++) b.set(x, 0, z, (x * 7 + z * 13) % 11 == 0 ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE);
        // Canopy over the pumps
        for (int x : new int[]{4, W - 4}) for (int z : new int[]{4, 10}) b.fill(x, 1, z, x, 5, z, Blocks.WHITE_CONCRETE);
        b.fill(1, 6, 2, W - 1, 6, 12, Blocks.WHITE_CONCRETE);
        for (int x = 1; x <= W - 1; x++) {
            b.set(x, 6, 2, Blocks.RED_CONCRETE);
            b.set(x, 6, 12, Blocks.RED_CONCRETE);
        }
        for (int x = 3; x <= W - 3; x += 4) for (int z = 4; z <= 10; z += 3) b.set(x, 6, z, Blocks.SEA_LANTERN);
        // Pump islands
        for (int x : new int[]{9, W - 9}) {
            b.fill(x - 1, 0, 5, x + 1, 0, 9, Blocks.SMOOTH_STONE);
            for (int z : new int[]{6, 8}) {
                b.set(x, 1, z, Blocks.IRON_BLOCK);
                b.set(x, 2, z, Blocks.RED_CONCRETE);
                b.set(x, 3, z, Blocks.WHITE_CONCRETE);
            }
            b.set(x, 1, 7, Blocks.IRON_CHAIN);
        }
        car(b, 3, 6, carColor(b));
        carZ(b, W - 11, 5, carColor(b));
        b.npc(7, 1, 8, Direction.EAST, NpcLook.GUEST_TRACKSUIT, NpcPose.STAND);
        b.npc(W - 7, 1, 6, Direction.WEST, NpcLook.MECHANIC, NpcPose.STAND);
        b.set(W - 1, 1, 13, Blocks.BLUE_ICE);   // the ice chest
        b.set(W - 2, 1, 13, Blocks.BLUE_ICE);
        b.set(1, 1, 13, Blocks.CAULDRON);
        // Store with a tall sign above
        shell(b, 0, F, W, D, CEIL, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(0, CEIL + 1, F, W, CEIL + 2, F, Blocks.RED_CONCRETE);
        StripBuildings.storefront(b, W, F - 1, CEIL + 2, "GAS & GO", 0xFFE040, "Snacks - Drinks - Slots", 0xFFFFFF);
        windows(b, 1, 9, 1, 3, F, Blocks.GLASS_PANE);
        windows(b, W - 9, W - 1, 1, 3, F, Blocks.GLASS_PANE);
        entrance(b, 12, F, Blocks.IRON_DOOR, Blocks.WHITE_CONCRETE);
        checker(b, 1, F + 1, W - 1, D - 1, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
        // Counter, shelves, fridges and a couple of slot machines - it's Vegas
        for (int x = 2; x <= 7; x++) {
            b.set(x, 1, F + 3, Blocks.SMOOTH_QUARTZ);
            b.set(x, 2, F + 3, Builder.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        b.shopkeeper(4, 1, F + 4, Direction.NORTH, NpcLook.GAS_CLERK, Shop.GAS_STATION);
        b.set(6, 3, F + 3, Blocks.LANTERN);
        for (int x = 10; x <= W - 4; x += 3) {
            for (int z = F + 2; z <= D - 3; z++) {
                b.set(x, 1, z, Builder.facing(Blocks.BARREL, Direction.UP));
                b.set(x, 2, z, (x + z) % 2 == 0 ? Blocks.DECORATED_POT : Blocks.FLOWER_POT);
            }
        }
        for (int x = 9; x <= W - 1; x++) {
            b.set(x, 1, D - 1, Blocks.IRON_BLOCK);
            b.set(x, 2, D - 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
            b.set(x, 3, D - 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        b.set(W - 1, 1, F + 2, Blocks.CYAN_STAINED_GLASS); // slushie machine
        b.set(W - 1, 2, F + 2, Blocks.MAGENTA_STAINED_GLASS);
        b.machine(1, 1, D - 3, GameType.SLOTS, Direction.EAST, Blocks.SMOOTH_STONE_SLAB, TOURISTS, 0.6);
        b.machine(1, 1, D - 5, GameType.SLOTS, Direction.EAST, Blocks.SMOOTH_STONE_SLAB, TOURISTS, 0.3);
        Deco.atm(b, 1, 1, F + 2, Direction.EAST);
        b.npc(12, 1, F + 3, Direction.EAST, NpcLook.GUEST_STONER, NpcPose.STAND);
        b.lightFill(1, 1, F + 1, W - 1, CEIL - 1, D - 1, 4, 13);
        b.lightFill(0, 1, 0, W, 5, F - 1, 5, 13);
    }

    // ================================================================ Car dealership
    static void carDealer(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1, H = d.height - 1;
        int F = 10, CEIL = 6;
        lot(b, d, Blocks.STONE, Blocks.SMOOTH_QUARTZ, F);
        for (int x = 0; x <= W; x++) for (int z = 2; z < F; z++) b.set(x, 0, z, Blocks.GRAY_CONCRETE);
        // Cars for sale out front, with bunting
        // ... leaving a clear walk from the street to the showroom doors at x 15..16
        for (int x = 2; x + 3 <= W - 1; x += 6) if (x + 3 < 13 || x > 18) car(b, x, 4, carColor(b));
        for (int x = 2; x <= W - 1; x += 3) {
            b.fill(x, 1, 1, x, 3, 1, Blocks.END_ROD);
            b.set(x, 4, 1, new Block[]{Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.LIME_WOOL}[(x / 3) % 4]);
        }
        b.shopkeeper(8, 1, 7, Direction.NORTH, NpcLook.CAR_SALESMAN, com.casinocraft.shop.Shop.CAR_DEALER);
        b.npc(10, 1, 7, Direction.WEST, b.pick(TOURISTS), NpcPose.STAND);
        // Glass showroom
        shell(b, 0, F, W, D, CEIL, Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE);
        for (int y = 1; y <= CEIL - 1; y++) b.fill(1, y, F, W - 1, y, F, Blocks.GLASS);
        b.fill(0, CEIL + 1, F, W, CEIL + 2, F, Blocks.BLUE_CONCRETE);
        StripBuildings.storefront(b, W, F - 1, CEIL + 2, "STRIP MOTORS", 0xFFFFFF, "New Cars - Drive Today", 0x40E0FF);
        b.doubleDoor(15, 1, F, Blocks.IRON_DOOR, Direction.NORTH, Blocks.WHITE_CONCRETE);
        checker(b, 1, F + 1, W - 1, D - 1, Blocks.SMOOTH_QUARTZ, Blocks.WHITE_CONCRETE);
        // Two show cars on turntables
        for (int x : new int[]{5, W - 9}) {
            b.fill(x - 1, 0, F + 3, x + 4, 0, F + 6, Blocks.POLISHED_DIORITE);
            car(b, x, F + 4, x < 10 ? Blocks.RED_CONCRETE : Blocks.BLACK_CONCRETE);
            b.set(x - 1, 1, F + 3, Blocks.POTTED_FERN);
        }
        // Sales desks
        for (int x : new int[]{8, 22}) {
            b.set(x, 1, D - 3, Blocks.WHITE_CONCRETE);
            b.set(x + 1, 1, D - 3, Blocks.WHITE_CONCRETE);
            b.set(x, 2, D - 3, Blocks.LANTERN);
            b.shopkeeper(x, 1, D - 2, Direction.NORTH, NpcLook.CAR_SALESMAN, com.casinocraft.shop.Shop.CAR_DEALER);
            b.set(x + 1, 1, D - 4, Builder.stair(Blocks.QUARTZ_STAIRS, Direction.NORTH, false));
            b.npc(x + 1, 1, D - 4, Direction.SOUTH, b.pick(TOURISTS), NpcPose.SIT);
        }
        Deco.tv(b, 15, 3, D - 1, true, Blocks.LIGHT_BLUE_CONCRETE);
        b.npc(15, 1, F + 8, Direction.SOUTH, NpcLook.MECHANIC, NpcPose.STAND);
        b.lightFill(1, 1, F + 1, W - 1, CEIL - 1, D - 1, 4, 13);
        b.lightFill(0, 1, 0, W, 3, F - 1, 5, 12);
    }

    // ================================================================ Parking lot
    static void parkingLot(Builder b, CasinoDesign d) {
        int W = d.width - 1, D = d.depth - 1;
        lot(b, d, Blocks.STONE, Blocks.BLACK_CONCRETE, 2);
        for (int x = 0; x <= W; x++) for (int z = 2; z <= D; z++) {
            b.set(x, 0, z, (x * 5 + z * 3) % 13 == 0 ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE);
        }
        // Two rows of stalls facing a center aisle (stalls 3 wide, cars along z)
        int[][] rows = {{3, 7}, {13, 17}};
        for (int[] row : rows) {
            for (int x = 0; x <= W; x += 3) for (int z = row[0]; z <= row[1]; z++) b.set(x, 0, z, Blocks.WHITE_CONCRETE);
            for (int x = 1; x + 1 < W; x += 3) if (b.rnd.nextInt(4) > 0) carZ(b, x, row[0] + 1, carColor(b));
        }
        // Edge: low wall, lamps and the attendant's booth by the entrance
        b.fill(0, 1, D, W, 1, D, Blocks.STONE_BRICK_WALL);
        for (int z = 2; z <= D; z++) {
            b.set(0, 1, z, Blocks.STONE_BRICK_WALL);
            b.set(W, 1, z, Blocks.STONE_BRICK_WALL);
        }
        b.air(0, 1, 9, 0, 1, 11);
        b.air(W, 1, 9, W, 1, 11);
        for (int x : new int[]{6, W - 6}) Deco.streetLamp(b, x, 1, 10, Direction.EAST, Blocks.POLISHED_BLACKSTONE_WALL, 5);
        b.fill(W - 3, 1, 9, W - 2, 3, 10, Blocks.WHITE_CONCRETE);
        b.set(W - 3, 2, 9, Blocks.GLASS);
        b.fill(W - 4, 4, 8, W - 1, 4, 11, Builder.slab(Blocks.SMOOTH_STONE_SLAB, false));
        b.npc(W - 4, 1, 10, Direction.WEST, NpcLook.VALET, NpcPose.STAND);
        b.lightFill(0, 1, 0, W, 3, D, 6, 12);
    }
}
