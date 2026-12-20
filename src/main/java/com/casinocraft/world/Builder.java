package com.casinocraft.world;

import com.casinocraft.GameType;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.List;
import java.util.Random;

/**
 * Helpers for writing casino designs in local coordinates. Local north (-z) is the street
 * side with the entrance; the building extends toward +z.
 */
public final class Builder {
    public final BlockSink sink;
    public final Random rnd;
    /** Everything placed so far, so later steps (like lighting) can see the layout. */
    private final java.util.HashMap<Long, BlockState> placed = new java.util.HashMap<>();

    public Builder(BlockSink sink, long seed) {
        this.sink = new BlockSink() {
            @Override
            public void set(int x, int y, int z, BlockState state) {
                placed.put(key(x, y, z), state);
                sink.set(x, y, z, state);
            }

            @Override
            public void npc(double x, double y, double z, float yaw, NpcLook look, NpcPose pose, com.casinocraft.shop.Shop shop) {
                sink.npc(x, y, z, yaw, look, pose, shop);
            }

            @Override
            public void npc(double x, double y, double z, float yaw, NpcLook look, NpcPose pose, com.casinocraft.shop.Shop shop, String role, int walk) {
                sink.npc(x, y, z, yaw, look, pose, shop, role, walk);
            }

            @Override
            public void sign(int x, int y, int z, String text, int color, int span) {
                sink.sign(x, y, z, text, color, span);
            }
        };
        this.rnd = new Random(seed);
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFF) << 42) | ((long) (y & 0xFFFFF) << 22) | (z & 0x3FFFFF);
    }

    /** The block this design placed at a position, or null if it placed nothing there. */
    public BlockState get(int x, int y, int z) {
        return placed.get(key(x, y, z));
    }

    public boolean isAir(int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s != null && s.isAir();
    }

    public void set(int x, int y, int z, BlockState s) {
        sink.set(x, y, z, s);
    }

    /**
     * Hidden light blocks on a grid through every open space in the box, so no corner is
     * left dark. Only cells this design cleared to air are used.
     */
    public void lightFill(int x1, int y1, int z1, int x2, int y2, int z2, int step, int level) {
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, level);
        for (int x = x1; x <= x2; x += step)
            for (int z = z1; z <= z2; z += step)
                for (int y = y1; y <= y2; y += step)
                    if (isAir(x, y, z)) sink.set(x, y, z, light);
    }

    /**
     * A closed entrance door in a wall whose street side is `out`: it faces into the building, so
     * it swings inward, hinged toward `hinge`. Iron doors get pressure plates on both sides.
     */
    public void frontDoor(int x, int y, int z, Block door, Direction out, Direction hinge) {
        Direction in = out.getOpposite();
        var side = hinge == in.getCounterClockWise()
                ? net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT
                : net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT;
        BlockState s = door.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, in)
                .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, false)
                .setValue(net.minecraft.world.level.block.DoorBlock.HINGE, side);
        sink.set(x, y, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        sink.set(x, y + 1, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        if (door == Blocks.IRON_DOOR) {
            for (Direction d : new Direction[]{out, in}) {
                int px = x + d.getStepX(), pz = z + d.getStepZ();
                if (isAir(px, y, pz)) sink.set(px, y, pz, Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE.defaultBlockState());
            }
        }
    }

    /**
     * A closed double door at (x, y, z) and the next block along the wall (+x when the street, the
     * `out` side, is north), set into a proper frame: any gap beside the pair or above it is filled
     * with `frame`, so the doors sit flush in the wall. Both doors swing inward, hinged on the
     * outer sides.
     */
    public void doubleDoor(int x, int y, int z, Block door, Direction out, Block frame) {
        Direction in = out.getOpposite();
        Direction along = in.getCounterClockWise(); // +x when out is NORTH
        int x2 = x + along.getStepX(), z2 = z + along.getStepZ();
        frontDoor(x, y, z, door, out, along.getOpposite());
        frontDoor(x2, y, z2, door, out, along);
        BlockState f = frame.defaultBlockState();
        for (int i = -1; i <= 2; i++) {
            int fx = x + along.getStepX() * i, fz = z + along.getStepZ() * i;
            if (i == -1 || i == 2)
                for (int dy = 0; dy <= 1; dy++) if (isAir(fx, y + dy, fz)) sink.set(fx, y + dy, fz, f);
            if (isAir(fx, y + 2, fz)) sink.set(fx, y + 2, fz, f);
        }
    }

    /** A shopkeeper NPC that players can right-click to buy from. */
    public void shopkeeper(int x, int y, int z, Direction looking, NpcLook look, com.casinocraft.shop.Shop shop) {
        sink.npc(x + 0.5, y, z + 0.5, yaw(looking), look, NpcPose.STAND, shop);
    }

    /** A bed whose head is at (x, y, z) and foot one block toward `foot`. */
    public void bed(int x, int y, int z, Direction foot, Block bed) {
        BlockState s = bed.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, foot.getOpposite());
        sink.set(x, y, z, s.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        sink.set(x + foot.getStepX(), y, z + foot.getStepZ(), s.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
    }

    /**
     * A door (two halves) facing the given direction. A door placed beside a matching one is
     * hinged on the other side, so a pair makes a proper double door that opens clear of the doorway.
     */
    public void door(int x, int y, int z, Block door, Direction facing, boolean open) {
        Direction left = facing.getCounterClockWise();
        BlockState beside = get(x + left.getStepX(), y, z + left.getStepZ());
        boolean pair = beside != null && beside.getBlock() == door && beside.getValue(net.minecraft.world.level.block.DoorBlock.FACING) == facing
                && beside.getValue(net.minecraft.world.level.block.DoorBlock.HINGE) == net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT;
        BlockState s = door.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, facing)
                .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, open)
                .setValue(net.minecraft.world.level.block.DoorBlock.HINGE, pair
                        ? net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT
                        : net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT);
        sink.set(x, y, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        sink.set(x, y + 1, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
    }

    /**
     * Last pass over a finished design: a hanging lantern with nothing above it gets a chain up to
     * the ceiling, and small things that need a block under them (lanterns, candles, torches,
     * carpets, pots) are dropped if they would sit on air and break as soon as anything updates.
     */
    public void finish() {
        for (var e : new java.util.ArrayList<>(placed.entrySet())) {
            long k = e.getKey();
            int x = (int) (k << 0 >> 42), y = (int) (k << 22 >> 44), z = (int) (k << 42 >> 42);
            BlockState s = e.getValue();
            if (get(x, y, z) != s) continue;
            Block bl = s.getBlock();
            if (bl instanceof LanternBlock && s.getValue(LanternBlock.HANGING)) {
                if (solid(x, y + 1, z)) continue;
                int top = -1;
                for (int dy = 1; dy <= 8; dy++) {
                    BlockState a = get(x, y + dy, z);
                    if (a == null || !a.isAir() && !a.is(Blocks.LIGHT)) {
                        if (a != null) top = y + dy;
                        break;
                    }
                }
                if (top > 0) for (int cy = y + 1; cy < top; cy++) sink.set(x, cy, z, Blocks.IRON_CHAIN.defaultBlockState());
                else if (solid(x, y - 1, z)) sink.set(x, y, z, s.setValue(LanternBlock.HANGING, false));
                else sink.set(x, y, z, Blocks.AIR.defaultBlockState());
            } else if ((bl instanceof LanternBlock || bl instanceof net.minecraft.world.level.block.CandleBlock
                    || bl instanceof net.minecraft.world.level.block.CarpetBlock || bl instanceof net.minecraft.world.level.block.FlowerPotBlock
                    || bl == Blocks.TORCH || bl == Blocks.SOUL_TORCH || bl == Blocks.REDSTONE_TORCH) && !solid(x, y - 1, z)) {
                BlockState below = get(x, y - 1, z);
                if (below != null && below.isAir()) sink.set(x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** True when the design put something other than air (or a light block) at this position. */
    private boolean solid(int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s != null && !s.isAir() && !s.is(Blocks.LIGHT);
    }

    public void set(int x, int y, int z, Block b) {
        sink.set(x, y, z, b.defaultBlockState());
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    sink.set(x, y, z, s);
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        fill(x1, y1, z1, x2, y2, z2, b.defaultBlockState());
    }

    /** Four walls of a box (no floor or roof). */
    public void walls(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        fill(x1, y1, z1, x2, y2, z1, s);
        fill(x1, y1, z2, x2, y2, z2, s);
        fill(x1, y1, z1, x1, y2, z2, s);
        fill(x2, y1, z1, x2, y2, z2, s);
    }

    public void air(int x1, int y1, int z1, int x2, int y2, int z2) {
        fill(x1, y1, z1, x2, y2, z2, Blocks.AIR);
    }

    public static BlockState facing(Block b, Direction d) {
        BlockState s = b.defaultBlockState();
        if (s.hasProperty(HorizontalDirectionalBlock.FACING)) return s.setValue(HorizontalDirectionalBlock.FACING, d);
        if (s.hasProperty(BlockStateProperties.FACING)) return s.setValue(BlockStateProperties.FACING, d);
        return s;
    }

    public static BlockState stair(Block b, Direction d, boolean upsideDown) {
        return b.defaultBlockState().setValue(StairBlock.FACING, d).setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    public static BlockState hangingLantern(Block b) {
        return b.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    public static BlockState trapdoor(Block b, Direction d, boolean top, boolean open) {
        return b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, d)
                .setValue(BlockStateProperties.HALF, top ? Half.TOP : Half.BOTTOM).setValue(BlockStateProperties.OPEN, open);
    }

    public static BlockState lit(Block b, int candles) {
        BlockState s = b.defaultBlockState();
        if (s.hasProperty(BlockStateProperties.CANDLES)) s = s.setValue(BlockStateProperties.CANDLES, candles);
        if (s.hasProperty(BlockStateProperties.LIT)) s = s.setValue(BlockStateProperties.LIT, true);
        return s;
    }

    /** A connected line of fences, panes or bars along x (alongX) or z. */
    public void connectedLine(int x1, int y, int z1, int len, boolean alongX, Block b) {
        for (int i = 0; i < len; i++) {
            BlockState s = b.defaultBlockState();
            if (alongX) {
                s = s.setValue(CrossCollisionBlock.WEST, i > 0).setValue(CrossCollisionBlock.EAST, i < len - 1);
                sink.set(x1 + i, y, z1, s);
            } else {
                s = s.setValue(CrossCollisionBlock.NORTH, i > 0).setValue(CrossCollisionBlock.SOUTH, i < len - 1);
                sink.set(x1, y, z1 + i, s);
            }
        }
    }

    /** A casino game block whose playing side faces the given direction. */
    /** Game blocks placed while this is set belong to a high-limit room. */
    public boolean highLimit;

    public void game(int x, int y, int z, GameType type, Direction front) {
        sink.set(x, y, z, ModBlocks.BLOCKS.get(type).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front)
                .setValue(com.casinocraft.block.GameBlock.HIGH_LIMIT, highLimit));
    }

    public static float yaw(Direction d) {
        return switch (d) {
            case SOUTH -> 0;
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
            default -> 0;
        };
    }

    /** An NPC standing on the block at (x, y, z), looking toward the given direction. */
    public void npc(int x, int y, int z, Direction looking, NpcLook look, NpcPose pose) {
        double dy = pose == NpcPose.SIT ? -0.15 : 0;
        sink.npc(x + 0.5, y + dy, z + 0.5, yaw(looking) + (rnd.nextFloat() - 0.5f) * 14f, look, pose, null);
    }

    /** An NPC players can talk to (role: tourist, beggar, performer, gambler, local, boss_gate). */
    public void talker(int x, int y, int z, Direction looking, NpcLook look, NpcPose pose, String role) {
        sink.npc(x + 0.5, y, z + 0.5, yaw(looking), look, pose, null, role, 0);
    }

    /** A pedestrian who strolls up to `radius` blocks around (x, z) and chats when clicked. */
    public void walker(int x, int y, int z, NpcLook look, String role, int radius) {
        sink.npc(x + 0.5, y, z + 0.5, rnd.nextInt(4) * 90f, look, NpcPose.STAND, null, role, radius);
    }

    /**
     * A storefront sign `span` blocks wide whose text faces `facing`. (x, z) is the end on the
     * viewer's left; the board hangs on whatever is behind it. Text is drawn in glowing letters.
     */
    public void storeSign(int x, int y, int z, Direction facing, int span, String text, int color) {
        Direction right = facing.getCounterClockWise();
        for (int i = 0; i < span; i++)
            set(x + right.getStepX() * i, y, z + right.getStepZ() * i,
                    ModBlocks.STORE_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing));
        sink.sign(x, y, z, text, color, span);
    }

    /** A two-row store sign: the name on top, a tagline row below it. */
    public void storeSign(int x, int y, int z, Direction facing, int span, String text, int color, String tagline, int tagColor) {
        storeSign(x, y, z, facing, span, text, color);
        storeSign(x, y - 1, z, facing, span, tagline, tagColor);
    }

    public NpcLook pick(List<NpcLook> looks) {
        return looks.get(rnd.nextInt(looks.size()));
    }

    /**
     * A table game with its dealer: the table at (x, y, z) faces the players' side, the dealer
     * stands opposite, and some guests gather round.
     */
    public void tableGame(int x, int y, int z, GameType type, Direction players, NpcLook dealer, List<NpcLook> guests, double guestChance) {
        game(x, y, z, type, players);
        Direction back = players.getOpposite();
        npc(x + back.getStepX(), y, z + back.getStepZ(), players, dealer, NpcPose.DEAL);
        Direction side = players.getClockWise();
        int fx = x + players.getStepX(), fz = z + players.getStepZ();
        if (rnd.nextDouble() < guestChance) {
            npc(fx + side.getStepX(), y, fz + side.getStepZ(), back, pick(guests), rnd.nextInt(4) == 0 ? NpcPose.CHEER : NpcPose.STAND);
        }
        if (rnd.nextDouble() < guestChance * 0.6) {
            npc(fx - side.getStepX(), y, fz - side.getStepZ(), back, pick(guests), rnd.nextInt(3) == 0 ? NpcPose.DRINK : NpcPose.STAND);
        }
    }

    /** A machine with a stool in front, sometimes with a seated player. */
    public void machine(int x, int y, int z, GameType type, Direction front, Block stool, List<NpcLook> guests, double guestChance) {
        game(x, y, z, type, front);
        int sx = x + front.getStepX(), sz = z + front.getStepZ();
        if (rnd.nextDouble() < guestChance) {
            sink.set(sx, y, sz, slab(stool, false));
            npc(sx, y, sz, front.getOpposite(), pick(guests), NpcPose.SIT);
        } else {
            sink.set(sx, y, sz, slab(stool, false));
        }
    }

    /**
     * Draws text with a 3x5 pixel font on a vertical plane facing -z (the street), starting at
     * (x, y) for the top-left of the first letter. Seen from the street (looking toward +z),
     * right is -x, so letters advance toward -x.
     */
    public static int textWidth(String text) {
        return PixelFont.width(text);
    }

    /**
     * Text centered on x = cx on a plane facing -z (toward the street) at depth z, top row at y.
     * scale 2 draws each pixel as a 2x2 block.
     */
    public void centeredText(String text, int cx, int y, int z, BlockState[] inks, int scale) {
        int w = PixelFont.width(text) * scale;
        int startX = cx + w / 2;
        int cursor = startX;
        int i = 0;
        for (char ch : text.toCharArray()) {
            BlockState ink = inks[i++ % inks.length];
            String[] g = PixelFont.glyph(ch);
            int gw = g[0].length();
            for (int row = 0; row < 5; row++)
                for (int col = 0; col < gw; col++)
                    if (g[row].charAt(col) == '#')
                        for (int dx = 0; dx < scale; dx++)
                            for (int dy = 0; dy < scale; dy++)
                                sink.set(cursor - col * scale - dx, y - row * scale - dy, z, ink);
            cursor -= (gw + 1) * scale;
        }
    }

    /** Text on a plane facing +z (read from higher z looking toward -z), centered on x = cx. */
    public void centeredTextSouth(String text, int cx, int y, int z, BlockState[] inks, int scale) {
        int w = PixelFont.width(text) * scale;
        int cursor = cx - w / 2;
        int i = 0;
        for (char ch : text.toCharArray()) {
            BlockState ink = inks[i++ % inks.length];
            String[] g = PixelFont.glyph(ch);
            int gw = g[0].length();
            for (int row = 0; row < 5; row++)
                for (int col = 0; col < gw; col++)
                    if (g[row].charAt(col) == '#')
                        for (int dx = 0; dx < scale; dx++)
                            for (int dy = 0; dy < scale; dy++)
                                sink.set(cursor + col * scale + dx, y - row * scale - dy, z, ink);
            cursor += (gw + 1) * scale;
        }
    }

    /**
     * Text on a plane facing -x (read by someone standing at lower x looking toward +x),
     * centered on z = cz. Letters advance toward +z.
     */
    public void centeredTextWest(String text, int x, int y, int cz, BlockState[] inks, int scale) {
        int w = PixelFont.width(text) * scale;
        int cursor = cz - w / 2;
        int i = 0;
        for (char ch : text.toCharArray()) {
            BlockState ink = inks[i++ % inks.length];
            String[] g = PixelFont.glyph(ch);
            int gw = g[0].length();
            for (int row = 0; row < 5; row++)
                for (int col = 0; col < gw; col++)
                    if (g[row].charAt(col) == '#')
                        for (int dz = 0; dz < scale; dz++)
                            for (int dy = 0; dy < scale; dy++)
                                sink.set(x, y - row * scale - dy, cursor + col * scale + dz, ink);
            cursor += (gw + 1) * scale;
        }
    }

    /** Same, for a plane facing +x or -x is not needed: buildings always face the street (-z). */
    public void centeredText(String text, int cx, int y, int z, BlockState ink) {
        centeredText(text, cx, y, z, new BlockState[]{ink}, 1);
    }

    public void text(String text, int x, int y, int z, BlockState ink) {
        text(text, x, y, z, new BlockState[]{ink});
    }

    /** Pixel-font text; letter i uses inks[i % inks.length]. */
    public void text(String text, int x, int y, int z, BlockState[] inks) {
        int cx = x;
        int i = 0;
        for (char ch : text.toCharArray()) {
            BlockState ink = inks[i++ % inks.length];
            String[] g = PixelFont.glyph(ch);
            int w = g[0].length();
            for (int row = 0; row < 5; row++)
                for (int col = 0; col < w; col++)
                    if (g[row].charAt(col) == '#') sink.set(cx - col, y - row, z, ink);
            cx -= w + 1;
        }
    }
}
