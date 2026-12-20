package com.casinocraft.registry;

import com.casinocraft.CasinoCraft;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModComponents {
    private ModComponents() {}

    /** Rounds loaded in a gun's magazine. */
    public static final DataComponentType<Integer> AMMO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CasinoCraft.id("ammo"),
            DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 1000)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static void init() {}
}
