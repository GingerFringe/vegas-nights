package com.casinocraft.mixin;

import com.casinocraft.perm.Protection;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Creepers, TNT and other explosions don't break blocks inside protected casinos and strips. */
@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
    @Shadow @Final private ServerLevel level;

    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"), cancellable = true)
    private void casinocraft$protect(CallbackInfoReturnable<List<BlockPos>> cir) {
        List<BlockPos> list = cir.getReturnValue();
        if (list.isEmpty() || !Protection.enabled()) return;
        List<BlockPos> kept = new ArrayList<>(list.size());
        for (BlockPos pos : list) if (!Protection.isProtected(level, pos)) kept.add(pos);
        if (kept.size() != list.size()) cir.setReturnValue(kept);
    }
}
