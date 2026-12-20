package com.casinocraft.world.design;

import com.casinocraft.GameType;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Furniture shared by the casino designs. */
final class Furnish {
    private Furnish() {}

    /** Lights set into the ceiling on a grid so no dark spot is left for mobs to spawn. */
    static void ceilingLights(Builder b, int x1, int z1, int x2, int z2, int y, int step, Block light) {
        for (int x = x1; x <= x2; x += step)
            for (int z = z1; z <= z2; z += step)
                b.set(x, y, z, light);
    }

    static void chandelier(Builder b, int x, int ceilingY, int z, Block body) {
        b.set(x, ceilingY - 1, z, Blocks.IRON_CHAIN);
        b.set(x, ceilingY - 2, z, body);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            b.set(x + d.getStepX(), ceilingY - 2, z + d.getStepZ(), Builder.stair(Blocks.QUARTZ_STAIRS, d, false));
            b.set(x + d.getStepX(), ceilingY - 3, z + d.getStepZ(), Builder.hangingLantern(Blocks.LANTERN));
        }
        b.set(x, ceilingY - 3, z, Blocks.GLOWSTONE);
    }

    /**
     * A bar counter along x at row z; the bartender works on the -z side if staffBehind is NORTH.
     * Guests sit on the other side.
     */
    static void bar(Builder b, int x1, int x2, int y, int z, Direction customers, Palette p) {
        bar(b, x1, x2, y, z, customers, p, com.casinocraft.shop.Shop.BAR);
    }

    static void bar(Builder b, int x1, int x2, int y, int z, Direction customers, Palette p, com.casinocraft.shop.Shop shop) {
        Direction staff = customers.getOpposite();
        for (int x = x1; x <= x2; x++) {
            b.set(x, y, z, p.counter());
            b.set(x, y + 1, z, Builder.slab(p.counterStairSlab(), false));
            // Back shelf with barrels and bottles
            b.set(x, y, z + staff.getStepZ() * 2, Builder.facing(Blocks.BARREL, customers));
            if ((x - x1) % 2 == 0) b.set(x, y + 1, z + staff.getStepZ() * 2, Builder.lit(Blocks.CANDLE, 3));
            else b.set(x, y + 1, z + staff.getStepZ() * 2, Blocks.BREWING_STAND);
            if ((x - x1) % 2 == 1) {
                b.set(x, y, z + customers.getStepZ(), Builder.slab(p.stool(), false));
                if (b.rnd.nextInt(3) > 0) {
                    b.npc(x, y, z + customers.getStepZ(), staff, b.pick(p.guests()), b.rnd.nextBoolean() ? NpcPose.SIT : NpcPose.DRINK);
                }
            }
        }
        b.set(x1 + 1, y + 2, z, Builder.lit(Blocks.CANDLE, 2));
        b.shopkeeper((x1 + x2) / 2, y, z + staff.getStepZ(), customers, p.bartender(), shop);
    }

    /** A cashier cage: a counter of cashier windows with bars above and a cashier behind each. */
    static void cashierCage(Builder b, int x1, int x2, int y, int z, Direction customers, Palette p) {
        Direction staff = customers.getOpposite();
        for (int x = x1; x <= x2; x++) {
            boolean window = (x - x1) % 2 == 1;
            if (window) b.game(x, y, z, GameType.CASHIER, customers);
            else b.set(x, y, z, p.counter());
            b.set(x, y + 3, z, p.trim());
            b.fill(x, y + 4, z, x, y + 4, z, p.wall());
        }
        b.connectedLine(x1, y + 1, z, x2 - x1 + 1, true, p.bars());
        b.connectedLine(x1, y + 2, z, x2 - x1 + 1, true, p.bars());
        for (int x = x1 + 1; x <= x2; x += 2) b.npc(x, y, z + staff.getStepZ(), customers, p.cashier(), NpcPose.STAND);
        // The vault: gilded stacks that look like gold but are worth nothing at the cage
        b.set(x1 + 1, y, z + staff.getStepZ() * 2, com.casinocraft.registry.ModBlocks.GILDED_BLOCK);
        b.set(x2 - 1, y, z + staff.getStepZ() * 2, com.casinocraft.registry.ModBlocks.GILDED_BLOCK);
        b.set(x1 + 1, y + 1, z + staff.getStepZ() * 2, Builder.facing(Blocks.BARREL, Direction.UP));
    }

    /** A raised stage with curtains behind and performers. */
    static void stage(Builder b, int x1, int x2, int y, int zFront, int zBack, Palette p, int ceiling) {
        b.fill(x1, y, zFront, x2, y, zBack, p.stage());
        for (int x = x1; x <= x2; x++) b.set(x, y, zFront, Builder.stair(p.counterStair(), Direction.SOUTH, false));
        b.fill(x1, y + 1, zBack + 1, x2, ceiling - 1, zBack + 1, p.curtain());
        for (int x = x1; x <= x2; x += 3) b.set(x, ceiling, (zFront + zBack) / 2, Blocks.SHROOMLIGHT);
        int mid = (x1 + x2) / 2;
        // A piano: dark keyboard with a quartz slab of keys
        b.set(mid - 3, y + 1, zBack - 1, Blocks.BLACK_CONCRETE);
        b.set(mid - 4, y + 1, zBack - 1, Blocks.BLACK_CONCRETE);
        b.set(mid - 3, y + 1, zBack - 2, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.set(mid - 4, y + 1, zBack - 2, Builder.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.set(mid + 4, y + 1, zBack - 1, Blocks.JUKEBOX);
        b.set(mid + 5, y + 1, zBack - 1, Blocks.NOTE_BLOCK);
        var perf = p.performers();
        b.npc(mid, y + 1, zFront + 1, Direction.NORTH, perf.get(0), NpcPose.SING);
        b.npc(mid - 3, y + 1, zBack - 3, Direction.NORTH, perf.get(1 % perf.size()), NpcPose.PLAY_MUSIC);
        b.npc(mid + 3, y + 1, zFront + 1, Direction.NORTH, perf.get(2 % perf.size()), NpcPose.DANCE);
        b.npc(mid - 2, y + 1, zFront + 1, Direction.NORTH, perf.get(3 % perf.size()), NpcPose.DANCE);
        if (x2 - x1 > 10) b.npc(mid + 2, y + 1, zBack - 2, Direction.NORTH, perf.get(4 % perf.size()), NpcPose.PLAY_MUSIC);
        // The audience
        for (int x = x1 + 1; x <= x2 - 1; x += 2) {
            if (b.rnd.nextInt(3) == 0) continue;
            b.npc(x, y - 0, zFront - 2 - b.rnd.nextInt(2), Direction.SOUTH, b.pick(p.guests()), b.rnd.nextInt(3) == 0 ? NpcPose.CHEER : NpcPose.STAND);
        }
    }

    /** A Big Six wheel against a wall with its host. */
    static void bigSix(Builder b, int x, int y, int z, Direction front, Palette p) {
        b.game(x, y, z, GameType.BIG_SIX, front);
        b.set(x, y + 1, z, com.casinocraft.registry.ModBlocks.GILDED_BLOCK);
        Direction side = front.getClockWise();
        b.npc(x + side.getStepX() + front.getStepX(), y, z + side.getStepZ() + front.getStepZ(), side.getOpposite(), p.dealer(), NpcPose.SING);
        b.npc(x + front.getStepX() * 2, y, z + front.getStepZ() * 2, front.getOpposite(), b.pick(p.guests()), NpcPose.CHEER);
    }

    static void plant(Builder b, int x, int y, int z, Block plant) {
        b.set(x, y, z, plant);
    }

    /** Random standing guests in an open aisle (spots must be free floor). */
    static void mingle(Builder b, Palette p, int y, int[][] spots, double chance) {
        for (int[] s : spots) {
            if (b.rnd.nextDouble() > chance) continue;
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(b.rnd.nextLong()));
            NpcPose pose = switch (b.rnd.nextInt(5)) {
                case 0 -> NpcPose.DRINK;
                case 1 -> NpcPose.CHEER;
                default -> NpcPose.STAND;
            };
            b.npc(s[0], y, s[1], d, b.pick(p.guests()), pose);
        }
    }

    static BlockState state(Block block) {
        return block.defaultBlockState();
    }

    static NpcLook pick(Builder b, java.util.List<NpcLook> list) {
        return b.pick(list);
    }
}
