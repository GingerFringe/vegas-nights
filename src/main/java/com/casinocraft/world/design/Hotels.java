package com.casinocraft.world.design;

import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.registry.ModBlocks;
import com.casinocraft.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/** Hotel interiors shared by the hotel tower and the hotel-casino: suites, elevators and Jose's penthouse. */
final class Hotels {
    private Hotels() {}

    static final List<NpcLook> GUESTS = List.of(NpcLook.GUEST_ROBE, NpcLook.GUEST_TOURIST, NpcLook.GUEST_HAWAIIAN,
            NpcLook.GUEST_CASUAL, NpcLook.GUEST_SUNHAT, NpcLook.GUEST_TRUNKS, NpcLook.GUEST_BACHELORETTE, NpcLook.GUEST_SUNDRESS, NpcLook.GUEST_POLO);

    /**
     * A hotel suite inside x1..x2 (at least 14 wide) from row `near` (next to the corridor wall)
     * to row `far` (the outer wall), floor at y, ceiling at `top`. The entrance door goes in the
     * corridor wall. Inside: a bathroom with a tub, toilet and sink, a double bed with nightstands,
     * a lounge with a sofa facing a wall TV, a minibar, a desk and plants.
     */
    static void suite(Builder b, int x1, int x2, int near, int far, int y, int top, Block bed, Block carpet, Block wood, boolean guests) {
        int s = far > near ? 1 : -1;
        int depth = Math.abs(far - near);
        Direction toCorridor = s > 0 ? Direction.NORTH : Direction.SOUTH;
        Direction toFar = toCorridor.getOpposite();
        // z of row i (0 = by the corridor)
        java.util.function.IntUnaryOperator z = i -> near + s * i;
        for (int x = x1; x <= x2; x++) for (int i = 0; i <= depth; i++) b.set(x, y, z.applyAsInt(i), carpet);
        // Entrance
        int doorX = x1 + 7;
        b.door(doorX, y + 1, near - s, Blocks.DARK_OAK_DOOR, toCorridor, false);

        // Bathroom in the corner by the corridor: x1..x1+4, rows 0..3
        for (int x = x1; x <= x1 + 4; x++) for (int i = 0; i <= 3; i++) b.set(x, y, z.applyAsInt(i), (x + i) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(x1 + 5, y + 1, z.applyAsInt(0), x1 + 5, top - 1, z.applyAsInt(0), Blocks.SMOOTH_QUARTZ);
        for (int i = 0; i <= 4; i++) b.fill(x1 + 5, y + 1, z.applyAsInt(i), x1 + 5, top - 1, z.applyAsInt(i), Blocks.SMOOTH_QUARTZ);
        for (int x = x1; x <= x1 + 5; x++) b.fill(x, y + 1, z.applyAsInt(4), x, top - 1, z.applyAsInt(4), Blocks.SMOOTH_QUARTZ);
        b.door(x1 + 5, y + 1, z.applyAsInt(2), Blocks.BIRCH_DOOR, Direction.EAST, false);
        // sink with a mirror, toilet, tub
        b.set(x1, y + 1, z.applyAsInt(0), Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.set(x1, y + 2, z.applyAsInt(0), Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, toFar));
        b.set(x1, y + 3, z.applyAsInt(0) - s, Blocks.GLASS);
        b.set(x1 + 2, y + 1, z.applyAsInt(0), Builder.stair(Blocks.QUARTZ_STAIRS, toCorridor, false));
        b.set(x1 + 3, y + 1, z.applyAsInt(0), Blocks.WHITE_CONCRETE);
        b.set(x1 + 3, y + 2, z.applyAsInt(0), Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        for (int x = x1; x <= x1 + 1; x++) for (int i = 2; i <= 3; i++)
            b.set(x, y + 1, z.applyAsInt(i), Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.set(x1 + 3, y + 1, z.applyAsInt(3), Blocks.WHITE_CARPET);
        b.set(x1 + 2, top, z.applyAsInt(1), Blocks.SEA_LANTERN);
        b.set(x1 + 4, y + 1, z.applyAsInt(3), Blocks.POTTED_BAMBOO);

        // TV on the bathroom wall (its far face) with a sofa in front
        for (int x = x1 + 1; x <= x1 + 3; x++) {
            b.set(x, y + 2, z.applyAsInt(4), Blocks.BLACK_CONCRETE);
            b.set(x, y + 3, z.applyAsInt(4), Blocks.BLACK_CONCRETE);
        }
        b.set(x1 + 2, y + 2, z.applyAsInt(4) + s, Blocks.AIR);
        b.set(x1 + 2, y + 1, z.applyAsInt(5), Builder.slab(Blocks.DARK_OAK_SLAB, false));
        Direction sofaFace = toCorridor;
        Deco.sofa(b, sofaFace == Direction.NORTH ? x1 + 3 : x1 + 1, y + 1, z.applyAsInt(7), sofaFace, 3, wood == Blocks.SPRUCE_PLANKS ? Blocks.SPRUCE_STAIRS : Blocks.DARK_OAK_STAIRS, null);
        b.set(x1, y + 1, z.applyAsInt(7), Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(x1, y + 2, z.applyAsInt(7), Blocks.POTTED_FERN);
        b.set(x1 + 4, y + 1, z.applyAsInt(7), Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(x1 + 4, y + 2, z.applyAsInt(7), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        if (depth >= 9) b.set(x1 + 2, y + 1, z.applyAsInt(depth), Blocks.POTTED_AZALEA);

        // Bed against the outer wall, nightstands with lanterns
        int bx = x2 - 4;
        b.bed(bx, y + 1, far, toCorridor, bed);
        b.bed(bx + 1, y + 1, far, toCorridor, bed);
        b.set(bx - 1, y + 1, far, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(bx - 1, y + 2, far, Blocks.LANTERN);
        b.set(bx + 2, y + 1, far, Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(bx + 2, y + 2, far, Blocks.LANTERN);
        b.set(bx, y + 1, far - 2 * s, Blocks.WHITE_CARPET);
        b.set(bx + 1, y + 1, far - 2 * s, Blocks.WHITE_CARPET);
        // Desk with a chair and a lamp
        b.set(x1 + 7, y + 1, far, wood);
        b.set(x1 + 8, y + 1, far, wood);
        b.set(x1 + 7, y + 2, far, Blocks.LANTERN);
        b.set(x1 + 8, y + 2, far, Builder.facing(Blocks.CHISELED_BOOKSHELF, toCorridor));
        b.set(x1 + 7, y + 1, far - s, Builder.stair(Blocks.DARK_OAK_STAIRS, toCorridor, false));
        // Minibar and a wardrobe by the door
        b.set(x2, y + 1, z.applyAsInt(0), wood);
        b.set(x2, y + 2, z.applyAsInt(0), Blocks.BREWING_STAND);
        b.set(x2, y + 1, z.applyAsInt(1), Builder.facing(Blocks.BARREL, Direction.UP));
        b.set(x2, y + 2, z.applyAsInt(1), Blocks.FLOWER_POT);
        b.fill(x2, y + 1, z.applyAsInt(3), x2, y + 2, z.applyAsInt(3), Blocks.SPRUCE_PLANKS);
        b.set(x2, y + 3, z.applyAsInt(3), Builder.slab(Blocks.SPRUCE_SLAB, false));
        b.set(x2, y + 1, z.applyAsInt(5), Blocks.POTTED_AZALEA);
        // A sitting area on a rug in the middle of the room: a little table for two and a floor lamp
        if (depth >= 9 && x2 - x1 >= 12) {
            int r1 = Math.min(z.applyAsInt(3), z.applyAsInt(7)), r2 = Math.max(z.applyAsInt(3), z.applyAsInt(7));
            Deco.rug(b, x1 + 7, r1, x1 + 11, r2, y, Blocks.WHITE_WOOL, Blocks.GRAY_WOOL);
            Block chair = wood == Blocks.BIRCH_PLANKS ? Blocks.BIRCH_STAIRS : Blocks.DARK_OAK_STAIRS;
            Block fence = wood == Blocks.BIRCH_PLANKS ? Blocks.BIRCH_FENCE : Blocks.DARK_OAK_FENCE;
            Deco.table(b, x1 + 9, y + 1, z.applyAsInt(5), fence, Blocks.WHITE_CARPET);
            b.set(x1 + 8, y + 1, z.applyAsInt(5), Builder.stair(chair, Direction.WEST, false));
            b.set(x1 + 10, y + 1, z.applyAsInt(5), Builder.stair(chair, Direction.EAST, false));
            b.set(x1 + 9, y + 3, z.applyAsInt(5), Blocks.AIR);
            Deco.lamp(b, x1 + 11, y + 1, z.applyAsInt(3), fence);
        }
        // Lights
        b.set(x1 + 2, top, z.applyAsInt(6), Blocks.SEA_LANTERN);
        b.set(bx, top, far - 3 * s, Blocks.SEA_LANTERN);
        b.set(doorX, top, z.applyAsInt(2), Blocks.SEA_LANTERN);
        if (guests && b.rnd.nextInt(3) == 0) b.npc(x1 + 2, y + 1, z.applyAsInt(8), toCorridor, b.pick(GUESTS), NpcPose.SIT);
        if (guests && b.rnd.nextInt(3) == 0) b.npc(x2 - 2, y + 1, z.applyAsInt(depth - 3), toFar, b.pick(GUESTS), NpcPose.DRINK);
    }

    /** An elevator stop: the plate in the floor at y and a little call-panel lamp beside it. */
    static void elevator(Builder b, int x, int y, int z) {
        b.set(x, y, z, ModBlocks.ELEVATOR);
        b.air(x, y + 1, z, x, y + 2, z);
    }

    /**
     * Jose's penthouse inside x1..x2, z1..z2 (floor at y, ceiling at top). Players come in at the
     * west end, where his doorman takes the buy-in; Jose comes out at the far east end, by his
     * desk. Pillars and furniture give cover from his gun.
     */
    static void penthouse(Builder b, int x1, int x2, int z1, int z2, int y, int top) {
        int cz = (z1 + z2) / 2;
        for (int x = x1; x <= x2; x++)
            for (int z = z1; z <= z2; z++) {
                boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                b.set(x, y, z, edge ? Blocks.POLISHED_BLACKSTONE : ((x + z) % 2 == 0 ? Blocks.BLACK_CONCRETE : Blocks.POLISHED_BLACKSTONE_BRICKS));
            }
        b.air(x1, y + 1, z1, x2, top - 1, z2);
        // Red carpet runner from the foyer to the desk
        b.fill(x1 + 5, y, cz - 1, x2 - 4, y, cz + 1, Blocks.RED_WOOL);
        // Foyer wall with an opening
        int fx = x1 + 4;
        b.fill(fx, y + 1, z1, fx, top - 1, z2, Blocks.POLISHED_BLACKSTONE_BRICKS);
        b.air(fx, y + 1, cz - 2, fx, y + 3, cz + 2);
        b.fill(fx, y + 4, cz - 2, fx, y + 4, cz + 2, ModBlocks.GILDED_BLOCK);
        for (int z = z1 + 1; z < z2; z += 3) b.set(x1, y + 2, z, Blocks.LANTERN);
        b.set(x1 + 1, y + 1, z1, Blocks.POTTED_DEAD_BUSH);
        b.set(x1 + 1, y + 1, z2, Blocks.POTTED_DEAD_BUSH);
        // Pillars for cover
        for (int x = fx + 5; x < x2 - 6; x += 6)
            for (int z : new int[]{z1 + 4, z2 - 4}) {
                b.fill(x, y + 1, z, x, top - 1, z, Blocks.QUARTZ_PILLAR);
                b.set(x, y + 1, z, Blocks.CHISELED_QUARTZ_BLOCK);
            }
        // Low cover: sofas and planters across the room
        for (int x = fx + 8; x < x2 - 8; x += 6) {
            Deco.sofa(b, x, y + 1, cz - 4, Direction.SOUTH, 3, Blocks.RED_NETHER_BRICK_STAIRS, Blocks.DARK_OAK_TRAPDOOR);
            b.set(x + 1, y + 1, cz + 4, Blocks.MOSS_BLOCK);
            b.set(x + 1, y + 2, cz + 4, Deco.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES));
            b.set(x, y + 1, cz + 4, Blocks.DARK_OAK_PLANKS);
            b.set(x + 2, y + 1, cz + 4, Blocks.DARK_OAK_PLANKS);
        }
        // The bar along the north wall
        for (int x = fx + 4; x <= fx + 12 && x < x2 - 6; x++) {
            b.set(x, y + 1, z1 + 1, Blocks.DARK_OAK_PLANKS);
            b.set(x, y + 2, z1 + 1, Builder.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
            if (x % 3 == 0) b.set(x, y + 3, z1 + 1, Blocks.BREWING_STAND);
        }
        // Pool table and a jukebox along the south wall
        Deco.poolTable(b, fx + 5, y + 1, z2 - 1, true);
        b.set(fx + 11, y + 1, z2, Blocks.JUKEBOX);
        // Jose's desk at the far end, under his portrait, with gold trim
        int dx = x2 - 3;
        b.fill(dx, y + 1, cz - 2, dx, y + 1, cz + 2, Blocks.DARK_OAK_PLANKS);
        b.fill(dx, y + 2, cz - 2, dx, y + 2, cz + 2, Builder.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        b.set(dx, y + 3, cz - 2, Blocks.LANTERN);
        b.set(dx, y + 3, cz + 2, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        b.set(x2 - 1, y + 1, cz, Builder.stair(Blocks.RED_NETHER_BRICK_STAIRS, Direction.WEST, false));
        b.fill(x2, y + 1, cz - 3, x2, top - 1, cz + 3, Blocks.BOOKSHELF);
        Deco.picture(b, x2, y + 4, cz, false, ModBlocks.GILDED_BLOCK, Blocks.RED_GLAZED_TERRACOTTA);
        for (int z : new int[]{cz - 5, cz + 5}) {
            b.set(x2 - 1, y + 1, z, Blocks.DECORATED_POT);
            b.set(x2 - 1, y + 2, z, Blocks.POTTED_BAMBOO);
        }
        // Chandeliers and lights
        for (int x = fx + 6; x < x2; x += 8) Furnish.chandelier(b, x, top, cz, ModBlocks.GILDED_BLOCK);
        for (int x = x1 + 2; x < x2; x += 4)
            for (int z = z1 + 2; z < z2; z += 5) b.set(x, top, z, Blocks.SHROOMLIGHT);
    }

    /** The doorman who takes the buy-in, Jose comes out `depth` blocks behind him; and two henchmen. */
    static void bossGate(Builder b, int x, int y, int z, Direction looking, int depth) {
        // They stand just inside, either side of the 5-wide opening, so the way in stays clear.
        Direction in = looking.getOpposite(), side = looking.getClockWise();
        int gx = x + in.getStepX(), gz = z + in.getStepZ();
        b.talker(gx + side.getStepX() * 3, y, gz + side.getStepZ() * 3, looking, NpcLook.HENCHMAN, NpcPose.STAND, "boss_gate:" + depth);
        b.talker(gx - side.getStepX() * 3, y, gz - side.getStepZ() * 3, looking, NpcLook.HENCHMAN, NpcPose.SMOKE, "henchman");
        b.talker(gx + in.getStepX() * 2 + side.getStepX() * 4, y, gz + in.getStepZ() * 2 + side.getStepZ() * 4, side.getOpposite(), NpcLook.HENCHMAN, NpcPose.STAND, "henchman");
    }
}
