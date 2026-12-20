package com.casinocraft.mixin;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.perm.Protection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hostile mobs don't spawn naturally on a casino's or strip's lot (or just around it), however dark a corner is. */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @Inject(method = "isValidPositionForMob", at = @At("HEAD"), cancellable = true)
    private static void casinocraft$noMonstersInside(ServerLevel level, Mob mob, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (mob instanceof Enemy && CasinoConfig.get().general.noHostileSpawns && Protection.mobFree(level, mob.blockPosition())) {
            cir.setReturnValue(false);
        }
    }
}
