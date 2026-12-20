package com.casinocraft.world.design;

import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.registry.ModBlocks;
import com.casinocraft.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/** Small furniture and details shared by every building. */
public final class Deco {
    private Deco() {}

    public static final Block[] PLANTS = {Blocks.POTTED_AZALEA, Blocks.POTTED_FLOWERING_AZALEA, Blocks.POTTED_FERN, Blocks.POTTED_BAMBOO,
            Blocks.POTTED_SPRUCE_SAPLING, Blocks.POTTED_RED_TULIP, Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_BLUE_ORCHID};

    public static BlockState persistentLeaves(Block leaves) {
        return leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    public static void plant(Builder b, int x, int y, int z) {
        b.set(x, y, z, PLANTS[b.rnd.nextInt(PLANTS.length)]);
    }

    /** A tall planter: a block of leaves on a pot base. */
    public static void bigPlant(Builder b, int x, int y, int z, Block base) {
        b.set(x, y, z, base);
        b.set(x, y + 1, z, persistentLeaves(b.rnd.nextBoolean() ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES));
    }

    /** A couch of `len` seats whose sitters face `face`. */
    public static void sofa(Builder b, int x, int y, int z, Direction face, int len, Block stairs, Block armTrapdoor) {
        Direction along = face.getClockWise();
        for (int i = 0; i < len; i++) {
            b.set(x + along.getStepX() * i, y, z + along.getStepZ() * i, Builder.stair(stairs, face.getOpposite(), false));
        }
        if (armTrapdoor != null) {
            b.set(x - along.getStepX(), y, z - along.getStepZ(), Builder.trapdoor(armTrapdoor, along, false, true));
            b.set(x + along.getStepX() * len, y, z + along.getStepZ() * len, Builder.trapdoor(armTrapdoor, along.getOpposite(), false, true));
        }
    }

    /** A couch with guests sitting on some of the seats. */
    public static void sofaWithGuests(Builder b, int x, int y, int z, Direction face, int len, Block stairs, Block arm, List<NpcLook> guests, double chance) {
        sofa(b, x, y, z, face, len, stairs, arm);
        Direction along = face.getClockWise();
        for (int i = 0; i < len; i++) {
            if (b.rnd.nextDouble() < chance) {
                NpcPose pose = b.rnd.nextInt(3) == 0 ? NpcPose.DRINK : NpcPose.SIT;
                b.npc(x + along.getStepX() * i, y, z + along.getStepZ() * i, face, b.pick(guests), pose);
            }
        }
    }

    /** A small table: a fence post with a carpet top. */
    public static void table(Builder b, int x, int y, int z, Block fence, Block top) {
        b.set(x, y, z, fence);
        b.set(x, y + 1, z, top);
    }

    /** A table with a chair on each open side. */
    public static void diningSet(Builder b, int x, int y, int z, Block fence, Block top, Block chairStairs, List<NpcLook> guests, double chance) {
        table(b, x, y, z, fence, top);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int cx = x + d.getStepX(), cz = z + d.getStepZ();
            b.set(cx, y, cz, Builder.stair(chairStairs, d, false));
            if (guests != null && b.rnd.nextDouble() < chance) b.npc(cx, y, cz, d.getOpposite(), b.pick(guests), b.rnd.nextBoolean() ? NpcPose.SIT : NpcPose.DRINK);
        }
    }

    /** A floor lamp. */
    public static void lamp(Builder b, int x, int y, int z, Block post) {
        b.set(x, y, z, post);
        b.set(x, y + 1, z, post);
        b.set(x, y + 2, z, Blocks.LANTERN);
    }

    /** A street lamp: wall post with a hanging lantern arm. */
    public static void streetLamp(Builder b, int x, int y, int z, Direction arm, Block post, int height) {
        b.fill(x, y, z, x, y + height - 1, z, post);
        b.set(x, y + height, z, Blocks.POLISHED_BLACKSTONE_SLAB);
        b.set(x + arm.getStepX(), y + height, z + arm.getStepZ(), Blocks.POLISHED_BLACKSTONE_SLAB);
        b.set(x + arm.getStepX(), y + height - 1, z + arm.getStepZ(), Builder.hangingLantern(Blocks.LANTERN));
    }

