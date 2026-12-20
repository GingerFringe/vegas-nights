package com.casinocraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A casino guest, dealer, performer or shopkeeper. It can't be hit, pushed or damaged, and never
 * despawns. Shopkeepers and a few locals can be talked to (right-click). Some guests walk around
 * or go from game to game, and everyone panics at gunfire (see {@link NpcBrain}). The ones that
 * stand still skip almost all of the usual entity work, so a busy strip stays cheap to run.
 * Admins can remove one with /kill.
 */
public class CasinoNpc extends Mob {
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(CasinoNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POSE_ID = SynchedEntityData.defineId(CasinoNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> SHOP = SynchedEntityData.defineId(CasinoNpc.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> ROLE = SynchedEntityData.defineId(CasinoNpc.class, EntityDataSerializers.STRING);
    /** True while it's walking (and a moment after), so clients know to animate it. */
    private static final EntityDataAccessor<Boolean> MOVING = SynchedEntityData.defineId(CasinoNpc.class, EntityDataSerializers.BOOLEAN);

    /** Strollers placed by a design wander this far from where they were placed (0 = stand still). */
    private int walkRadius;
    /** Put down by hand with /casinocraft npc: never thinned out of the crowd. */
    private boolean placed;
    /** Where it was placed, which way it faced and how it stood: it goes back there after a scare. */
    private double homeX, homeY, homeZ;
    private float homeYaw;
    private NpcPose homePose;
    private boolean hasHome;
    /** Whether a game is within a few blocks of home: 0 not checked yet, 1 no, 2 yes. */
    private byte gameNear;
    /** Thinning and walk roles are worked out on the first tick after spawning or loading. */
    private boolean crowdChecked;
    private final NpcBrain brain = new NpcBrain(this);
    /** For Jose's doorman: the fight in progress and when the next may start (game time). */
    public java.util.UUID bossId;
    public long bossCooldownUntil;

    public CasinoNpc(EntityType<? extends CasinoNpc> type, Level level) {
        super(type, level);
        setNoAi(true);
        setInvulnerable(true);
        setPersistenceRequired();
        setSilent(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, 0);
        builder.define(POSE_ID, 0);
        builder.define(SHOP, "");
        builder.define(ROLE, "");
        builder.define(MOVING, false);
    }

    public NpcBrain brain() {
        return brain;
    }

    void setMoving(boolean moving) {
        if (entityData.get(MOVING) != moving) entityData.set(MOVING, moving);
    }

    double homeX() {
        ensureHome();
        return homeX;
    }

    double homeZ() {
        ensureHome();
        return homeZ;
    }

    /** The height it walks at: where it was placed. */
    double walkY() {
        ensureHome();
        return homeY;
    }

    /** How it stands when it's not walking: its pose when it was placed. */
    NpcPose idlePose() {
        ensureHome();
        return homePose;
    }

    boolean sitting() {
        NpcPose p = idlePose();
        return p == NpcPose.SIT || p == NpcPose.LOUNGE || p == NpcPose.POLE || p == NpcPose.DJ;
    }

    /** The doorman and the loan shark have seen worse. */
    boolean canPanic() {
        String r = role();
        return isAlive() && !r.equals("boss_gate") && !r.equals("loan_shark") && !r.equals("doctor");
    }

    private void ensureHome() {
        if (hasHome) return;
        hasHome = true;
        homeX = getX();
        homeY = getY();
        homeZ = getZ();
        homeYaw = getYRot();
        NpcPose p = npcPose();
        homePose = p == NpcPose.COWER || p == NpcPose.PRONE ? NpcPose.STAND : p;
    }

    /** Back to its spot, facing the way it did, doing what it did. */
    void goHome() {
        ensureHome();
        setPos(homeX, homeY, homeZ);
        face(homeYaw);
        setNpcPose(homePose);
    }

    public NpcLook look() {
        return NpcLook.byIndex(entityData.get(LOOK));
    }

    public NpcPose npcPose() {
        return NpcPose.byIndex(entityData.get(POSE_ID));
    }

    /** The shop this NPC runs, or null for a decorative NPC. */
    public com.casinocraft.shop.Shop shop() {
        return com.casinocraft.shop.Shop.byId(entityData.get(SHOP));
    }

    public void setShop(com.casinocraft.shop.Shop shop) {
        entityData.set(SHOP, shop == null ? "" : shop.id());
        if (shop != null && com.casinocraft.config.CasinoConfig.get().general.shopkeeperNameTags) {
            setCustomName(net.minecraft.network.chat.Component.literal(shop.title).withStyle(net.minecraft.ChatFormatting.GOLD));
            setCustomNameVisible(true);
        } else if (shop == null) {
            setCustomName(null);
            setCustomNameVisible(false);
        }
    }

    /** What happens when a player right-clicks: "" (nothing), or a talk role such as tourist, beggar, performer, boss_gate. */
    public String role() {
        return entityData.get(ROLE);
    }

    public void setRole(String role) {
        entityData.set(ROLE, role == null ? "" : role);
    }

    /** Lets the NPC stroll around its current spot. */
    public void setWalkRadius(int radius) {
        walkRadius = Math.max(0, Math.min(radius, 16));
        hasHome = false;
        ensureHome();
    }

    public void setLook(NpcLook look) {
        entityData.set(LOOK, look.ordinal());
    }

    public void setNpcPose(NpcPose pose) {
        entityData.set(POSE_ID, pose.ordinal());
        if (pose == NpcPose.DRINK) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.HONEY_BOTTLE));
        if (pose == NpcPose.PLAY_MUSIC && look() == NpcLook.SAXOPHONIST) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOAT_HORN));
        if (pose == NpcPose.SMOKE) {
            var item = switch (look()) {
                case GUEST_HIGH_ROLLER, GUEST_TUXEDO, GUEST_SUIT_GREY -> com.casinocraft.registry.ModItems.CIGAR;
                case CLUBBER_NEON, CLUBBER_GLITTER, GUEST_TRACKSUIT -> com.casinocraft.registry.ModItems.VAPE;
                default -> com.casinocraft.Edition.CLEAN ? com.casinocraft.registry.ModItems.CIGAR : com.casinocraft.registry.ModItems.JOINT;
            };
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
        }
        if (pose == NpcPose.DRINK && (look() == NpcLook.CLUBBER_SEQUIN || look() == NpcLook.BRIDE || look() == NpcLook.GROOM))
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(com.casinocraft.registry.ModItems.CHAMPAGNE));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
    }

    /** Faces the NPC in a fixed direction (degrees, Minecraft yaw). */
    public void face(float yaw) {
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        yRotO = yaw;
        yHeadRotO = yaw;
        yBodyRotO = yaw;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("CasinoLook", entityData.get(LOOK));
        out.putInt("CasinoPose", entityData.get(POSE_ID));
        out.putString("CasinoShop", entityData.get(SHOP));
        out.putString("CasinoRole", entityData.get(ROLE));
        if (bossCooldownUntil > 0) out.putLong("BossCooldown", bossCooldownUntil);
        if (bossId != null) out.putString("BossId", bossId.toString());
        if (walkRadius > 0) out.putInt("CasinoWalk", walkRadius);
        if (placed) out.putBoolean("CasinoPlaced", true);
        ensureHome();
        out.putDouble("HomeX", homeX);
        out.putDouble("HomeY", homeY);
        out.putDouble("HomeZ", homeZ);
        out.putFloat("HomeYaw", homeYaw);
        out.putInt("HomePose", homePose.ordinal());
        out.putByte("GameNear", gameNear);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(LOOK, in.getIntOr("CasinoLook", 0));
        entityData.set(POSE_ID, in.getIntOr("CasinoPose", 0));
        entityData.set(SHOP, in.getStringOr("CasinoShop", ""));
        entityData.set(ROLE, in.getStringOr("CasinoRole", ""));
        bossCooldownUntil = in.getLongOr("BossCooldown", 0L);
        String bid = in.getStringOr("BossId", "");
        try {
            bossId = bid.isEmpty() ? null : java.util.UUID.fromString(bid);
        } catch (IllegalArgumentException e) {
            bossId = null;
        }
        walkRadius = in.getIntOr("CasinoWalk", 0);
        placed = in.getBooleanOr("CasinoPlaced", false);
        homeX = in.getDoubleOr("HomeX", getX());
        homeY = in.getDoubleOr("HomeY", getY());
        homeZ = in.getDoubleOr("HomeZ", getZ());
        homeYaw = in.getFloatOr("HomeYaw", getYRot());
        NpcPose saved = NpcPose.byIndex(in.getIntOr("HomePose", entityData.get(POSE_ID)));
        homePose = saved == NpcPose.COWER || saved == NpcPose.PRONE ? NpcPose.STAND : saved;
        hasHome = true;
        gameNear = in.getByteOr("GameNear", (byte) 0);
        crowdChecked = false;
        setNoAi(true);
        setInvulnerable(true);
        if (com.casinocraft.Edition.CLEAN && com.casinocraft.Edition.isDancer(look())) {
            NpcLook was = look();
            setLook(com.casinocraft.Edition.look(was, getUUID().hashCode()));
            NpcPose now = com.casinocraft.Edition.pose(was, look(), NpcPose.POLE);
            entityData.set(POSE_ID, now.ordinal());
            homePose = now;
        }
    }

    public void markPlaced() {
        placed = true;
    }

    private static double roll(long seed) {
        seed ^= seed >>> 33;
        seed *= 0xff51afd7ed558ccdL;
        seed ^= seed >>> 33;
        seed *= 0xc4ceb9fe1a85ec53L;
        seed ^= seed >>> 33;
        return (seed >>> 11) * 0x1.0p-53;
    }

    /**
     * Thins the crowd to the Crowd settings and decides who walks. Every roll comes from the NPC's
     * own id, so the same NPC always gets the same answer and lowering the density later removes
     * more (raising it can't bring anyone back).
     */
    private void crowdCheck(ServerLevel level) {
        crowdChecked = true;
        var c = com.casinocraft.config.CasinoConfig.get().crowd;
        long id = getUUID().getMostSignificantBits() * 31 + getUUID().getLeastSignificantBits();
        String r = role();
        boolean decorative = !placed && shop() == null && r.isEmpty() && look().role == NpcLook.Role.GUEST;
        if (decorative && roll(id) >= c.density) {
            discard();
            return;
        }
        ensureHome();
        // Anyone left lying on the floor when the world was saved gets up.
        NpcPose now = npcPose();
        if (now == NpcPose.COWER || now == NpcPose.PRONE) goHome();
        brain.mode = NpcBrain.NONE;
        if (walkRadius > 0) {
            brain.mode = NpcBrain.WANDER;
            brain.radius = walkRadius;
            return;
        }
        boolean chatty = r.equals("tourist") || r.equals("local") || r.equals("gambler");
        NpcPose p = homePose;
        boolean standing = p == NpcPose.STAND || p == NpcPose.CHEER || p == NpcPose.DRINK || p == NpcPose.SMOKE || p == NpcPose.WAVE;
        if (!(decorative || chatty)) return;
        if (gameNear == 0) gameNear = NpcBrain.nearGame(level, BlockPos.containing(homeX, homeY, homeZ), 8) ? (byte) 2 : (byte) 1;
        double r2 = roll(id * 0x9E3779B97F4A7C15L + 7);
        if (!standing) {
            // Someone sitting at the slots now and then gets up and tries their luck elsewhere.
            if (p == NpcPose.SIT && decorative && gameNear == 2 && r2 < c.gamblers * 0.5) {
                brain.mode = NpcBrain.GAMBLER;
                brain.radius = 14;
            }
            // Of the guests who'd only sit there, keep some: enough to fill the room, not every seat.
            if (decorative && brain.mode == NpcBrain.NONE && roll(id * 0x632BE59BD9B4E019L + 3) >= c.seated) discard();
            return;
        }
        if (gameNear == 2) {
            if (r2 < c.gamblers) {
                brain.mode = NpcBrain.GAMBLER;
                brain.radius = 14;
            }
        } else if (r2 < c.walkers) {
            brain.mode = NpcBrain.WANDER;
            brain.radius = 7;
        }
        // A decorative guest who'd only stand there doing nothing isn't worth the space: the crowd
        // is the people sitting down, the walkers and the gamblers.
        if (decorative && brain.mode == NpcBrain.NONE) discard();
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            if (!crowdChecked) {
                crowdCheck(server);
                if (isRemoved()) return;
            }
            boolean busy = brain.active();
            if (busy) brain.tick(server);
            // Standing still: only the occasional full tick, to keep the entity in good order.
            if (!busy && tickCount % 20 != 0) return;
        } else if (!entityData.get(MOVING) && tickCount > 3 && tickCount % 20 != 0) {
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        float yaw = getYRot();
        super.tick();
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPickable() {
        return !entityData.get(SHOP).isEmpty() || !entityData.get(ROLE).isEmpty() || "dancer".equals(NpcTalk.talkRole(this));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {}

    @Override
    public void push(double x, double y, double z) {}

    @Override
    protected void doPush(Entity entity) {}

    @Override
    protected void pushEntities() {}

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile() {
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
    public boolean attackable() {
        return false;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (shop() == null && NpcTalk.talkRole(this).isEmpty()) return InteractionResult.PASS;
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            if (shop() != null) com.casinocraft.game.ServerGames.openShop(sp, this);
            else NpcTalk.interact(sp, this, hand);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }
}
