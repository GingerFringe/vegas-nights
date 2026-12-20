package com.casinocraft.mixin;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.perm.Protection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** No phantoms swoop in on players out on a casino's or strip's lot, sleepless or not. */
@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;canSeeSky(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean casinocraft$noPhantomsOnTheStrip(ServerLevel level, BlockPos pos) {
        if (CasinoConfig.get().general.noHostileSpawns && Protection.mobFree(level, pos)) return false;
        return level.canSeeSky(pos);
    }
}