    /** A rug with a border. */
    public static void rug(Builder b, int x1, int z1, int x2, int z2, int y, Block inner, Block border) {
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++)
                b.set(x, y, z, x == x1 || x == x2 || z == z1 || z == z2 ? border : inner);
    }

    /** A framed picture set into a wall, centered at (x, y, z) on the given plane. */
    public static void picture(Builder b, int x, int y, int z, boolean alongX, Block frame, Block art) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                Block blk = (i == 0 && j == 0) ? art : frame;
                if (alongX) b.set(x + i, y + j, z, blk);
                else b.set(x, y + j, z + i, blk);
            }
        }
    }

    /** A wall TV: black frame around a glowing screen, 3 wide and 2 tall. */
    public static void tv(Builder b, int x, int y, int z, boolean alongX, Block screen) {
        for (int i = -2; i <= 2; i++) {
            for (int j = -1; j <= 2; j++) {
                boolean edge = i == -2 || i == 2 || j == -1 || j == 2;
                Block blk = edge ? Blocks.BLACK_CONCRETE : screen;
                if (alongX) b.set(x + i, y + j, z, blk);
                else b.set(x, y + j, z + i, blk);
            }
        }
    }

    /** An ATM against a wall, screen facing `face`. */
    public static void atm(Builder b, int x, int y, int z, Direction face) {
        b.set(x, y, z, Blocks.POLISHED_ANDESITE);
        b.set(x, y + 1, z, Builder.facing(Blocks.OBSERVER, face.getOpposite()));
        b.set(x, y + 2, z, Blocks.LIGHT_GRAY_CONCRETE);
        b.set(x + face.getStepX(), y + 1, z + face.getStepZ(), Builder.facing(Blocks.STONE_BUTTON, face)
                .setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL));
    }

    /** A vending machine, front facing `face`. */
    public static void vending(Builder b, int x, int y, int z, Direction face, Block body) {
        b.set(x, y, z, body);
        b.set(x, y + 1, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
        b.set(x, y + 2, z, body);
    }

    /** Velvet rope: posts with chains between them, along x (alongX) or z. */
    public static void rope(Builder b, int x, int y, int z, int len, boolean alongX) {
        for (int i = 0; i < len; i++) {
            int px = alongX ? x + i : x, pz = alongX ? z : z + i;
            if (i % 3 == 0) {
                b.set(px, y, pz, Blocks.POLISHED_BLACKSTONE_WALL);
                b.set(px, y + 1, pz, ModBlocks.GILDED_BLOCK == null ? Blocks.YELLOW_CONCRETE : ModBlocks.GILDED_BLOCK);
            } else {
                b.set(px, y + 1, pz, Blocks.IRON_CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                        alongX ? Direction.Axis.X : Direction.Axis.Z));
            }
        }
    }

    /** A planter box with a small tree. */
    public static void palm(Builder b, int x, int y, int z, int h) {
        b.fill(x, y, z, x, y + h - 1, z, Blocks.JUNGLE_LOG);
        BlockState leaves = persistentLeaves(Blocks.JUNGLE_LEAVES);
        int top = y + h;
        b.set(x, top, z, leaves);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            b.set(x + d.getStepX(), top, z + d.getStepZ(), leaves);
            b.set(x + d.getStepX() * 2, top - 1, z + d.getStepZ() * 2, leaves);
            b.set(x + d.getStepX() * 3, top - 2, z + d.getStepZ() * 3, leaves);
        }
        b.set(x + 1, top, z + 1, leaves);
        b.set(x - 1, top, z - 1, leaves);
        b.set(x + 1, top, z - 1, leaves);
        b.set(x - 1, top, z + 1, leaves);
        b.set(x, top + 1, z, leaves);
    }

    /** A square fountain with a center jet, 5 x 5 at (x, z) top-left. */
    public static void fountain(Builder b, int x, int y, int z, Block rim, Block center) {
        for (int i = 0; i < 5; i++)
            for (int j = 0; j < 5; j++) {
                boolean edge = i == 0 || i == 4 || j == 0 || j == 4;
                b.set(x + i, y - 1, z + j, Blocks.PRISMARINE_BRICKS);
                b.set(x + i, y, z + j, edge ? rim : Blocks.WATER);
            }
        b.set(x + 2, y, z + 2, center);
        b.set(x + 2, y + 1, z + 2, center);
        b.set(x + 2, y + 2, z + 2, Blocks.SEA_LANTERN);
        for (int[] c : new int[][]{{0, 0}, {4, 0}, {0, 4}, {4, 4}}) b.set(x + c[0], y + 1, z + c[1], Blocks.SEA_LANTERN);
    }

    /** A pool table: green felt (moss carpet) on a dark wood frame, 2 x 3. */
    public static void poolTable(Builder b, int x, int y, int z, boolean alongX) {
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 2; j++) {
                int px = x + (alongX ? i : j), pz = z + (alongX ? j : i);
                b.set(px, y, pz, Builder.slab(Blocks.DARK_OAK_SLAB, true));
                b.set(px, y + 1, pz, Blocks.GREEN_CARPET);
            }
    }

    /** A dancer's pole: a glowing rod from floor to ceiling. */
    public static void pole(Builder b, int x, int y1, int y2, int z) {
        if (com.casinocraft.Edition.CLEAN) return;
        for (int y = y1; y <= y2; y++) b.set(x, y, z, Blocks.END_ROD);
    }

    /** A DJ booth facing `face`: decks, speakers and lights. */
    public static void djBooth(Builder b, int x, int y, int z, Direction face, Block body) {
        Direction side = face.getClockWise();
        for (int i = -2; i <= 2; i++) {
            int px = x + side.getStepX() * i, pz = z + side.getStepZ() * i;
            b.set(px, y, pz, body);
            b.set(px, y + 1, pz, Math.abs(i) == 2 ? Blocks.NOTE_BLOCK : Math.abs(i) == 1 ? Blocks.JUKEBOX : Blocks.BLACK_CONCRETE);
        }
        Direction back = face.getOpposite();
        for (int i : new int[]{-3, 3}) {
            int px = x + side.getStepX() * i, pz = z + side.getStepZ() * i;
            b.fill(px, y, pz, px, y + 2, pz, Blocks.NOTE_BLOCK);
            b.set(px, y + 3, pz, Blocks.END_ROD);
        }
        b.npc(x + back.getStepX(), y, z + back.getStepZ(), face, NpcLook.DJ, NpcPose.DJ);
    }

    /**
     * A restroom inside the box (y = floor level, the floor below is retiled): stalls along the
     * high-z wall, sinks with mirrors along the low-x wall.
     */
    public static void restroom(Builder b, int x1, int z1, int x2, int z2, int y, int ceiling, Block floorA, Block floorB) {
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++) b.set(x, y - 1, z, (x + z) % 2 == 0 ? floorA : floorB);
        for (int x0 = x1 + 2; x0 + 1 <= x2; x0 += 3) {
            b.set(x0, y, z2, Builder.stair(Blocks.QUARTZ_STAIRS, Direction.SOUTH, false));
            b.set(x0 + 1, y, z2, Blocks.WHITE_CONCRETE);
            b.set(x0 + 1, y + 1, z2, Blocks.WHITE_CONCRETE);
            b.set(x0 + 1, y, z2 - 1, Blocks.WHITE_CONCRETE);
            b.set(x0 + 1, y + 1, z2 - 1, Blocks.WHITE_CONCRETE);
            if (x0 - 1 >= x1 + 1) {
                b.set(x0 - 1, y, z2, Blocks.WHITE_CONCRETE);
                b.set(x0 - 1, y + 1, z2, Blocks.WHITE_CONCRETE);
                b.set(x0 - 1, y, z2 - 1, Blocks.WHITE_CONCRETE);
                b.set(x0 - 1, y + 1, z2 - 1, Blocks.WHITE_CONCRETE);
            }
            b.door(x0, y, z2 - 1, Blocks.BIRCH_DOOR, Direction.NORTH, false);
        }
        for (int z = z1; z <= z2 - 3; z += 2) {
            b.set(x1, y, z, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
            b.set(x1, y + 1, z, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        }
        b.set(x2, y, z1, Blocks.CAULDRON);
        b.set((x1 + x2) / 2, ceiling, (z1 + z2) / 2, Blocks.SEA_LANTERN);
    }

    /** A hotel room furnished inside the box (interior, y = floor level). Bed against the high-z wall. */
    public static void hotelRoom(Builder b, int x1, int z1, int x2, int z2, int y, Block bed, Block carpet, Block wood) {
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) b.set(x, y, z, carpet);
        int bx = (x1 + x2) / 2;
        b.bed(bx, y + 1, z2, Direction.NORTH, bed);
        b.bed(bx + 1, y + 1, z2, Direction.NORTH, bed);
        b.set(bx - 1, y + 1, z2, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(bx - 1, y + 2, z2, Blocks.LANTERN);
        b.set(bx + 2, y + 1, z2, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(bx + 2, y + 2, z2, Blocks.LANTERN);
        b.set(x1, y + 1, z1 + 1, Builder.facing(Blocks.CHISELED_BOOKSHELF, Direction.EAST));
        b.set(x2, y + 1, z1 + 1, Blocks.POTTED_FERN);
        b.set(x2, y + 1, z1 + 2, Builder.stair(wood == null ? Blocks.OAK_STAIRS : Blocks.SPRUCE_STAIRS, Direction.EAST, false));
    }

    /** A connected glass pane wall line (true = along x). */
    public static void glassLine(Builder b, int x, int y1, int y2, int z, int len, boolean alongX, Block pane) {
        for (int y = y1; y <= y2; y++) b.connectedLine(x, y, z, len, alongX, pane);
    }

    /** Neon strip: alternating neon colors along x at (y, z). */
    public static void neonStrip(Builder b, int x1, int x2, int y, int z, String... colors) {
        for (int x = x1; x <= x2; x++) b.set(x, y, z, ModBlocks.NEON.get(colors[Math.floorMod(x, colors.length)]));
    }

    public static Block neon(String color) {
        return ModBlocks.NEON.get(color);
    }

    /** The walls of a box with doorway openings carved afterward by callers. */
    public static void box(Builder b, int x1, int y1, int z1, int x2, int y2, int z2, Block wall) {
        b.walls(x1, y1, z1, x2, y2, z2, wall.defaultBlockState());
    }


    /** A velvet-rope gate of `len` blocks, which lets players with enough credits into the room `into`. */
    public static void highLimitGate(Builder b, int x, int y, int z, int len, boolean alongX, Direction into) {
        for (int i = 0; i < len; i++) {
            int px = alongX ? x + i : x, pz = alongX ? z : z + i;
            b.air(px, y, pz, px, y + 3, pz);
            b.set(px, y, pz, Builder.facing(com.casinocraft.registry.ModBlocks.VELVET_ROPE, into));
        }
    }
}
