package com.casinocraft.registry;

import com.casinocraft.CasinoCraft;
import com.casinocraft.effect.BuzzedEffect;
import com.casinocraft.effect.DrunkEffect;
import com.casinocraft.effect.HighEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

public final class ModEffects {
    private ModEffects() {}

    public static final Holder<MobEffect> DRUNK = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, CasinoCraft.id("drunk"), new DrunkEffect());
    public static final Holder<MobEffect> HIGH = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, CasinoCraft.id("high"), new HighEffect());
    public static final Holder<MobEffect> BUZZED = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, CasinoCraft.id("buzzed"), new BuzzedEffect());

    public static void init() {}
}
