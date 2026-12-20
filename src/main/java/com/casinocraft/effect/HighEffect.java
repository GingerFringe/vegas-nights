package com.casinocraft.effect;

import com.casinocraft.CasinoCraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * High, levels I (relaxed) to V (couch-locked): slowly heals you, gives you the munchies and slows you
 * down a little more each level. The client draws the trippy screen effects.
 */
public class HighEffect extends MobEffect {
    public HighEffect() {
        super(MobEffectCategory.NEUTRAL, 0x4CB050);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, CasinoCraft.id("couch_lock"), -0.03, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity e, int amp) {
        if (e instanceof Player p) p.causeFoodExhaustion(0.35f * (amp + 1));
        if (e.getRandom().nextInt(6) <= amp && e.getHealth() < e.getMaxHealth()) e.heal(1.0f);
        if (amp >= 2 && e.getRandom().nextInt(8) == 0) {
            level.sendParticles(ParticleTypes.WHITE_SMOKE, e.getX(), e.getEyeY() + 0.6, e.getZ(), 3, 0.3, 0.1, 0.3, 0.01);
        }
        return true;
    }
}
