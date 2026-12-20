package com.casinocraft.boss;

import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.registry.ModEntities;
import com.casinocraft.registry.ModItems;
import com.casinocraft.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Jose, the mob boss of the penthouse. Three acts: he shoots it out with a pistol; at 60% health
 * he calls in his crew and pulls out a tommy gun; when he's hurt badly he takes a long pull on
 * the beer in his left hand, shrugging off damage while it heals him (twice, then the bottle is
 * empty and he comes at you with a knife).
 */
public class JoseEntity extends Gangster {
    /** Solo; each extra player in the penthouse when the fight starts adds half again. */
    public static final float MAX_HEALTH = 600;
    private static final int DRINK_TICKS = 60;
    /** Each beer heals a quarter of his health. */
    private static final float HEAL_SHARE = 0.25f;
    private static final double ARENA = 40;

    private static final EntityDataAccessor<Boolean> DRINKING = SynchedEntityData.defineId(JoseEntity.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Jose, the Mob Boss").withStyle(ChatFormatting.RED),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

    private int phase = 1;
    private int beers = 2;
    private int drinkTicks;
    private UUID gate;
    private BlockPos arena;
    private final List<UUID> goons = new ArrayList<>();
    private final Set<UUID> fighters = new HashSet<>();
    private int emptyTicks;
    private int barTicks;
    private boolean ended;
    /** C-Hua shows up with the first goons Jose calls, once per fight. */
    private boolean chuaCalled;

    public JoseEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 500;
        setCustomName(Component.literal("Jose").withStyle(ChatFormatting.GOLD));
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ARMOR, 12)
                .add(Attributes.ARMOR_TOUGHNESS, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DRINKING, false);
    }

    public boolean drinking() {
        return entityData.get(DRINKING);
    }

    /** Sets up a fresh fight: his gear, the arena and who was there when it started. */
    void begin(UUID gate, BlockPos arena, List<ServerPlayer> players) {
        this.gate = gate;
        this.arena = arena;
        for (ServerPlayer p : players) fighters.add(p.getUUID());
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PISTOL));
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.BEER));
        setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        for (EquipmentSlot s : EquipmentSlot.values()) setDropChance(s, 0f);
        setStats(MAX_HEALTH * (1 + 0.5 * Math.max(0, players.size() - 1)), 12, 4, 8, 0.27);
    }

    // ---------------------------------------------------------------- guns

    @Override
    protected float shotDamage() {
        return phase >= 2 ? 3.5f : 5f;
    }

    @Override
    protected int meleeTicks() {
        return phase >= 3 ? 24 : 34; // heavy swings you can step back from
    }

    @Override
    protected int shotCooldown() {
        return phase >= 2 ? 34 : 22;
    }

    @Override
    protected int shotsPerBurst() {
        return phase == 2 ? 4 : 1;
    }

    @Override
    protected double accuracy() {
        return phase >= 2 ? 0.4 : 0.6;
    }

    @Override
    protected double shootRange() {
        return phase >= 3 ? 0 : 20; // with the bottle gone he only uses the knife
    }

    @Override
    protected SoundEvent gunSound() {
        return phase >= 2 ? ModSounds.SMG : ModSounds.PISTOL;
    }

    @Override
    protected boolean busy() {
        return drinkTicks > 0;
    }

    // ---------------------------------------------------------------- the fight

    private void say(String line) {
        Component c = Component.literal("<Jose> ").withStyle(ChatFormatting.GOLD).append(Component.literal(line).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : bar.getPlayers()) p.sendSystemMessage(c);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (drinkTicks > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.HOSTILE, 1f, 0.8f);
            return false; // liquid courage: he shrugs it off while he drinks
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer p) fighters.add(p.getUUID());
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (arena == null) arena = blockPosition();
        float frac = getHealth() / getMaxHealth();
        if (phase == 1 && frac <= 0.6f) {
            phase = 2;
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SMG));
            say("Boys! Get in here and take care of this.");
            callGoons(level, 2 + Math.min(3, bar.getPlayers().size()));
        }
        if (drinkTicks > 0) {
            drinkTicks--;
            heal(HEAL_SHARE * getMaxHealth() / DRINK_TICKS);
            if (drinkTicks % 4 == 0) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_DRINK.value(), SoundSource.HOSTILE, 0.8f, 0.9f + random.nextFloat() * 0.2f);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.BEER)), getX(), getEyeY() - 0.2, getZ(),
                        3, 0.15, 0.1, 0.15, 0.05);
            }
            if (drinkTicks == 0) {
                entityData.set(DRINKING, false);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_BURP, SoundSource.HOSTILE, 1.5f, 0.7f);
                if (beers == 0) {
                    phase = 3;
                    setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.COMBAT_KNIFE));
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1f, 1f);
                    var speed = getAttribute(Attributes.MOVEMENT_SPEED);
                    if (speed != null) speed.setBaseValue(0.33);
                    var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
                    if (dmg != null) dmg.setBaseValue(14 * com.casinocraft.config.CasinoConfig.get().combat.enemyDamage);
                    say("Empty. Now you've made me mad.");
                } else {
                    say("Ahh. That's the good stuff.");
                }
            }
        } else if (frac <= 0.3f && beers > 0) {
            beers--;
            drinkTicks = DRINK_TICKS;
            entityData.set(DRINKING, true);
            say(beers == 1 ? "Hold on... I need a drink." : "Last one. Make it count.");
            if (beers == 1) callGoons(level, 1 + Math.min(3, bar.getPlayers().size()));
        }
        trackFighters(level);
    }

    private void callGoons(ServerLevel level, int n) {
        for (int i = 0; i < n; i++) {
            GoonEntity g = ModEntities.GOON.create(level, EntitySpawnReason.EVENT);
            if (g == null) continue;
            BlockPos at = spot(level);
            g.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360f, 0);
            if (!chuaCalled) {
                g.armCHua();
                chuaCalled = true;
            } else {
                g.arm(random);
            }
            if (getTarget() != null) g.setTarget(getTarget());
            level.addFreshEntity(g);
            goons.add(g.getUUID());
            level.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + 1, g.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.HOSTILE, 1f, 0.8f);
    }

    /** A free spot near the arena centre for a goon to come in. */
    private BlockPos spot(ServerLevel level) {
        BlockPos c = arena != null ? arena : blockPosition();
        for (int t = 0; t < 30; t++) {
            BlockPos p = c.offset(random.nextInt(13) - 6, 0, random.nextInt(13) - 6);
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos q = p.above(dy);
                if (level.getBlockState(q).getCollisionShape(level, q).isEmpty()
                        && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()
                        && !level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) return q;
            }
        }
        return blockPosition();
    }

    /** Keeps the boss bar on everyone in the penthouse, and calls the fight off if they all leave. */
    private void trackFighters(ServerLevel level) {
        if (++barTicks % 10 != 0) return;
        BlockPos c = arena != null ? arena : blockPosition();
        AABB box = new AABB(c).inflate(ARENA, 16, ARENA);
        Set<ServerPlayer> near = new HashSet<>();
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box, pl -> pl.isAlive() && !pl.isSpectator())) near.add(p);
        for (ServerPlayer p : new ArrayList<>(bar.getPlayers())) if (!near.contains(p)) bar.removePlayer(p);
        for (ServerPlayer p : near) {
            if (!bar.getPlayers().contains(p)) bar.addPlayer(p);
            fighters.add(p.getUUID());
        }
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setName(Component.literal(drinkTicks > 0 ? "Jose, the Mob Boss (drinking!)" : "Jose, the Mob Boss").withStyle(ChatFormatting.RED));
        emptyTicks = near.isEmpty() ? emptyTicks + 10 : 0;
        // Wandered off? Go home.
        if (distanceToSqr(c.getX() + 0.5, c.getY(), c.getZ() + 0.5) > ARENA * ARENA) {
            teleportTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
            setTarget(null);
        }
        if (emptyTicks >= 20 * 30) {
            for (ServerPlayer p : level.getServer().getPlayerList().getPlayers())
                if (fighters.contains(p.getUUID())) p.sendSystemMessage(Component.literal("Jose's crew cleaned up the penthouse. The fight is over.").withStyle(ChatFormatting.GRAY));
            end(level, false);
            discard();
        }
    }

    /** Clears the crew, the boss bar and starts the gatekeeper's cooldown. */
    private void end(ServerLevel level, boolean won) {
        if (ended) return;
        ended = true;
        for (UUID id : goons) {
            Entity e = level.getEntity(id);
            if (e != null) e.discard();
        }
        bar.removeAllPlayers();
        BossFight.ended(level, gate, won);
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel sl && !ended) {
            say("Alright... alright. You win. Take it all.");
            for (ServerPlayer p : bar.getPlayers()) {
                p.sendSystemMessage(Component.literal("You beat Jose! His stash spills across the penthouse.").withStyle(ChatFormatting.GOLD));
            }
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.HOSTILE, 1f, 1f);
            end(sl, true);
        }
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        for (ItemStack s : BossFight.rewards()) {
            ItemEntity it = new ItemEntity(level, getX(), getY() + 0.5, getZ(), s);
            it.setDeltaMovement((random.nextDouble() - 0.5) * 0.3, 0.3, (random.nextDouble() - 0.5) * 0.3);
            it.setUnlimitedLifetime();
            level.addFreshEntity(it);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel sl) end(sl, false);
        else bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Phase", phase);
        out.putInt("Beers", beers);
        out.putBoolean("CHua", chuaCalled);
        if (gate != null) out.putString("Gate", gate.toString());
        if (arena != null) {
            out.putInt("ArenaX", arena.getX());
            out.putInt("ArenaY", arena.getY());
            out.putInt("ArenaZ", arena.getZ());
        }
        StringBuilder sb = new StringBuilder();
        for (UUID g : goons) sb.append(g).append(',');
        out.putString("Goons", sb.toString());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        phase = in.getIntOr("Phase", 1);
        beers = in.getIntOr("Beers", 2);
        chuaCalled = in.getBooleanOr("CHua", false);
        String g = in.getStringOr("Gate", "");
        try {
            gate = g.isEmpty() ? null : UUID.fromString(g);
        } catch (IllegalArgumentException e) {
            gate = null;
        }
        if (in.getIntOr("ArenaY", Integer.MIN_VALUE) != Integer.MIN_VALUE)
            arena = new BlockPos(in.getIntOr("ArenaX", 0), in.getIntOr("ArenaY", 0), in.getIntOr("ArenaZ", 0));
        goons.clear();
        for (String s : in.getStringOr("Goons", "").split(",")) {
            try {
                if (!s.isEmpty()) goons.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    /** Jose doesn't shoot the crowd, and the crowd stays out of it. */
    static boolean bystander(Entity e) {
        return e instanceof CasinoNpc;
    }
}
