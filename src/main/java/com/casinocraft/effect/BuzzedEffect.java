package com.casinocraft.effect;

import com.casinocraft.CasinoCraft;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** A nicotine buzz: a small, short boost to speed and swing speed. */
public class BuzzedEffect extends MobEffect {
    public BuzzedEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x9AD0E8);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, CasinoCraft.id("buzzed_speed"), 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, CasinoCraft.id("buzzed_swing"), 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
