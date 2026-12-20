package com.casinocraft.boss;

import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.registry.ModDamage;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A gun-toting mobster: keeps its distance, fires when it has a clear shot, and fights hand to
 * hand when you get close. Its shots are aimed at its target and miss some of the time; they
 * never hit other gangsters or casino NPCs.
 */
public abstract class Gangster extends Monster {
    private static final EntityDataAccessor<Boolean> AIMING = SynchedEntityData.defineId(Gangster.class, EntityDataSerializers.BOOLEAN);

    protected Gangster(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(AIMING, false);
    }

    public boolean aiming() {
        return entityData.get(AIMING);
    }

    /** Damage per bullet, ticks between shots, bullets per shot, chance to hit, the gun's sound. */
    protected abstract float shotDamage();

    protected abstract int shotCooldown();

    protected int shotsPerBurst() {
        return 1;
    }

    protected abstract double accuracy();

    protected abstract SoundEvent gunSound();

    /** Beyond this the gangster walks closer before shooting. */
    protected double shootRange() {
        return 18;
    }

    /** True when the gangster can't attack right now (Jose while he drinks). */
    protected boolean busy() {
        return false;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new GunGoal());
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Gangster.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (t, l) -> mayTarget(t)));
    }

    /** Whether this gangster may pick a fight with `t` on its own (it always fights back). */
    protected boolean mayTarget(LivingEntity t) {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Fires at the target: each bullet hits with the gangster's accuracy if nothing is in the way. */
    protected void shoot(ServerLevel level, LivingEntity target) {
        Vec3 from = getEyePosition();
        Vec3 aim = target.getEyePosition().add(0, -0.4, 0);
        for (int i = 0; i < shotsPerBurst(); i++) {
            boolean hit = random.nextDouble() < accuracy();
            Vec3 to = hit ? aim : aim.add((random.nextDouble() - 0.5) * 3, (random.nextDouble() - 0.5) * 2, (random.nextDouble() - 0.5) * 3);
            Vec3 dir = to.subtract(from).normalize();
            Vec3 far = from.add(dir.scale(40));
            var block = level.clip(new ClipContext(from, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            Vec3 end = block.getType() == HitResult.Type.MISS ? far : block.getLocation();
            if (hit && end.distanceToSqr(from) + 0.5 >= aim.distanceToSqr(from)) {
                end = aim;
                if (!(level.getDifficulty() == Difficulty.PEACEFUL)) {
                    target.invulnerableTime = 0;
                    target.hurtServer(level, ModDamage.npcBullet(level, this), bulletDamage(target));
                }
            } else if (block.getType() == HitResult.Type.BLOCK) {
                level.sendParticles(ParticleTypes.SMOKE, end.x, end.y, end.z, 2, 0.02, 0.02, 0.02, 0.01);
            }
            double len = end.distanceTo(from);
            for (double d = 1.2; d < len; d += 1.8) {
                Vec3 t = from.add(dir.scale(d));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, t.x, t.y, t.z, 1, 0, 0, 0, 0);
            }
        }
        com.casinocraft.entity.NpcBrain.alarm(level, position(), 12, 160);
        Vec3 look = getLookAngle();
        level.sendParticles(ParticleTypes.SMOKE, getX() + look.x * 0.8, getEyeY() - 0.3, getZ() + look.z * 0.8, 2, 0.02, 0.02, 0.02, 0.01);
        level.playSound(null, getX(), getY(), getZ(), gunSound(), SoundSource.HOSTILE, 1.5f, 0.9f + random.nextFloat() * 0.2f);
    }

    /**
     * What one bullet does to this target. Their rounds are armor-piercing: armor only takes off
     * up to 35% (full netherite), a Kevlar vest another 25%, and Protection enchantments count as
     * usual. So a fully geared player still feels every hit, and an unarmored one goes down fast.
     */
    protected float bulletDamage(LivingEntity target) {
        float dmg = shotDamage() * (float) com.casinocraft.config.CasinoConfig.get().combat.enemyDamage;
        dmg *= 1f - 0.35f * Math.min(20, target.getArmorValue()) / 20f;
        if (target.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(com.casinocraft.registry.ModItems.KEVLAR_VEST)) dmg *= 0.75f;
        return dmg;
    }

    /** Sets health, armor, toughness, melee damage and speed, scaled by the Combat settings. */
    protected void setStats(double health, double armor, double toughness, double melee, double speed) {
        var c = com.casinocraft.config.CasinoConfig.get().combat;
        double hp = Math.max(1, health * c.enemyHealth);
        getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(hp);
        getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(armor);
        getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS).setBaseValue(toughness);
        getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(melee * c.enemyDamage);
        getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(speed);
        setHealth((float) hp);
    }

    /** Ticks between punches or stabs. */
    protected int meleeTicks() {
        return 20;
    }

    /** Ignore other mobsters' stray bullets and the casino crowd. */
    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (source.getEntity() instanceof Gangster || source.getEntity() instanceof CasinoNpc) return false;
        return super.hurtServer(level, source, amount);
    }

    /** Close the distance, then hold position and shoot; punch or stab when the target is right there. */
    class GunGoal extends Goal {
        private int cooldown = 20;
        private int meleeCooldown;
        private int repath;

        GunGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public void stop() {
            entityData.set(AIMING, false);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 30f, 30f);
            double d2 = distanceToSqr(t);
            boolean sees = getSensing().hasLineOfSight(t);
            if (busy()) {
                entityData.set(AIMING, false);
                getNavigation().stop();
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                if (!sees || d2 > shootRange() * shootRange() * 0.6 || d2 < 4) getNavigation().moveTo(t, d2 < 4 ? 1.25 : 1.0);
                else getNavigation().stop();
            }
            entityData.set(AIMING, sees && d2 > 6 && shootRange() > 0);
            if (meleeCooldown > 0) meleeCooldown--;
            if (d2 < 5 && meleeCooldown == 0 && level() instanceof ServerLevel sl) {
                swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                doHurtTarget(sl, t);
                meleeCooldown = meleeTicks();
            }
            if (--cooldown <= 0 && sees && d2 > 6 && d2 < shootRange() * shootRange() && level() instanceof ServerLevel sl) {
                shoot(sl, t);
                cooldown = shotCooldown();
            } else if (cooldown < 0) {
                cooldown = 5;
            }
        }
    }
}
