package com.casinocraft.boss;

import com.casinocraft.registry.ModItems;
import com.casinocraft.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A hired gun. Variants 0-2 are Jose's crew (suits, pistols), 3-4 bank security guards, 5-6 the
 * loan shark's enforcers (bats and knives, no guns) and 7 the bank's head of security (shotgun).
 */
public class GoonEntity extends Gangster {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(GoonEntity.class, EntityDataSerializers.INT);
    private static final String[] NAMES = {"Big Tony", "Knuckles", "Sal", "Paulie", "Vinnie", "Frankie", "Mickey", "Rocco", "Benny", "Nicky"};
    private static final String[] GUARDS = {"Officer Hale", "Officer Diaz", "Officer Brooks", "Officer Kim", "Officer Novak", "Officer Grant"};
    private static final String[] ENFORCERS = {"Tiny", "The Collector", "Bruno", "Kneecaps", "Moose", "Dutch"};
    private static final String[] POLICE = {"Ofc. Reyes", "Ofc. Murphy", "Ofc. Chen", "Ofc. Walker", "Ofc. Patel", "Ofc. Ortiz", "Ofc. Shaw",
            "Sgt. Ramirez", "Ofc. Hughes", "Ofc. Larsen"};
    public static final int GUARD = 3, ENFORCER = 5, CHIEF = 7, POLICE_OFFICER = 8, C_HUA = 10;

    /** An enforcer's mark: the player who owes the loan shark. */
    private java.util.UUID quarry;

    public GoonEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(VARIANT, 0);
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    public boolean isGuard() {
        int v = variant();
        return v == 3 || v == 4 || v == CHIEF;
    }

    public boolean isPolice() {
        int v = variant();
        return v == 8 || v == 9;
    }

    public boolean isEnforcer() {
        int v = variant();
        return v == 5 || v == 6;
    }

    public java.util.UUID quarry() {
        return quarry;
    }


