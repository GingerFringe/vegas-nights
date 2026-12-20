package com.casinocraft.item;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.registry.ModComponents;
import com.casinocraft.registry.ModDamage;
import com.casinocraft.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A hitscan firearm. Right-click fires (hold for automatics); it reloads by itself from ammo
 * in your inventory when the magazine runs dry, or sneak + right-click to reload early.
 */
public class GunItem extends Item {
    public record Stats(float damage, int pellets, float spreadDegrees, double range, int interval, int magazine, int reloadTicks,
                        boolean automatic, Supplier<Item> ammo, Supplier<SoundEvent> sound, float knockback) {}

    public final Stats stats;

    public GunItem(Properties p, Stats stats) {
        super(p.component(ModComponents.AMMO, 0));
        this.stats = stats;
    }

    public static int ammo(ItemStack s) {
        return s.getOrDefault(ModComponents.AMMO, 0);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (player.isShiftKeyDown()) {
            if (level instanceof ServerLevel server) reload(server, player, stack, true);
            return InteractionResult.SUCCESS;
        }
        if (stats.automatic) {
            player.startUsingItem(hand);
            if (level instanceof ServerLevel server) fire(server, player, stack);
            return InteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel server) {
            fire(server, player, stack);
            if (!player.getCooldowns().isOnCooldown(stack)) player.getCooldowns().addCooldown(stack, stats.interval);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onUseTick(Level level, LivingEntity e, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || !(e instanceof Player p)) return;
        int used = getUseDuration(stack, e) - remaining;
        if (used > 0 && used % stats.interval == 0) {
            if (p.getCooldowns().isOnCooldown(stack)) return;
            fire(server, p, stack);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity e) {
        return stats.automatic ? 72000 : 0;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    private void fire(ServerLevel level, Player p, ItemStack stack) {
        CasinoConfig.General g = CasinoConfig.get().general;
        if (!g.gunsEnabled) {
            p.displayClientMessage(Component.literal("Guns are turned off on this world"), true);
            p.stopUsingItem();
            return;
        }
        int loaded = ammo(stack);
        if (loaded <= 0) {
            p.stopUsingItem();
            if (!reload(level, p, stack, false)) {
                level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.EMPTY, SoundSource.PLAYERS, 0.8f, 1f);
                p.getCooldowns().addCooldown(stack, 10);
                p.displayClientMessage(Component.literal("Out of ammo: buy " + new ItemStack(stats.ammo.get()).getHoverName().getString()
                        + " from a black market dealer"), true);
            }
            return;
        }
        if (!p.getAbilities().instabuild) stack.set(ModComponents.AMMO, loaded - 1);

        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Entity hitAny = null;
        for (int i = 0; i < stats.pellets; i++) {
            Vec3 dir = spread(look, stats.spreadDegrees * (p.isShiftKeyDown() ? 0.5f : 1f), level);
            Entity hit = shoot(level, p, eye, dir, g);
            if (hit != null) hitAny = hit;
        }
        // People nearby duck or run, and the police take note.
        com.casinocraft.entity.NpcBrain.alarm(level, p.position(), 16, 200);
        if (p instanceof net.minecraft.server.level.ServerPlayer sp) com.casinocraft.police.Police.gunfire(sp, hitAny);
        Vec3 muzzle = eye.add(look.scale(0.9)).add(rightOf(look).scale(0.25)).add(0, -0.2, 0);
        level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 3, 0.03, 0.03, 0.03, 0.01);
        level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 1, 0, 0, 0, 0.0);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), stats.sound.get(), SoundSource.PLAYERS, 1.6f, 0.95f + level.random.nextFloat() * 0.1f);
    }

    private static Vec3 rightOf(Vec3 look) {
        return new Vec3(-look.z, 0, look.x).normalize();
    }

    private static Vec3 spread(Vec3 dir, float degrees, ServerLevel level) {
        if (degrees <= 0) return dir;
        double r = Math.toRadians(degrees);
        double yaw = (level.random.nextDouble() - 0.5) * 2 * r, pitch = (level.random.nextDouble() - 0.5) * 2 * r;
        return dir.yRot((float) yaw).xRot((float) pitch).normalize();
    }

    /** Fires one bullet; returns what it hit, or null. */
    private Entity shoot(ServerLevel level, Player p, Vec3 from, Vec3 dir, CasinoConfig.General g) {
        Vec3 to = from.add(dir.scale(stats.range));
        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        AABB area = p.getBoundingBox().expandTowards(end.subtract(from)).inflate(1.0);
        Entity struck = null;
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, p, from, end, area,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != p && !(e instanceof CasinoNpc) && e.isPickable(), 0.1f);
        if (hit != null) {
            end = hit.getLocation();
            Entity target = hit.getEntity();
            struck = target;
            boolean pvpBlocked = target instanceof Player && (!g.gunsHurtPlayers || !level.isPvpAllowed());
            if (!pvpBlocked && target instanceof LivingEntity living) {
                float dmg = (float) (stats.damage * g.gunDamage);
                if (end.y > living.getEyeY() - 0.25) dmg *= 1.5f; // headshot
                living.invulnerableTime = 0;
                if (living.hurtServer(level, ModDamage.bullet(level, p), dmg) && stats.knockback > 0) {
                    living.knockback(stats.knockback, -dir.x, -dir.z);
                }
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, end.x, end.y, end.z, 2, 0.1, 0.1, 0.1, 0.1);
            }
        } else if (block.getType() == HitResult.Type.BLOCK) {
            BlockState state = level.getBlockState(block.getBlockPos());
            if (!state.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), end.x, end.y, end.z, 6, 0.05, 0.05, 0.05, 0.1);
            }
            level.sendParticles(ParticleTypes.SMOKE, end.x, end.y, end.z, 2, 0.02, 0.02, 0.02, 0.01);
        }
        // Tracer
        double len = end.distanceTo(from);
        for (double d = 1.5; d < len; d += 2.0) {
            Vec3 t = from.add(dir.scale(d));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, t.x, t.y - 0.1, t.z, 1, 0, 0, 0, 0);
        }
        return struck;
    }

    /** Loads rounds from the inventory. Returns false when there was nothing to load. */
    private boolean reload(ServerLevel level, Player p, ItemStack stack, boolean manual) {
        int loaded = ammo(stack);
        int want = stats.magazine - loaded;
        if (want <= 0) {
            if (manual) p.displayClientMessage(Component.literal("Magazine is full"), true);
            return true;
        }
        int got = 0;
        if (p.getAbilities().instabuild) {
            got = want;
        } else {
            Inventory inv = p.getInventory();
            Item ammo = stats.ammo.get();
            for (int i = 0; i < inv.getContainerSize() && got < want; i++) {
                ItemStack s = inv.getItem(i);
                if (!s.is(ammo)) continue;
                int k = Math.min(want - got, s.getCount());
                s.shrink(k);
                got += k;
            }
        }
        if (got == 0) {
            if (manual) p.displayClientMessage(Component.literal("No " + new ItemStack(stats.ammo.get()).getHoverName().getString() + " to load"), true);
            return false;
        }
        stack.set(ModComponents.AMMO, loaded + got);
        p.getCooldowns().addCooldown(stack, stats.reloadTicks);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.RELOAD, SoundSource.PLAYERS, 1f, 1f);
        p.displayClientMessage(Component.literal("Reloading... " + (loaded + got) + "/" + stats.magazine), true);
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * ammo(stack) / stats.magazine);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return ammo(stack) == 0 ? 0xE03030 : 0xF0C040;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.literal("Ammo: " + ammo(stack) + "/" + stats.magazine).withStyle(ChatFormatting.YELLOW));
        String dmg = stats.pellets > 1 ? stats.pellets + " x " + fmt(stats.damage) : fmt(stats.damage);
        out.accept(Component.literal("Damage " + dmg + ", range " + (int) stats.range + (stats.automatic ? ", automatic" : "")).withStyle(ChatFormatting.GRAY));
        out.accept(Component.literal("Uses " + new ItemStack(stats.ammo.get()).getHoverName().getString()).withStyle(ChatFormatting.GRAY));
        out.accept(Component.literal("Sneak + right-click to reload").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String fmt(float f) {
        return f == Mth.floor(f) ? String.valueOf((int) f) : String.valueOf(f);
    }
}
