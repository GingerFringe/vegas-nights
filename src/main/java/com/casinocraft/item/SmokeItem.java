package com.casinocraft.item;

import com.casinocraft.effect.Intoxication;
import com.casinocraft.registry.ModItems;
import com.casinocraft.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/**
 * Anything you smoke or vape: hold right-click to take a hit. Joints, blunts and cigars are
 * used up; bongs, pens and vapes wear down, and a bong burns one bud from your inventory.
 */
public class SmokeItem extends Item {
    public enum Kind {
        JOINT(false, 1), BLUNT(false, 2), BONG(true, 2), THC_PEN(true, 1), VAPE(true, 0), CIGAR(false, 0);

        final boolean durable;
        final int potency;

        Kind(boolean durable, int potency) {
            this.durable = durable;
            this.potency = potency;
        }
    }

    private final Kind kind;

    public SmokeItem(Properties p, Kind kind) {
        super(p);
        this.kind = kind;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (kind == Kind.BONG && findBud(player) == null && !player.getAbilities().instabuild) {
            if (!level.isClientSide()) player.displayClientMessage(Component.literal("Pack it first: you need some weed in your inventory"), true);
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        if (!level.isClientSide()) {
            boolean electric = kind == Kind.VAPE || kind == Kind.THC_PEN;
            level.playSound(null, player.getX(), player.getY(), player.getZ(), electric ? ModSounds.VAPE : ModSounds.LIGHTER, SoundSource.PLAYERS,
                    electric ? 0.6f : 0.8f, 0.95f + player.getRandom().nextFloat() * 0.1f);
        }
        return InteractionResult.CONSUME;
    }

    /** Halfway through the hit: the draw (or the bong bubbling). */
    @Override
    public void onUseTick(Level level, LivingEntity e, ItemStack stack, int remaining) {
        if (level.isClientSide()) return;
        int total = getUseDuration(stack, e);
        if (total - remaining == total / 3) {
            level.playSound(null, e.getX(), e.getY(), e.getZ(), kind == Kind.BONG ? ModSounds.BONG : ModSounds.INHALE, SoundSource.PLAYERS, 0.8f,
                    0.9f + e.getRandom().nextFloat() * 0.2f);
        }
    }

    /** Recent hits per player, for chain-smoking coughs. */
    private static final java.util.Map<java.util.UUID, java.util.ArrayDeque<Long>> HITS = new java.util.HashMap<>();

    /** True if this hit is the third (or more) within 30 seconds, or a big bong rip that went wrong. */
    private boolean chainSmoking(LivingEntity e, long now) {
        var q = HITS.computeIfAbsent(e.getUUID(), k -> new java.util.ArrayDeque<>());
        while (!q.isEmpty() && now - q.peekFirst() > 600) q.pollFirst();
        q.addLast(now);
        if (HITS.size() > 256) HITS.entrySet().removeIf(en -> en.getValue().isEmpty() || now - en.getValue().peekLast() > 600);
        return q.size() >= 3 || (kind == Kind.BONG && e.getRandom().nextInt(3) == 0);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity e) {
        return kind == Kind.BONG ? 40 : 28;
    }

    private static ItemStack findBud(Player p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModItems.WEED)) return s;
        }
        return null;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity e) {
        if (!(level instanceof ServerLevel server)) return stack;
        if (kind == Kind.BONG && e instanceof Player p) {
            ItemStack bud = findBud(p);
            if (bud == null && !p.getAbilities().instabuild) return stack;
            if (bud != null) bud.shrink(1);
        }
        if (kind == Kind.VAPE || kind == Kind.CIGAR) Intoxication.nicotine(e, kind == Kind.CIGAR ? 120 : 45);
        else Intoxication.smoke(e, kind.potency);

        // Exhale a cloud, a little way out so it doesn't fog the smoker's own view
        Vec3 look = e.getLookAngle();
        Vec3 m = e.getEyePosition().add(look.scale(1.1)).add(0, -0.2, 0);
        boolean vapor = kind == Kind.VAPE || kind == Kind.THC_PEN;
        server.sendParticles(vapor ? ParticleTypes.CLOUD : ParticleTypes.CAMPFIRE_COSY_SMOKE, m.x + look.x * 0.4, m.y, m.z + look.z * 0.4,
                vapor ? 6 : 1, 0.1, 0.03, 0.1, vapor ? 0.015 : 0.003);
        server.sendParticles(ParticleTypes.WHITE_SMOKE, m.x, m.y, m.z, 5, 0.12, 0.05, 0.12, 0.015);
        if (chainSmoking(e, server.getGameTime())) {
            server.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.COUGH, SoundSource.PLAYERS, 1.0f,
                    0.9f + e.getRandom().nextFloat() * 0.25f);
            server.sendParticles(ParticleTypes.POOF, m.x + look.x * 0.8, m.y - 0.1, m.z + look.z * 0.8, 3, 0.15, 0.08, 0.15, 0.02);
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 30, 0, false, false));
            if (e instanceof Player p) p.displayClientMessage(Component.literal("*cough* *cough* Easy there..."), true);
        } else {
            server.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.EXHALE, SoundSource.PLAYERS, 0.7f,
                    0.9f + e.getRandom().nextFloat() * 0.2f);
        }

        if (kind.durable) {
            stack.hurtAndBreak(1, e, e.getUsedItemHand() == InteractionHand.OFF_HAND
                    ? net.minecraft.world.entity.EquipmentSlot.OFFHAND : net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        } else {
            stack.consume(1, e);
        }
        if (e instanceof Player p) p.getCooldowns().addCooldown(stack, 20);
        return stack;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        switch (kind) {
            case VAPE, CIGAR -> out.accept(Component.literal("Nicotine: a quick buzz").withStyle(ChatFormatting.GRAY));
            case BONG -> out.accept(Component.literal("Burns one weed per hit").withStyle(ChatFormatting.GRAY));
            default -> out.accept(Component.literal("Gets you high").withStyle(ChatFormatting.GREEN));
        }
        out.accept(Component.literal("Hold right-click to use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
