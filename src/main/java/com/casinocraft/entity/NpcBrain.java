package com.casinocraft.entity;

import com.casinocraft.block.GameBlock;
import com.casinocraft.config.CasinoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What a casino NPC does on its own, server side: strollers wander their store, the sidewalk or
 * the park; gamblers go from game to game and play a while; and anyone panics when shots are
 * fired or the bank is robbed (runs for it, or gets down). Paths come from a small grid of the
 * floor around the NPC, built once and searched breadth-first, so walkers go around tables,
 * counters and walls instead of into them. Nobody walks through a door or onto the road unless
 * they're running for their life.
 */
public final class NpcBrain {
    public static final int NONE = 0, WANDER = 1, GAMBLER = 2;

    /** Cell kinds on the grid. */
    private static final byte WALL = 0, FLOOR = 1, DOOR = 2, ROAD = 3;
    private static final double WALK = 0.075, RUN = 0.21;
    private static final int PANIC_RADIUS = 24;

    private final CasinoNpc npc;
    int mode = NONE;
    int radius = 8;

    public int mode() {
        return mode;
    }


    // The grid: cells around (gx0, gz0), feet at gy.
    private byte[] cells;
    private int gx0, gz0, gy, side;
    private final List<int[]> playSpots = new ArrayList<>();

    // The walk in progress: cell indices, and where we are along them.
    private int[] path;
    private int pathPos;
    private double speed = WALK;
    private int pause;
    private int stuck;

    // At a game: ticks left, which way the game is, and the next little action.
    private int playTicks;
    private float playYaw;
    private int nextMove;
    private int celebrate;
    private boolean toGame;

    // Panic: ticks left, where the trouble is, whether this one runs.
    private int panicTicks;
    private Vec3 danger;
    private boolean fleeing;
    private boolean down;
    private boolean returning;
    /** Ticks since the NPC last moved; the client keeps simulating for a moment after. */
    private int stillFor = 100;

    NpcBrain(CasinoNpc npc) {
        this.npc = npc;
        this.pause = 20 + npc.getRandom().nextInt(160);
    }

    public boolean active() {
        return mode != NONE || panicTicks > 0 || returning || path != null;
    }

    public boolean panicking() {
        return panicTicks > 0;
    }

    /** Called every server tick for NPCs that do anything at all. */
    void tick(ServerLevel level) {
        if (panicTicks > 0) {
            panicTick(level);
        } else if (returning) {
            returnTick(level);
        } else if (mode == GAMBLER) {
            gamblerTick(level);
        } else if (mode == WANDER) {
            wanderTick(level);
        }
        boolean moving = path != null;
        stillFor = moving ? 0 : stillFor + 1;
        npc.setMoving(stillFor < 10);
    }

    // ---------------------------------------------------------------- wandering

    private void wanderTick(ServerLevel level) {
        if (path != null) {
            if (step(level)) arrived(level);
            return;
        }
        if (--pause > 0) return;
        if (cells == null) build(level, npc.homeX(), npc.homeZ(), radius, false);
        int[] goal = randomFloor(level, 3);
        if (goal == null || !walkTo(level, goal[0], goal[1], false, WALK)) pause = 60 + npc.getRandom().nextInt(120);
        else npc.setNpcPose(NpcPose.STAND);
    }

    private void arrived(ServerLevel level) {
        path = null;
        pause = 80 + npc.getRandom().nextInt(240);
        NpcPose idle = npc.idlePose();
        if (idle != NpcPose.STAND && npc.getRandom().nextInt(3) > 0) npc.setNpcPose(idle);
        if (mode == WANDER && npc.getRandom().nextInt(4) == 0) npc.face(npc.getYRot() + (npc.getRandom().nextFloat() - 0.5f) * 120f);
    }

    // ---------------------------------------------------------------- gambling

