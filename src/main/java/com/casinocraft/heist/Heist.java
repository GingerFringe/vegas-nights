package com.casinocraft.heist;

import com.casinocraft.CasinoCraft;
import com.casinocraft.block.VaultDoorBlock;
import com.casinocraft.boss.GoonEntity;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Cash;
import com.casinocraft.game.GameError;
import com.casinocraft.game.GameHandler;
import com.casinocraft.game.ServerGames;
import com.casinocraft.item.GunItem;
import com.casinocraft.registry.ModBlocks;
import com.casinocraft.registry.ModEntities;
import com.casinocraft.registry.ModItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The bank vault heist. At night, with a vault keycard, a thermal drill and a gun, right-click the
 * vault door to start drilling. Alarms ring and security guards come in waves while the drill
 * works; stay near the door or it stalls. When it burns through, the vault's loot spills out and
 * the head of security arrives. The bank then needs time before it can be hit again.
 */
public final class Heist {
    private Heist() {}

    public static final String SCREEN = "vault";
    public static final String GUARD_TAG = "casinocraft.heist_guard";
    private static final int STAY_NEAR = 10, GIVE_UP_FAR = 40;

    enum Phase { DRILLING, ESCAPE }

    /** A heist in progress at one vault door. */
    static final class Active {
        final ServerLevel level;
        final BlockPos door;
        final Direction out;
        final Set<UUID> crew = new HashSet<>();
        final ServerBossEvent bar = new ServerBossEvent(Component.literal("Drilling the vault"), BossEvent.BossBarColor.RED,
                BossEvent.BossBarOverlay.NOTCHED_10);
        Phase phase = Phase.DRILLING;
        int drilled, drillTicks, nextWave, awayTicks, escapeTicks, waves, elapsed;
        UUID chief;

        Active(ServerLevel level, BlockPos door, Direction out, int drillTicks) {
            this.level = level;
            this.door = door;
            this.out = out;
            this.drillTicks = drillTicks;
        }

