package com.casinocraft.effect;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import com.casinocraft.CasinoCraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Drunk, levels I (tipsy) to V (blackout). A little extra punch, a little less speed, and
 * from level II on the world starts to sway and your feet wander.
 */
public class DrunkEffect extends MobEffect {
    public DrunkEffect() {
        super(MobEffectCategory.NEUTRAL, 0xC8902A);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, CasinoCraft.id("drunk_speed"), -0.035, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, CasinoCraft.id("drunk_courage"), 0.5, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity e, int amp) {
        var r = e.getRandom();
        if (amp >= 1 && r.nextFloat() < 0.12f + amp * 0.1f) {
            e.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100 + amp * 40, 0, true, false, false));
        }
        if (amp >= 2 && r.nextFloat() < 0.25f + amp * 0.1f && e.onGround()) {
            double a = r.nextDouble() * Math.PI * 2, f = 0.12 + amp * 0.05;
            e.push(Math.cos(a) * f, 0, Math.sin(a) * f);
            e.hurtMarked = true;
        }
        if (r.nextFloat() < 0.04f + amp * 0.03f) { // hiccup
            level.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5f, 1.6f + r.nextFloat() * 0.3f);
        }
        if (amp >= 4 && r.nextFloat() < 0.08f) {
            e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, true, false, false));
        }
        return true;
    }
}
