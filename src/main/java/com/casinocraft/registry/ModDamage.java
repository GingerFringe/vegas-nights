package com.casinocraft.registry;

import com.casinocraft.CasinoCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class ModDamage {
    private ModDamage() {}

    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE, CasinoCraft.id("bullet"));

    /** Bullets fired by mobsters, guards and police: armor-piercing, so armor only softens them (see Gangster). */
    public static final ResourceKey<DamageType> NPC_BULLET = ResourceKey.create(Registries.DAMAGE_TYPE, CasinoCraft.id("npc_bullet"));

    public static DamageSource npcBullet(Level level, Entity shooter) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(NPC_BULLET), shooter);
    }

    public static DamageSource bullet(Level level, Entity shooter) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(BULLET), shooter);
    }
}