    private void gamblerTick(ServerLevel level) {
        if (path != null) {
            if (step(level)) {
                path = null;
                if (toGame) {
                    npc.face(playYaw);
                    playTicks = 300 + npc.getRandom().nextInt(500);
                    nextMove = 20 + npc.getRandom().nextInt(40);
                } else {
                    pause = 60 + npc.getRandom().nextInt(120);
                }
            }
            return;
        }
        if (playTicks > 0) {
            play(level);
            return;
        }
        if (--pause > 0) return;
        if (cells == null) build(level, npc.homeX(), npc.homeZ(), radius, false);
        npc.setNpcPose(NpcPose.STAND);
        if (playSpots.isEmpty() || npc.getRandom().nextInt(5) == 0) {
            // A walk to the bar, the cage or just a look around.
            int[] goal = randomFloor(level, 4);
            toGame = false;
            if (goal == null || !walkTo(level, goal[0], goal[1], false, WALK)) pause = 60;
            return;
        }
        for (int tries = 0; tries < 6; tries++) {
            int[] spot = playSpots.get(npc.getRandom().nextInt(playSpots.size()));
            if (taken(level, spot)) continue;
            if (spot[0] == cellOf(npc.getX()) && spot[1] == cellOfZ(npc.getZ())) continue;
            if (walkTo(level, spot[0], spot[1], false, WALK)) {
                toGame = true;
                playYaw = spot[2];
                return;
            }
        }
        pause = 60 + npc.getRandom().nextInt(80);
    }

