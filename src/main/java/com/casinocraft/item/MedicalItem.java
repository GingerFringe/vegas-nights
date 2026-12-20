package com.casinocraft.item;

import com.casinocraft.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Hospital medicine: heals you up, or gives you a boost for a while. */
public class MedicalItem extends Item {
    public enum Kind {
        BANDAGE("Heals 3 hearts"),
        FIRST_AID_KIT("Heals you to full and cures poison, wither and the like"),
        IV_DRIP("10 extra hearts for 10 minutes, then heals you to full"),
        PAINKILLERS("Regeneration II for 30 s, Resistance for 3 min"),
        ADRENALINE_SHOT("Speed II, Strength II and Haste for 90 s"),
        ANTIDOTE("Cures every bad effect, and sobers you up"),
        EYE_DROPS("Night Vision for 8 minutes"),
        BURN_GEL("Puts you out; Fire Resistance for 3 minutes");

        final String tooltip;

        Kind(String tooltip) {
            this.tooltip = tooltip;
        }
    }

    public final Kind kind;

    public MedicalItem(Properties p, Kind kind) {
        super(p);
        this.kind = kind;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity e) {
        if (!level.isClientSide()) {
            treat(e);
            if (e instanceof Player p) p.getCooldowns().addCooldown(stack, 20);
        }
        return super.finishUsingItem(stack, level, e);
    }

    private void treat(LivingEntity e) {
        switch (kind) {
            case BANDAGE -> e.heal(6);
            case FIRST_AID_KIT -> {
                cure(e, false);
                e.clearFire();
                e.setHealth(e.getMaxHealth());
            }
            case IV_DRIP -> {
                e.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 20 * 600, 4));
                e.setHealth(e.getMaxHealth());
                if (e instanceof Player p) p.getFoodData().eat(6, 0.6f);
            }
            case PAINKILLERS -> {
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 30, 1));
                e.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 180, 0));
            }
            case ADRENALINE_SHOT -> {
                e.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 90, 1));
                e.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 20 * 90, 1));
                e.addEffect(new MobEffectInstance(MobEffects.HASTE, 20 * 90, 0));
            }
            case ANTIDOTE -> cure(e, true);
            case EYE_DROPS -> e.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 480, 0));
            case BURN_GEL -> {
                e.clearFire();
                e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 180, 0));
            }
        }
    }

    /** Removes harmful effects (and with `sober`, being drunk, high or buzzed too). */
    private static void cure(LivingEntity e, boolean sober) {
        List<Holder<MobEffect>> remove = new ArrayList<>();
        for (MobEffectInstance i : e.getActiveEffects()) {
            Holder<MobEffect> h = i.getEffect();
            boolean bad = h.value().getCategory() == MobEffectCategory.HARMFUL;
            boolean intox = h.equals(ModEffects.DRUNK) || h.equals(ModEffects.HIGH) || h.equals(ModEffects.BUZZED);
            if (bad && !intox || sober && intox) remove.add(h);
        }
        for (Holder<MobEffect> h : remove) e.removeEffect(h);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.literal(kind.tooltip).withStyle(ChatFormatting.AQUA));
    }
}
