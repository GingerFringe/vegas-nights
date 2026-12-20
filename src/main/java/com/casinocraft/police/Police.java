package com.casinocraft.police;

import com.casinocraft.boss.GoonEntity;
import com.casinocraft.boss.JoseEntity;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.registry.ModEntities;
import com.casinocraft.registry.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The police. Shooting near people on the strip, or robbing the bank, makes a player wanted; while
 * they are, a squad car pulls up nearby every so often and two officers (pistols, vests, about a
 * player's health) go after them. Being wanted wears off a while after the shooting stops, or at
 * once if the player dies; then the officers go back to their cars.
 */
public final class Police {
    private Police() {}

    public static final String TAG = "casinocraft.police";
    /** How far from people a shot still counts as shooting "on the strip". */
    private static final double CROWD_RANGE = 20;

    private static final class Wanted {
        double heat;
        long lastShot;
        long until;
        long nextUnit;
        boolean announced;
        boolean heist;
    }

    /** Two shots near people (or one at a person) and the police are called. */
    private static final double WANTED_HEAT = 2;
    private static final Map<UUID, Wanted> WANTED = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Police::tick);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p && WANTED.remove(p.getUUID()) != null) {
                p.sendSystemMessage(Component.literal("[Police] ").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)
                        .append(Component.literal("You're no longer wanted.").withStyle(ChatFormatting.GRAY)));
            }
        });
    }

    /** True if the police are after this player right now. */
    public static boolean isWanted(LivingEntity e) {
        if (!(e instanceof Player p) || p.isCreative() || p.isSpectator()) return false;
        Wanted w = WANTED.get(p.getUUID());
        return w != null && w.until > p.level().getGameTime();
    }

    /**
     * A player fired a gun. `hit` is what the bullet hit, or null. Shooting monsters (or Jose's
     * crew) is fine; shooting near people, at people, or at the police is not.
     */
    public static void gunfire(ServerPlayer p, Entity hit) {
        var c = CasinoConfig.get().combat;
        if (!c.policeAtShootings || p.isCreative() || p.isSpectator()) return;
        ServerLevel level = p.level();
        boolean atPolice = hit instanceof GoonEntity g && g.isPolice();
        if (!atPolice) {
            if (hit instanceof Enemy) return;
            if (com.casinocraft.heist.Heist.inCrew(p)) return; // the heist already has the police coming
            if (!level.getEntitiesOfClass(JoseEntity.class, p.getBoundingBox().inflate(48, 20, 48)).isEmpty()) return; // the penthouse is private
            boolean people = !level.getEntitiesOfClass(CasinoNpc.class, p.getBoundingBox().inflate(CROWD_RANGE, 10, CROWD_RANGE)).isEmpty();
            if (!people && !(hit instanceof Player)) return;
        }
        Wanted w = WANTED.computeIfAbsent(p.getUUID(), k -> new Wanted());
        long now = level.getGameTime();
        // Heat cools off after half a minute without shots, unless they're already after you.
        if (w.until < now && now - w.lastShot > 30 * 20L) w.heat = 0;
        w.lastShot = now;
        w.heat += atPolice ? 3 : hit instanceof Player ? 2 : 1;
        if (w.heat >= WANTED_HEAT) {
            boolean fresh = w.until < now;
            w.until = Math.max(w.until, now + 60 * 20L);
            if (fresh) w.nextUnit = now + 8 * 20L;
        }
    }

    /** Someone hurt an officer up close (fists, knife, bat). */
    public static void assaulted(ServerPlayer p) {
        gunfire(p, null);
        Wanted w = WANTED.computeIfAbsent(p.getUUID(), k -> new Wanted());
        long now = p.level().getGameTime();
        if (w.until < now) w.nextUnit = now + 8 * 20L;
        w.heat = Math.max(w.heat, WANTED_HEAT);
        w.until = Math.max(w.until, now + 60 * 20L);
    }

    /**
     * A bank robbery: the crew is wanted while it lasts and `seconds` after. The first squad car
     * arrives `firstSeconds` after the alarm goes off.
     */
    public static void heist(ServerPlayer p, int seconds, int firstSeconds) {
        if (!CasinoConfig.get().combat.policeAtHeists || p.isCreative() || p.isSpectator()) return;
        Wanted w = WANTED.computeIfAbsent(p.getUUID(), k -> new Wanted());
        long now = p.level().getGameTime();
        if (w.until < now) w.nextUnit = now + firstSeconds * 20L;
        w.heist = true;
        w.heat = Math.max(w.heat, WANTED_HEAT);
        w.until = Math.max(w.until, now + seconds * 20L);
    }

    private static void tick(MinecraftServer server) {
        if (WANTED.isEmpty() || server.getTickCount() % 20 != 0) return;
        var c = CasinoConfig.get().combat;
        for (var it = WANTED.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Wanted w = e.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || !p.isAlive()) {
                it.remove();
                continue;
            }
            ServerLevel level = p.level();
            long now = level.getGameTime();
            if (w.until <= now) {
                if (w.heat < WANTED_HEAT && now - w.lastShot <= 30 * 20L) continue; // not wanted yet, but the shots are remembered
                if (w.announced) {
                    p.sendSystemMessage(Component.literal("[Police] ").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)
                            .append(Component.literal("The police lost track of you.").withStyle(ChatFormatting.GRAY)));
                }
                it.remove();
                continue;
            }
            if (w.heat < WANTED_HEAT || now < w.nextUnit) continue;
            int after = officersAfter(level, p);
            if (after + 2 > Math.max(0, c.maxPolicePerPlayer)) continue;
            if (dispatch(level, p)) {
                w.nextUnit = now + Math.max(5, c.policeEverySeconds) * 20L;
                if (!w.announced) {
                    w.announced = true;
                    p.sendSystemMessage(Component.literal("[Police] ").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)
                            .append(Component.literal(w.heist ? "Police are on the way to the bank!" : "Shots fired! The police are coming for you.")
                                    .withStyle(ChatFormatting.WHITE)));
                }
            } else {
                w.nextUnit = now + 5 * 20L;
            }
        }
    }

    private static int officersAfter(ServerLevel level, ServerPlayer p) {
        return level.getEntitiesOfClass(GoonEntity.class, p.getBoundingBox().inflate(96, 40, 96), GoonEntity::isPolice).size();
    }

    /** A squad car pulls up 16-28 blocks away and two officers get out. */
    private static boolean dispatch(ServerLevel level, ServerPlayer p) {
        BlockPos at = null;
        // Best: open ground 16-28 blocks away at about the player's height. Then open ground a bit
        // higher or lower. Failing that (hills, a big building), anywhere they can stand 8-24 blocks
        // away on the player's level: a street, a lobby, a hallway.
        int py = (int) Math.floor(p.getY());
        for (int tries = 0; tries < 90 && at == null; tries++) {
            int tier = tries / 30;
            double a = level.random.nextDouble() * Math.PI * 2, d = tier < 2 ? 16 + level.random.nextDouble() * 12 : 8 + level.random.nextDouble() * 16;
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            if (!level.isLoaded(new BlockPos(x, 0, z))) continue;
            if (tier < 2) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(y - py) <= (tier == 0 ? 2 : 6) && standable(level, new BlockPos(x, y, z))) at = new BlockPos(x, y, z);
            } else {
                for (int dy = 0; dy <= 2 && at == null; dy++) {
                    for (int y : new int[]{py + dy, py - dy}) {
                        BlockPos feet = new BlockPos(x, y, z);
                        if (standable(level, feet)) {
                            at = feet;
                            break;
                        }
                    }
                }
            }
        }
        if (at == null) return false;
        level.playSound(null, at, ModSounds.SIREN, SoundSource.HOSTILE, 3f, 1f);
        if (level.canSeeSky(at.above())) spawnCar(level, at);
        com.casinocraft.CasinoCraft.LOGGER.debug("Police dispatched to {} at {}", p.getName().getString(), at);
        for (int i = 0; i < 2; i++) {
            GoonEntity cop = ModEntities.GOON.create(level, EntitySpawnReason.EVENT);
            if (cop == null) return false;
            cop.snapTo(at.getX() + 0.5 + (i == 0 ? -1.2 : 1.2), at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360f, 0);
            cop.armPolice(level.random);
            cop.addTag(TAG);
            cop.setTarget(p);
            level.addFreshEntity(cop);
            level.sendParticles(ParticleTypes.CLOUD, cop.getX(), cop.getY() + 0.5, cop.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
        }
        return true;
    }

    private static boolean standable(ServerLevel level, BlockPos feet) {
        if (!level.getFluidState(feet).isEmpty() || !level.getFluidState(feet.below()).isEmpty()) return false;
        if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)) return false;
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    /** The squad car the officers came in: parked, black and white, gone when they are. */
    private static void spawnCar(ServerLevel level, BlockPos at) {
        var car = ModEntities.CAR.create(level, EntitySpawnReason.EVENT);
        if (car == null) return;
        car.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 2.5, level.random.nextInt(4) * 90f, 0);
        car.makePoliceCar();
        level.addFreshEntity(car);
    }

    /** Officers with nobody left to chase head back to the station (or vanish if nobody's looking). */
    public static boolean shouldLeave(GoonEntity cop) {
        if (!(cop.level() instanceof ServerLevel level)) return false;
        List<ServerPlayer> near = level.getEntitiesOfClass(ServerPlayer.class, cop.getBoundingBox().inflate(64, 30, 64), Police::isWanted);
        return near.isEmpty();
    }

    /** The nearest wanted player for an officer to go after, or null. */
    public static ServerPlayer suspect(GoonEntity cop) {
        if (!(cop.level() instanceof ServerLevel level)) return null;
        ServerPlayer best = null;
        double bd = Double.MAX_VALUE;
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, cop.getBoundingBox().inflate(64, 30, 64), Police::isWanted)) {
            double d = p.distanceToSqr(cop);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    /** Clears the police after a player (used by /casinocraft police clear). */
    public static void clear(ServerPlayer p) {
        WANTED.remove(p.getUUID());
    }

    static AABB around(Entity e, double r) {
        return e.getBoundingBox().inflate(r);
    }
}