    /** At the table or the machine: bets, pulls, and now and then a win. */
    private void play(ServerLevel level) {
        if (--playTicks <= 0) {
            npc.setNpcPose(NpcPose.STAND);
            celebrate = 0;
            pause = 20 + npc.getRandom().nextInt(80);
            return;
        }
        if (celebrate > 0) {
            if (--celebrate == 0) npc.setNpcPose(NpcPose.STAND);
            return;
        }
        if (--nextMove > 0) return;
        if (npc.npcPose() == NpcPose.DEAL) {
            npc.setNpcPose(NpcPose.STAND);
            nextMove = 40 + npc.getRandom().nextInt(100);
        } else if (npc.getRandom().nextInt(8) == 0) {
            celebrate = 50;
            npc.setNpcPose(NpcPose.CHEER);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, npc.getX(), npc.getY() + 2.1, npc.getZ(), 6, 0.3, 0.2, 0.3, 0);
            level.playSound(null, npc.getX(), npc.getY(), npc.getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.35f,
                    1.2f + npc.getRandom().nextFloat() * 0.4f);
            nextMove = 60 + npc.getRandom().nextInt(60);
        } else {
            npc.setNpcPose(NpcPose.DEAL); // places a bet, pulls the lever
            nextMove = 20 + npc.getRandom().nextInt(15);
        }
    }

    private boolean taken(ServerLevel level, int[] spot) {
        double x = gx0 + spot[0] + 0.5, z = gz0 + spot[1] + 0.5;
        return !level.getEntitiesOfClass(CasinoNpc.class, new AABB(x - 0.5, gy, z - 0.5, x + 0.5, gy + 2, z + 0.5), e -> e != npc).isEmpty();
    }

    // ---------------------------------------------------------------- panic

    /** Something scary at `from`: run (guests) or get down (staff), for `ticks` more ticks. */
    void panic(ServerLevel level, Vec3 from, int ticks, boolean run) {
        boolean fresh = panicTicks <= 0;
        panicTicks = Math.max(panicTicks, ticks);
        danger = from;
        if (!fresh) return;
        playTicks = 0;
        celebrate = 0;
        returning = false;
        path = null;
        down = false;
        fleeing = false;
        if (run && npc.sitting()) run = false;
        if (run) {
            build(level, npc.getX(), npc.getZ(), PANIC_RADIUS, true);
            int[] goal = safest(level);
            if (goal != null && walkTo(level, goal[0], goal[1], true, RUN)) {
                fleeing = true;
                npc.setNpcPose(NpcPose.STAND);
                level.playSound(null, npc.getX(), npc.getY(), npc.getZ(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.9f, 1.3f + npc.getRandom().nextFloat() * 0.3f);
                return;
            }
        }
        getDown(level);
    }

    private void getDown(ServerLevel level) {
        down = true;
        fleeing = false;
        path = null;
        npc.setNpcPose(npc.sitting() ? NpcPose.COWER : npc.getRandom().nextInt(3) == 0 ? NpcPose.COWER : NpcPose.PRONE);
    }

    private void panicTick(ServerLevel level) {
        panicTicks--;
        if (fleeing && path != null) {
            if (step(level)) getDown(level);
        } else if (!down) {
            getDown(level);
        }
        if (panicTicks == 0) {
            down = false;
            fleeing = false;
            path = null;
            returning = true;
            pause = 20 + npc.getRandom().nextInt(60);
            npc.setNpcPose(NpcPose.STAND);
        }
    }

    /** The coast is clear: walk back to where we were, or just be there if there's no way back. */
    private void returnTick(ServerLevel level) {
        if (path != null) {
            if (step(level)) home(level);
            return;
        }
        if (--pause > 0) return;
        double dx = npc.getX() - npc.homeX(), dz = npc.getZ() - npc.homeZ();
        if (dx * dx + dz * dz < 0.3) {
            home(level);
            return;
        }
        build(level, npc.getX(), npc.getZ(), PANIC_RADIUS, true);
        int hx = (int) Math.floor(npc.homeX()) - gx0, hz = (int) Math.floor(npc.homeZ()) - gz0;
        if (!walkTo(level, hx, hz, true, WALK * 1.4)) home(level);
    }

    private void home(ServerLevel level) {
        path = null;
        returning = false;
        npc.goHome();
        cells = null; // the wander grid was replaced by the panic one
        pause = 40 + npc.getRandom().nextInt(100);
    }

    /** The reachable spot farthest from the danger, outdoors if possible. */
    private int[] safest(ServerLevel level) {
        int[] dist = bfs(cellOf(npc.getX()), cellOfZ(npc.getZ()), true);
        if (dist == null) return null;
        int best = -1;
        double bestScore = -1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < dist.length; i++) {
            if (dist[i] < 0 || cells[i] == WALL || cells[i] == DOOR) continue;
            int x = gx0 + i % side, z = gz0 + i / side;
            double d = Math.sqrt(sq(x + 0.5 - danger.x) + sq(z + 0.5 - danger.z));
            double score = d + (level.canSeeSky(m.set(x, gy, z)) ? 12 : 0) - dist[i] * 0.1 + npc.getRandom().nextDouble() * 4;
            if (cells[i] == ROAD) score -= 6;
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best < 0 ? null : new int[]{best % side, best / side};
    }

    // ---------------------------------------------------------------- walking

    /** Plans a path from where the NPC stands to grid cell (tx, tz). */
    private boolean walkTo(ServerLevel level, int tx, int tz, boolean panic, double speed) {
        if (cells == null) return false;
        int sx = cellOf(npc.getX()), sz = cellOfZ(npc.getZ());
        if (!inside(sx, sz) || !inside(tx, tz)) return false;
        int[] prev = new int[cells.length];
        Arrays.fill(prev, -2);
        int start = sz * side + sx, goal = tz * side + tx;
        if (start == goal) return false;
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(start);
        prev[start] = -1;
        while (!q.isEmpty() && prev[goal] == -2) {
            int c = q.poll();
            int cx = c % side, cz = c / side;
            for (int k = 0; k < 8; k++) {
                int nx = cx + DX[k], nz = cz + DZ[k];
                if (!inside(nx, nz)) continue;
                int n = nz * side + nx;
                if (prev[n] != -2 || !passable(n, panic)) continue;
                if (k >= 4 && (!passable(cz * side + nx, panic) || !passable(nz * side + cx, panic))) continue; // no corner cutting
                prev[n] = c;
                q.add(n);
            }
        }
        if (prev[goal] == -2) return false;
        ArrayList<Integer> cellsOnPath = new ArrayList<>();
        for (int c = goal; c != -1; c = prev[c]) cellsOnPath.add(c);
        int[] p = new int[cellsOnPath.size() - 1];
        for (int i = 0; i < p.length; i++) p[i] = cellsOnPath.get(cellsOnPath.size() - 2 - i);
        path = p;
        pathPos = 0;
        this.speed = speed;
        stuck = 0;
        return true;
    }

    /** One tick of walking. True when the walk is over (arrived, or gave up). */
    private boolean step(ServerLevel level) {
        if (path == null || pathPos >= path.length) return true;
        int c = path[pathPos];
        double tx = gx0 + c % side + 0.5, tz = gz0 + c / side + 0.5;
        double dx = tx - npc.getX(), dz = tz - npc.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < speed + 0.01) {
            npc.setPos(tx, npc.walkY(), tz);
            pathPos++;
            return pathPos >= path.length;
        }
        // Don't walk into a player: wait a little, then give up.
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class,
                new AABB(tx - 0.4, gy, tz - 0.4, tx + 0.4, gy + 1.8, tz + 0.4), p -> !p.isSpectator()).isEmpty()) {
            if (++stuck > 40) {
                path = null;
                return true;
            }
            return false;
        }
        float yaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90f;
        float turn = net.minecraft.util.Mth.wrapDegrees(yaw - npc.getYRot());
        npc.face(npc.getYRot() + net.minecraft.util.Mth.clamp(turn, -30f, 30f));
        npc.setPos(npc.getX() + dx / dist * speed, npc.walkY(), npc.getZ() + dz / dist * speed);
        return false;
    }

    // ---------------------------------------------------------------- the grid

    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DZ = {0, 0, 1, -1, 1, -1, 1, -1};

    private static double sq(double v) {
        return v * v;
    }

    private int cellOf(double x) {
        return (int) Math.floor(x) - gx0;
    }

    private int cellOfZ(double z) {
        return (int) Math.floor(z) - gz0;
    }

    private boolean inside(int x, int z) {
        return x >= 0 && z >= 0 && x < side && z < side;
    }

    private boolean passable(int i, boolean panic) {
        byte c = cells[i];
        return c == FLOOR || (panic && (c == DOOR || c == ROAD));
    }

    /** Breadth-first distances (in steps) from (sx, sz); -1 where it can't get to. */
    private int[] bfs(int sx, int sz, boolean panic) {
        if (cells == null || !inside(sx, sz)) return null;
        int[] dist = new int[cells.length];
        Arrays.fill(dist, -1);
        int start = sz * side + sx;
        dist[start] = 0;
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(start);
        while (!q.isEmpty()) {
            int c = q.poll();
            int cx = c % side, cz = c / side;
            for (int k = 0; k < 4; k++) {
                int nx = cx + DX[k], nz = cz + DZ[k];
                if (!inside(nx, nz)) continue;
                int n = nz * side + nx;
                if (dist[n] >= 0 || !passable(n, panic)) continue;
                dist[n] = dist[c] + 1;
                q.add(n);
            }
        }
        return dist;
    }

    /** A random reachable floor cell at least `min` steps away, within the wander radius of home. */
    private int[] randomFloor(ServerLevel level, int min) {
        int[] dist = bfs(cellOf(npc.getX()), cellOfZ(npc.getZ()), false);
        if (dist == null) return null;
        List<Integer> ok = new ArrayList<>();
        double hx = npc.homeX(), hz = npc.homeZ();
        for (int i = 0; i < dist.length; i++) {
            if (dist[i] < min || cells[i] != FLOOR) continue;
            double x = gx0 + i % side + 0.5, z = gz0 + i / side + 0.5;
            if (sq(x - hx) + sq(z - hz) <= sq(radius + 0.5)) ok.add(i);
        }
        if (ok.isEmpty()) return null;
        int i = ok.get(npc.getRandom().nextInt(ok.size()));
        return new int[]{i % side, i / side};
    }

    /** Reads the floor around (cx, cz) at the NPC's feet level. */
    private void build(ServerLevel level, double cx, double cz, int r, boolean panic) {
        side = r * 2 + 1;
        gx0 = (int) Math.floor(cx) - r;
        gz0 = (int) Math.floor(cz) - r;
        gy = (int) Math.floor(npc.walkY() + 0.2);
        cells = new byte[side * side];
        playSpots.clear();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int z = 0; z < side; z++) {
            for (int x = 0; x < side; x++) {
                int wx = gx0 + x, wz = gz0 + z;
                if (!level.isLoaded(m.set(wx, gy, wz))) continue;
                cells[z * side + x] = classify(level, m, wx, gy, wz);
            }
        }
        if (mode != GAMBLER || panic) return;
        // Spots in front of a slot machine or beside a table, facing it.
        for (int z = 0; z < side; z++) {
            for (int x = 0; x < side; x++) {
                if (cells[z * side + x] != FLOOR) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos g = m.set(gx0 + x + d.getStepX(), gy, gz0 + z + d.getStepZ());
                    if (level.getBlockState(g).getBlock() instanceof GameBlock) {
                        playSpots.add(new int[]{x, z, (int) d.toYRot()});
                        break;
                    }
                }
            }
        }
    }

    /** True if there's a casino game within `r` blocks of (x, y, z). */
    static boolean nearGame(ServerLevel level, BlockPos at, int r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= 1; dy++)
            for (int dz = -r; dz <= r; dz++)
                for (int dx = -r; dx <= r; dx++)
                    if (level.getBlockState(m.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz)).getBlock() instanceof GameBlock) return true;
        return false;
    }

    private static byte classify(ServerLevel l, BlockPos.MutableBlockPos m, int x, int y, int z) {
        BlockState feet = l.getBlockState(m.set(x, y, z));
        if (!l.getFluidState(m).isEmpty()) return WALL;
        var fs = feet.getCollisionShape(l, m);
        BlockState head = l.getBlockState(m.set(x, y + 1, z));
        boolean headClear = head.getCollisionShape(l, m).isEmpty() || head.getBlock() instanceof DoorBlock;
        BlockState below = l.getBlockState(m.set(x, y - 1, z));
        if (!l.getFluidState(m).isEmpty()) return WALL;
        var bs = below.getCollisionShape(l, m);
        boolean thin = !fs.isEmpty() && fs.max(Direction.Axis.Y) <= 0.2; // carpet
        boolean floor = thin || (!bs.isEmpty() && bs.max(Direction.Axis.Y) >= 0.9 && bs.max(Direction.Axis.Y) <= 1.0);
        if (!floor || !headClear) return WALL;
        if (feet.getBlock() instanceof DoorBlock) return DOOR;
        if (!fs.isEmpty() && !thin) return WALL;
        if ((below.is(Blocks.BLACK_CONCRETE) || below.is(Blocks.GRAY_CONCRETE) || below.is(Blocks.WHITE_CONCRETE)) && l.canSeeSky(m.set(x, y, z)))
            return ROAD;
        return FLOOR;
    }

    // ---------------------------------------------------------------- everyone near a scare

    /** Everyone within `r` of `at` panics for `ticks`: guests run, staff and the seated get down. */
    public static void alarm(ServerLevel level, Vec3 at, double r, int ticks) {
        if (!CasinoConfig.get().crowd.panic) return;
        for (CasinoNpc n : level.getEntitiesOfClass(CasinoNpc.class, new AABB(at, at).inflate(r, 8, r))) {
            if (!n.canPanic()) continue;
            boolean run = n.shop() == null && n.look().role == NpcLook.Role.GUEST;
            n.brain().panic(level, at, ticks, run);
        }
    }
}
