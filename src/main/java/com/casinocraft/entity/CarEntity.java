package com.casinocraft.entity;

import com.casinocraft.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * A drivable car. W/S accelerate and brake (and reverse), A/D steer, jump honks the horn and
 * sneak gets out. Seats two: the first one in drives. Sneak + right-click picks it back up.
 * Like a horse or boat, the driver's game moves it and the server follows.
 */
public class CarEntity extends Mob implements PlayerRideableJumping {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);

    /** Top speed forward and in reverse, in blocks per tick (0.9 is about 65 km/h). */
    public static final float MAX_SPEED = 0.9f, MAX_REVERSE = 0.25f;
    static final float ACCEL = 0.018f, BRAKE = 0.05f, COAST = 0.985f, TURN_DEGREES = 4.5f;

    private @Nullable UUID owner;
    /** Signed speed along the car's heading; only meaningful on the side that's driving. */
    private float speed;
    /** Client-side wheel animation. */
    public float wheelSpin, wheelSpinO, steer;
    private int hornCooldown;

    public CarEntity(EntityType<? extends CarEntity> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.05).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COLOR, 0);
    }

    public CarColor color() {
        return CarColor.byIndex(entityData.get(COLOR));
    }

    public void setColor(CarColor c) {
        entityData.set(COLOR, c.ordinal());
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    // ------------------------------------------------------------------ driving

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected void tickRidden(Player driver, Vec3 input) {
        super.tickRidden(driver, input);
        if (!isLocalInstanceAuthoritative()) return;
        float throttle = driver.zza, steering = driver.xxa;
        if (horizontalCollision && Math.abs(speed) > 0.2f) {
            playSound(SoundEvents.IRON_GOLEM_DAMAGE, 0.6f, 0.7f);
            speed *= -0.2f;
        } else if (horizontalCollision) {
            speed *= 0.5f;
        }
        if (throttle > 0) speed = speed < 0 ? Math.min(0, speed + BRAKE) : Math.min(MAX_SPEED, speed + ACCEL * (1.1f - speed / MAX_SPEED));
        else if (throttle < 0) speed = speed > 0 ? Math.max(0, speed - BRAKE) : Math.max(-MAX_REVERSE, speed - ACCEL * 0.6f);
        else speed *= COAST;
        if (!onGround()) speed *= 0.995f;
        if (isInWater()) speed *= 0.6f;
        if (Math.abs(speed) < 0.003f) speed = 0;
        // Steering works with the wheels rolling, and turns the other way in reverse.
        float grip = Mth.clamp(Math.abs(speed) / 0.25f, 0, 1) * (speed < 0 ? -1 : 1);
        float yaw = getYRot() - steering * TURN_DEGREES * grip;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        float rad = yaw * Mth.DEG_TO_RAD;
        Vec3 dm = getDeltaMovement();
        setDeltaMovement(-Mth.sin(rad) * speed, dm.y, Mth.cos(rad) * speed);
    }

    @Override
    protected Vec3 getRiddenInput(Player driver, Vec3 input) {
        return Vec3.ZERO; // tickRidden sets the velocity directly
    }

    @Override
    protected float getRiddenSpeed(Player driver) {
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        float yaw = getYRot();
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        if (getControllingPassenger() == null) speed = 0;
        if (color() == CarColor.POLICE) policeTick();
        // A car that rolls into deep water lets its riders out before they drown.
        if (!level().isClientSide() && isVehicle() && isEyeInFluid(net.minecraft.tags.FluidTags.WATER)) ejectPassengers();
        if (hornCooldown > 0) hornCooldown--;
        if (level().isClientSide()) {
            // Roll the wheels by the distance covered along the heading; tilt the front ones into turns.
            double dx = getX() - xo, dz = getZ() - zo;
            float rad = yaw * Mth.DEG_TO_RAD;
            double along = -Mth.sin(rad) * dx + Mth.cos(rad) * dz;
            wheelSpinO = wheelSpin;
            wheelSpin += (float) (along / (5 / 16.0));
            steer = Mth.lerp(0.4f, steer, Mth.clamp(Mth.wrapDegrees(yaw - yRotO) * 0.12f, -0.5f, 0.5f));
            if (isVehicle() && random.nextInt(along > 0.05 ? 2 : 6) == 0) {
                Vec3 back = new Vec3(0.55, 0.25, -1.95).yRot(-rad);
                level().addParticle(ParticleTypes.SMOKE, getX() + back.x, getY() + back.y, getZ() + back.z, 0, 0.02, 0);
            }
        }
    }

    private int unattended;

    /** Turns this into a parked squad car that leaves when its officers have gone. */
    public void makePoliceCar() {
        setColor(CarColor.POLICE);
        owner = null;
    }

    /** Lights flash; once nobody's using it and no officer is around for half a minute, it drives off. */
    private void policeTick() {
        if (level().isClientSide()) {
            if (tickCount % 4 == 0) {
                boolean red = (tickCount / 8) % 2 == 0;
                float rad = getYRot() * Mth.DEG_TO_RAD;
                Vec3 side = new Vec3(red ? 0.45 : -0.45, 1.75, -0.2).yRot(-rad);
                level().addParticle(new net.minecraft.core.particles.DustParticleOptions(red ? 0xFF2020 : 0x2040FF, 1.4f),
                        getX() + side.x, getY() + side.y, getZ() + side.z, 0, 0, 0);
            }
            return;
        }
        if (tickCount % 20 != 0) return;
        if (isVehicle() || !level().getEntitiesOfClass(com.casinocraft.boss.GoonEntity.class, getBoundingBox().inflate(48, 20, 48),
                com.casinocraft.boss.GoonEntity::isPolice).isEmpty()) {
            unattended = 0;
            return;
        }
        unattended += 20;
        if (unattended > 600 && level().getNearestPlayer(this, 20) == null) discard();
    }

    // Turn the people inside along with the car.
    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        super.positionRider(rider, move);
        float delta = Mth.wrapDegrees(getYRot() - yRotO);
        rider.setYRot(rider.getYRot() + delta);
        rider.setYHeadRot(rider.getYHeadRot() + delta);
        if (rider instanceof LivingEntity l) l.yBodyRot += delta;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions dims, float scale) {
        int i = Math.max(0, getPassengers().indexOf(rider));
        // Driver on the left, passenger on the right, both a little behind the middle.
        return new Vec3(i == 0 ? 0.42 : -0.42, 0.36, -0.15).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected boolean canAddPassenger(Entity rider) {
        return getPassengers().size() < 2 && rider instanceof Player;
    }

    @Override
    public boolean canJump() {
        return true;
    }

    @Override
    public void onPlayerJump(int power) {}

    @Override
    public void handleStartJump(int power) {
        if (hornCooldown > 0) return;
        hornCooldown = 12;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 2.5f, 0.75f);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.NEUTRAL, 2.0f, 1.2f);
    }

    @Override
    public void handleStopJump() {}

    // ------------------------------------------------------------------ getting in and picking up

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            if (level().isClientSide()) return InteractionResult.SUCCESS;
            boolean mayTake = owner == null || owner.equals(player.getUUID())
                    || player instanceof ServerPlayer sp && com.casinocraft.perm.Managers.isOwner(sp);
            if (!mayTake) {
                player.displayClientMessage(Component.literal("This isn't your car"), true);
                return InteractionResult.FAIL;
            }
            if (color() == CarColor.POLICE) {
                player.displayClientMessage(Component.literal("You can't pack up a police car"), true);
                return InteractionResult.FAIL;
            }
            ejectPassengers();
            ItemStack item = new ItemStack(ModItems.CARS.get(color()));
            if (!player.getInventory().add(item)) spawnAtLocation((ServerLevel) level(), item);
            playSound(SoundEvents.ITEM_PICKUP, 1, 0.8f);
            discard();
            return InteractionResult.SUCCESS;
        }
        if (!canAddPassenger(player)) {
            player.displayClientMessage(Component.literal("The car is full"), true);
            return InteractionResult.FAIL;
        }
        if (!level().isClientSide()) player.startRiding(this);
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------ toughness

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(level, source, amount);
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return true;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return hasCustomName();
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("CarColor", entityData.get(COLOR));
        if (owner != null) out.putString("CarOwner", owner.toString());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(COLOR, in.getIntOr("CarColor", 0));
        String o = in.getStringOr("CarOwner", "");
        try {
            owner = o.isEmpty() ? null : UUID.fromString(o);
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        setInvulnerable(true);
    }
}