    /** A bank security guard: a pistol and a uniform. */
    public void armGuard(RandomSource r) {
        entityData.set(VARIANT, GUARD + r.nextInt(2));
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PISTOL));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        setCustomName(Component.literal(GUARDS[r.nextInt(GUARDS.length)]).withStyle(ChatFormatting.BLUE));
        vest();
        setStats(60, 4, 0, 6, 0.28); // +8 armor and 2 toughness from the vest
    }

    /** The head of security: tougher, with a shotgun. */
    public void armChief() {
        entityData.set(VARIANT, CHIEF);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SHOTGUN));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        setCustomName(Component.literal("Head of Security").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD));
        vest();
        setStats(280, 8, 2, 9, 0.27); // +8 armor and 2 toughness from the vest
    }

    /** A police officer: pistol, vest, about a player's health. */
    public void armPolice(RandomSource r) {
        entityData.set(VARIANT, POLICE_OFFICER + r.nextInt(2));
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PISTOL));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        vest();
        setCustomName(Component.literal(POLICE[r.nextInt(POLICE.length)]).withStyle(ChatFormatting.DARK_AQUA));
        setStats(20, 0, 0, 5, 0.3); // a zombie's health; the vest is their armor
    }

    /** A bulletproof vest, worn where you can see it; now and then one survives the fight. */
    private void vest() {
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.KEVLAR_VEST));
        setDropChance(EquipmentSlot.CHEST, 0.05f);
    }

    /** One of the loan shark's enforcers, sent after the player who owes. */
    public void armEnforcer(RandomSource r, java.util.UUID mark) {
        entityData.set(VARIANT, ENFORCER + r.nextInt(2));
        quarry = mark;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(r.nextBoolean() ? ModItems.BASEBALL_BAT : ModItems.COMBAT_KNIFE));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        setCustomName(Component.literal(ENFORCERS[r.nextInt(ENFORCERS.length)]).withStyle(ChatFormatting.DARK_PURPLE));
        setStats(40, 6, 2, 9, 0.31);
    }

    @Override
    protected double shootRange() {
        return isEnforcer() ? 0 : variant() == CHIEF ? 10 : super.shootRange();
    }

    @Override
    protected int shotsPerBurst() {
        return variant() == CHIEF ? 6 : 1;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        // Bank guards left over from a heist that ended with the server go home.
        if (tickCount % 40 == 0 && getTags().contains(com.casinocraft.heist.Heist.GUARD_TAG) && !com.casinocraft.heist.Heist.running()) {
            discard();
            return;
        }
        if (isPolice()) {
            policeStep();
            return;
        }
        if (quarry == null) return;
        // Enforcers only want the player who owes, and go home once the debt is paid.
        if (tickCount % 20 == 0 && !com.casinocraft.loans.LoanShark.wanted(level.getServer(), quarry)) {
            discard();
            return;
        }
        // They only fight someone else who hits them first.
        var t = getTarget();
        boolean bystander = t instanceof net.minecraft.world.entity.player.Player && !t.getUUID().equals(quarry) && getLastHurtByMob() != t;
        if (t == null || !t.isAlive() || bystander) {
            var p = level.getServer().getPlayerList().getPlayer(quarry);
            setTarget(p != null && p.level() == level && !p.isSpectator() && !p.isCreative() ? p : null);
        }
    }

    private int idle;

    /** Officers go after whoever's wanted nearby, or whoever hits them; with nobody left, they leave. */
    private void policeStep() {
        if (tickCount % 10 != 0) return;
        var t = getTarget();
        boolean fair = t != null && t.isAlive() && (com.casinocraft.police.Police.isWanted(t) || getLastHurtByMob() == t);
        if (!fair) {
            var s = com.casinocraft.police.Police.suspect(this);
            setTarget(s);
            fair = s != null;
        }
        idle = fair ? 0 : idle + 10;
        if (idle > 200 && (level().getNearestPlayer(this, 16) == null || idle > 1200)) discard();
    }

    /** Who this one is allowed to go after on its own. */
    @Override
    protected boolean mayTarget(LivingEntity t) {
        if (isPolice()) return com.casinocraft.police.Police.isWanted(t);
        if (isEnforcer()) return quarry != null && t.getUUID().equals(quarry);
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && isPolice() && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer p && !source.is(com.casinocraft.registry.ModDamage.BULLET))
            com.casinocraft.police.Police.assaulted(p);
        return hurt;
    }

    void arm(RandomSource r) {
        entityData.set(VARIANT, r.nextInt(3));
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(r.nextInt(4) == 0 ? ModItems.REVOLVER : ModItems.PISTOL));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        setCustomName(Component.literal(NAMES[r.nextInt(NAMES.length)]).withStyle(ChatFormatting.GRAY));
        setStats(60, 8, 2, 7, 0.28);
    }

    /** Jose's right-hand man: one per fight, same stats as the rest of the crew. */
    void armCHua() {
        entityData.set(VARIANT, C_HUA);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.REVOLVER));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        setCustomName(Component.literal("C-Hua").withStyle(ChatFormatting.GRAY));
        setStats(60, 8, 2, 7, 0.28);
    }

    @Override
    protected float shotDamage() {
        return variant() == CHIEF ? 3.2f : 4.5f;
    }

    @Override
    protected int shotCooldown() {
        return variant() == CHIEF ? 36 + random.nextInt(10) : 26 + random.nextInt(12);
    }

    @Override
    protected double accuracy() {
        return 0.5;
    }

    @Override
    protected SoundEvent gunSound() {
        return variant() == CHIEF ? ModSounds.SHOTGUN : ModSounds.PISTOL;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isEnforcer()) {
            if (random.nextInt(3) == 0) spawnAtLocation(level, new ItemStack(ModItems.CASH_20, 1 + random.nextInt(3)));
            return;
        }
        if (isPolice()) {
            if (random.nextInt(3) == 0) spawnAtLocation(level, new ItemStack(ModItems.PISTOL_AMMO, 3 + random.nextInt(6)));
            return;
        }
        if (variant() == CHIEF) {
            spawnAtLocation(level, new ItemStack(ModItems.CASH_100, 10 + random.nextInt(6)));
            spawnAtLocation(level, new ItemStack(ModItems.SHOTGUN_SHELLS, 8 + random.nextInt(8)));
            return;
        }
        spawnAtLocation(level, new ItemStack(ModItems.CASH_100, 1 + random.nextInt(3)));
        if (random.nextBoolean()) spawnAtLocation(level, new ItemStack(ModItems.PISTOL_AMMO, 4 + random.nextInt(8)));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Variant", variant());
        if (quarry != null) out.putString("Quarry", quarry.toString());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(VARIANT, in.getIntOr("Variant", 0));
        String q = in.getStringOr("Quarry", "");
        try {
            quarry = q.isEmpty() ? null : java.util.UUID.fromString(q);
        } catch (IllegalArgumentException e) {
            quarry = null;
        }
    }
}