        List<ServerPlayer> players() {
            List<ServerPlayer> l = new ArrayList<>();
            for (UUID id : crew) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p != null && p.isAlive() && p.level() == level) l.add(p);
            }
            return l;
        }

        double dist(ServerPlayer p) {
            return Math.sqrt(p.distanceToSqr(door.getX() + 0.5, door.getY() + 0.5, door.getZ() + 0.5));
        }
    }

    private static final Map<String, Active> ACTIVE = new HashMap<>();

    private static String key(Level level, BlockPos pos) {
        return level.dimension().identifier() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    public static void init() {
        ServerGames.register(SCREEN, new Handler());
        ServerTickEvents.END_SERVER_TICK.register(Heist::tick);
    }

    /** True if the player is in the crew of a heist under way. */
    public static boolean inCrew(ServerPlayer p) {
        for (Active a : ACTIVE.values()) if (a.crew.contains(p.getUUID())) return true;
        return false;
    }

    /** True while any heist runs (guards left over from a crash or restart go home otherwise). */
    public static boolean running() {
        return !ACTIVE.isEmpty();
    }

    // ---------------------------------------------------------------- cooldowns, saved with the world

    record Cooldown(BlockPos door, long until, int facing) {
        static final Codec<Cooldown> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("door").forGetter(Cooldown::door),
                Codec.LONG.fieldOf("until").forGetter(Cooldown::until),
                Codec.INT.fieldOf("facing").forGetter(Cooldown::facing)).apply(i, Cooldown::new));
    }

    /** Banks that were hit recently, and (facing >= 0) vault doors to put back when the time is up. */
    public static final class Cooldowns extends SavedData {
        static final Codec<Cooldowns> CODEC = Cooldown.CODEC.listOf().xmap(Cooldowns::new, c -> c.list);
        static final SavedDataType<Cooldowns> TYPE = new SavedDataType<>("casinocraft_heists", Cooldowns::new, CODEC,
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        final List<Cooldown> list;

        public Cooldowns() {
            this(List.of());
        }

        Cooldowns(List<Cooldown> l) {
            list = new ArrayList<>(l);
        }

        static Cooldowns get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(TYPE);
        }

        Cooldown at(BlockPos door) {
            for (Cooldown c : list) if (c.door().distManhattan(door) <= 1) return c;
            return null;
        }

        void put(Cooldown c) {
            list.removeIf(o -> o.door().distManhattan(c.door()) <= 1);
            list.add(c);
            setDirty();
        }
    }

    private static long cooldownLeft(ServerLevel level, BlockPos door) {
        Cooldown c = Cooldowns.get(level).at(door);
        return c == null ? 0 : Math.max(0, c.until() - level.getGameTime());
    }

    // ---------------------------------------------------------------- requirements

    record Check(String label, boolean ok, String detail) {}

    private static boolean night(ServerLevel level) {
        long t = level.getDayTime() % 24000;
        return t >= 13000 && t <= 23000;
    }

    private static boolean has(ServerPlayer p, net.minecraft.world.item.Item item) {
        return p.getInventory().contains(new ItemStack(item));
    }

    private static boolean hasGun(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).getItem() instanceof GunItem) return true;
        return false;
    }

    static List<Check> checks(ServerPlayer p, BlockPos door) {
        var cfg = CasinoConfig.get().heist;
        ServerLevel level = p.level();
        List<Check> l = new ArrayList<>();
        l.add(new Check("Heists allowed on this world", cfg.enabled, cfg.enabled ? "" : "Off in the settings"));
        l.add(new Check("Difficulty Easy or harder", level.getDifficulty() != Difficulty.PEACEFUL, "Not on Peaceful"));
        if (cfg.nightOnly) {
            long t = level.getDayTime() % 24000;
            long wait = t < 13000 ? 13000 - t : 24000 - t + 13000;
            l.add(new Check("Night time", night(level), "Dark in " + (wait / 1200 + 1) + " min"));
        }
        l.add(new Check("A Vault Keycard", has(p, ModItems.VAULT_KEYCARD), "Black market"));
        l.add(new Check("A Thermal Drill", has(p, ModItems.THERMAL_DRILL), "Black market"));
        l.add(new Check("A gun", hasGun(p), "Guards shoot back"));
        long left = cooldownLeft(level, door);
        l.add(new Check("Bank not hit lately", left == 0, "Ready in " + (left / 1200 + 1) + " min"));
        return l;
    }

    /** Right-clicking the vault door: shows the requirements, or how the heist is going. */
    public static void inspect(ServerPlayer p, BlockPos door) {
        ServerGames.openScreen(p, SCREEN, door, null);
    }

    // ---------------------------------------------------------------- starting

    private static void take(ServerPlayer p, net.minecraft.world.item.Item item) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) {
                inv.getItem(i).shrink(1);
                return;
            }
        }
    }

    static String start(ServerPlayer p, BlockPos door) {
        ServerLevel level = p.level();
        BlockState s = level.getBlockState(door);
        if (!(s.getBlock() instanceof VaultDoorBlock)) throw new GameError("The vault door is gone");
        if (p.distanceToSqr(door.getX() + 0.5, door.getY(), door.getZ() + 0.5) > 6 * 6) throw new GameError("Get closer to the vault door");
        if (ACTIVE.containsKey(key(level, door))) throw new GameError("A heist is already under way here");
        for (Check c : checks(p, door)) if (!c.ok()) throw new GameError("Not ready: " + c.label());
        take(p, ModItems.VAULT_KEYCARD);
        take(p, ModItems.THERMAL_DRILL);
        var cfg = CasinoConfig.get().heist;
        Active a = new Active(level, door, s.getValue(VaultDoorBlock.FACING), Math.max(10, cfg.drillSeconds) * 20);
        a.crew.add(p.getUUID());
        for (ServerPlayer o : level.getEntitiesOfClass(ServerPlayer.class, new AABB(door).inflate(16, 6, 16))) {
            if (!o.isSpectator()) a.crew.add(o.getUUID());
        }
        a.nextWave = 100;
        ACTIVE.put(key(level, door), a);
        for (ServerPlayer o : a.players()) {
            a.bar.addPlayer(o);
            o.sendSystemMessage(Component.literal("[Heist] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal(p.getName().getString() + " swiped the keycard and started the drill. Hold the vault until it burns through!")
                            .withStyle(ChatFormatting.WHITE)));
        }
        level.playSound(null, door, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.5f, 1.4f);
        CasinoCraft.LOGGER.info("{} started a bank heist at {}", p.getName().getString(), door);
        return "The drill is running. Defend the vault!";
    }

    // ---------------------------------------------------------------- running

    private static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            if (server.getTickCount() % 200 == 0) restoreDoors(server);
            return;
        }
        for (var it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
            Active a = it.next().getValue();
            String end;
            try {
                end = step(a);
            } catch (RuntimeException e) {
                CasinoCraft.LOGGER.warn("Heist at {} failed", a.door, e);
                end = "fail:Something went wrong.";
            }
            if (end != null) {
                finish(a, end.startsWith("win"), end.substring(end.indexOf(':') + 1));
                it.remove();
            }
        }
        if (server.getTickCount() % 200 == 0) restoreDoors(server);
    }

    /** One tick of a heist; returns "win:..." or "fail:..." when it ends. */
    private static String step(Active a) {
        List<ServerPlayer> crew = a.players();
        a.elapsed++;
        // Everyone in the bank hits the floor or runs for the door; the police are called.
        if (a.elapsed % 100 == 1) {
            com.casinocraft.entity.NpcBrain.alarm(a.level, net.minecraft.world.phys.Vec3.atCenterOf(a.door), 28, 220);
            for (ServerPlayer p : crew) com.casinocraft.police.Police.heist(p, 30, 30);
        }
        // People who walk up during the heist join in.
        if (a.level.getGameTime() % 20 == 0) {
            for (ServerPlayer o : a.level.getEntitiesOfClass(ServerPlayer.class, new AABB(a.door).inflate(12, 5, 12))) {
                if (!o.isSpectator() && a.crew.add(o.getUUID())) a.bar.addPlayer(o);
            }
            for (ServerPlayer o : crew) if (!a.bar.getPlayers().contains(o)) a.bar.addPlayer(o);
        }
        boolean anyClose = false, anyInRange = false;
        for (ServerPlayer p : crew) {
            double d = a.dist(p);
            anyClose |= d <= STAY_NEAR;
            anyInRange |= d <= GIVE_UP_FAR;
        }
        a.awayTicks = anyInRange ? 0 : a.awayTicks + 1;
        if (crew.isEmpty()) return "fail:The whole crew went down. The bank keeps its money.";
        if (a.awayTicks > 400) return "fail:The crew ran off. The bank keeps its money.";
        if (a.phase == Phase.DRILLING) {
            if (!(a.level.getBlockState(a.door).getBlock() instanceof VaultDoorBlock)) return "fail:The vault door is gone.";
            if (anyClose) a.drilled++;
            a.bar.setProgress(Math.min(1f, a.drilled / (float) a.drillTicks));
            int pct = a.drilled * 100 / a.drillTicks;
            a.bar.setName(Component.literal(anyClose ? "Drilling the vault: " + pct + "%" : "Drill stalled - get back to the vault! " + pct + "%"));
            effects(a, anyClose);
            if (--a.nextWave <= 0) {
                wave(a, crew.size());
                a.nextWave = Math.max(5, CasinoConfig.get().heist.waveSeconds) * 20;
            }
            if (a.drilled >= a.drillTicks) breach(a, crew);
            return null;
        }
        // Escape: the head of security, then away with the money.
        a.escapeTicks++;
        GoonEntity chief = a.chief == null ? null : (GoonEntity) a.level.getEntity(a.chief);
        if (chief != null && chief.isAlive()) {
            a.bar.setProgress(chief.getHealth() / chief.getMaxHealth());
            if (a.escapeTicks > 20 * 180) return "win:Security lost track of you. You got away with it!";
            return null;
        }
        return "win:The head of security is down. You got away with it!";
    }

    private static void effects(Active a, boolean drilling) {
        ServerLevel l = a.level;
        BlockPos front = a.door.relative(a.out);
        double x = front.getX() + 0.5 - a.out.getStepX() * 0.45, y = a.door.getY() + 1.0, z = front.getZ() + 0.5 - a.out.getStepZ() * 0.45;
        long t = l.getGameTime();
        if (drilling) {
            if (t % 4 == 0) l.sendParticles(ParticleTypes.LAVA, x, y, z, 1, 0.1, 0.1, 0.1, 0);
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 2, 0.15, 0.15, 0.15, 0.2);
            if (t % 8 == 0) l.playSound(null, x, y, z, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.9f, 0.6f + l.random.nextFloat() * 0.2f);
        }
        if (t % 40 == 0) l.playSound(null, a.door, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2f, 1.6f);
        if (t % 40 == 20) l.playSound(null, a.door, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1.5f, 1.8f);
    }

    private static int guardsAlive(Active a) {
        return a.level.getEntitiesOfClass(GoonEntity.class, new AABB(a.door).inflate(48, 16, 48),
                g -> g.getTags().contains(GUARD_TAG) && g.isAlive()).size();
    }

    /** Security comes through the back offices: a few guards somewhere near the vault, away from the crew. */
    private static void wave(Active a, int crewSize) {
        // Solo: 2-3 guards a wave, at most 5 at once. Each extra player adds one a wave and two at once.
        int cap = 3 + 2 * crewSize;
        int want = Math.min(1 + crewSize + (a.waves++ % 2), cap - guardsAlive(a));
        int placed = 0;
        for (int tries = 0; tries < 60 && placed < want; tries++) {
            BlockPos at = spot(a, 1, 3, 10);
            if (at == null) continue;
            GoonEntity g = ModEntities.GOON.create(a.level, EntitySpawnReason.EVENT);
            if (g == null) return;
            g.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, a.out.getOpposite().toYRot(), 0);
            g.armGuard(a.level.random);
            g.addTag(GUARD_TAG);
            a.level.addFreshEntity(g);
            a.level.sendParticles(ParticleTypes.POOF, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 6, 0.2, 0.4, 0.2, 0.02);
            placed++;
        }
        if (placed > 0) {
            for (ServerPlayer p : a.players()) {
                p.displayClientMessage(Component.literal(placed == 1 ? "A security guard is coming!" : placed + " security guards are coming!")
                        .withStyle(ChatFormatting.RED), true);
            }
        }
    }

    /** A free spot in front of the vault door: forward 1..maxOut, sideways up to side, at least 4 from the crew. */
    private static BlockPos spot(Active a, int minOut, int maxOut, int side) {
        var r = a.level.random;
        Direction across = a.out.getClockWise();
        BlockPos p = a.door.relative(a.out, minOut + r.nextInt(maxOut - minOut + 1)).relative(across, r.nextInt(side * 2 + 1) - side);
        for (int dy = 1; dy >= -1; dy--) {
            BlockPos at = p.above(dy);
            if (!a.level.isLoaded(at)) return null;
            if (a.level.getBlockState(at).getCollisionShape(a.level, at).isEmpty()
                    && a.level.getBlockState(at.above()).getCollisionShape(a.level, at.above()).isEmpty()
                    && a.level.getBlockState(at.below()).isFaceSturdy(a.level, at.below(), Direction.UP)) {
                for (ServerPlayer pl : a.players()) if (pl.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) < 16) return null;
                return at;
            }
        }
        return null;
    }

    /** The drill burns through: the door blows, the loot spills out and the head of security arrives. */
    private static void breach(Active a, List<ServerPlayer> crew) {
        ServerLevel l = a.level;
        BlockState door = l.getBlockState(a.door);
        int facing = a.out.get2DDataValue();
        l.setBlock(a.door.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        l.setBlock(a.door, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, a.door.getX() + 0.5, a.door.getY() + 1, a.door.getZ() + 0.5, 1, 0, 0, 0, 0);
        l.sendParticles(ParticleTypes.LARGE_SMOKE, a.door.getX() + 0.5, a.door.getY() + 1, a.door.getZ() + 0.5, 30, 0.6, 0.8, 0.6, 0.02);
        l.playSound(null, a.door, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2f, 0.9f);
        // The bank stays shut (door back in place) until the cooldown ends.
        var cfg = CasinoConfig.get().heist;
        Cooldowns.get(l).put(new Cooldown(a.door, l.getGameTime() + Math.max(1, cfg.cooldownMinutes) * 1200L, door.getBlock() instanceof VaultDoorBlock ? facing : -1));
        loot(a);
        // Clear the guards' ranks a little and send in the boss.
        BlockPos at = spot(a, 2, 4, 6);
        if (at == null) at = a.door.relative(a.out, 3);
        GoonEntity chief = ModEntities.GOON.create(l, EntitySpawnReason.EVENT);
        if (chief != null) {
            chief.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, a.out.getOpposite().toYRot(), 0);
            chief.armChief();
            chief.addTag(GUARD_TAG);
            l.addFreshEntity(chief);
            a.chief = chief.getUUID();
        }
        wave(a, crew.size());
        a.phase = Phase.ESCAPE;
        a.bar.setName(Component.literal("Head of Security"));
        a.bar.setColor(BossEvent.BossBarColor.BLUE);
        a.bar.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
        for (ServerPlayer p : crew) {
            p.sendSystemMessage(Component.literal("[Heist] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal("The vault is open! Grab the money - the Head of Security is here.").withStyle(ChatFormatting.GOLD)));
        }
    }

    private static void loot(Active a) {
        ServerLevel l = a.level;
        BlockPos in = a.door.relative(a.out.getOpposite(), 2);
        List<ItemStack> drops = new ArrayList<>();
        long cash = CasinoConfig.get().heist.cashReward;
        drops.addAll(cashStacks(cash));
        drops.add(new ItemStack(Items.GOLD_INGOT, 24));
        drops.add(new ItemStack(Items.DIAMOND, 8));
        drops.add(new ItemStack(Items.EMERALD, 24));
        drops.add(new ItemStack(Items.GOLDEN_APPLE, 2));
        if (l.random.nextInt(3) == 0) drops.add(new ItemStack(Items.NETHERITE_SCRAP, 2));
        for (ItemStack s : drops) {
            ItemEntity e = new ItemEntity(l, in.getX() + 0.5, in.getY() + 0.6, in.getZ() + 0.5, s);
            e.setDeltaMovement((l.random.nextDouble() - 0.5) * 0.25, 0.25, (l.random.nextDouble() - 0.5) * 0.25);
            e.setDefaultPickUpDelay();
            l.addFreshEntity(e);
        }
    }

    /** The vault's cash, in the largest bills. */
    static List<ItemStack> cashStacks(long amount) {
        List<ItemStack> out = new ArrayList<>();
        long rest = Math.max(0, amount);
        for (var bill : new com.casinocraft.item.MoneyItem[]{ModItems.CASH_10000, ModItems.CASH_1000, ModItems.CASH_100, ModItems.CASH_20,
                ModItems.CASH_5, ModItems.CASH_1}) {
            long n = rest / bill.value;
            rest -= n * bill.value;
            while (n > 0) {
                int k = (int) Math.min(n, 64);
                out.add(new ItemStack(bill, k));
                n -= k;
            }
        }
        return out;
    }

    private static void finish(Active a, boolean won, String why) {
        a.bar.removeAllPlayers();
        // The guards stand down.
        for (GoonEntity g : a.level.getEntitiesOfClass(GoonEntity.class, new AABB(a.door).inflate(64, 20, 64),
                g -> g.getTags().contains(GUARD_TAG))) {
            a.level.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + 1, g.getZ(), 6, 0.2, 0.4, 0.2, 0.02);
            g.discard();
        }
        if (!won) {
            // A failed attempt still puts the bank on alert for a while.
            var cfg = CasinoConfig.get().heist;
            long mins = Math.max(1, cfg.cooldownMinutes / 4);
            Cooldowns.get(a.level).put(new Cooldown(a.door, a.level.getGameTime() + mins * 1200L, -1));
        }
        for (UUID id : a.crew) {
            ServerPlayer p = a.level.getServer().getPlayerList().getPlayer(id);
            if (p == null) continue;
            if (won && p.isAlive()) com.casinocraft.police.Police.heist(p, 45, 10); // the police chase the getaway
            p.sendSystemMessage(Component.literal("[Heist] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal(why).withStyle(won ? ChatFormatting.GREEN : ChatFormatting.GRAY)));
            if (won) p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
        }
        CasinoCraft.LOGGER.info("Bank heist at {} ended: {}", a.door, why);
    }

    /** Puts blown vault doors back once their bank's cooldown is over. */
    private static void restoreDoors(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            Cooldowns cd = Cooldowns.get(level);
            if (cd.list.isEmpty()) continue;
            long now = level.getGameTime();
            boolean changed = cd.list.removeIf(c -> {
                if (c.until() > now) return false;
                if (c.facing() < 0) return true;
                if (!level.isLoaded(c.door()) || !level.isLoaded(c.door().above())) return false;
                if (ACTIVE.containsKey(key(level, c.door()))) return false;
                BlockState s = ModBlocks.VAULT_DOOR.defaultBlockState().setValue(VaultDoorBlock.FACING, Direction.from2DDataValue(c.facing()));
                if (level.getBlockState(c.door()).isAir()) level.setBlock(c.door(), s, Block.UPDATE_ALL);
                if (level.getBlockState(c.door().above()).isAir())
                    level.setBlock(c.door().above(), s.setValue(VaultDoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
                return true;
            });
            if (changed) cd.setDirty();
        }
    }

    // ---------------------------------------------------------------- the screen

    static final class Handler extends GameHandler {
        Handler() {
            super(null);
        }

        @Override
        public CompoundTag state(ServerPlayer p) {
            BlockPos door = ServerGames.actionPos;
            CompoundTag t = new CompoundTag();
            Active a = ACTIVE.get(key(p.level(), door));
            if (a != null) {
                t.putBoolean("running", true);
                t.putString("phase", a.phase.name());
                t.putInt("pct", a.drilled * 100 / Math.max(1, a.drillTicks));
                t.putInt("crew", a.players().size());
                return t;
            }
            ListTag list = new ListTag();
            boolean ready = true;
            for (Check c : checks(p, door)) {
                CompoundTag e = new CompoundTag();
                e.putString("label", c.label());
                e.putBoolean("ok", c.ok());
                e.putString("detail", c.detail());
                list.add(e);
                ready &= c.ok();
            }
            t.put("checks", list);
            t.putBoolean("ready", ready);
            t.putInt("drill", CasinoConfig.get().heist.drillSeconds);
            t.putLong("reward", CasinoConfig.get().heist.cashReward);
            return t;
        }

        @Override
        public String action(ServerPlayer p, String action, CompoundTag args) {
            return switch (action) {
                case "load" -> null;
                case "start" -> start(p, ServerGames.actionPos);
                default -> throw new GameError("Unknown action");
            };
        }
    }
}
