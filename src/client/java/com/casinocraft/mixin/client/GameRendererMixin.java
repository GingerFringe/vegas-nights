package com.casinocraft.mixin.client;

import com.casinocraft.client.IntoxicationFx;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hooks the drunk and high camera effects into the view bob and the field of view. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "bobHurt", at = @At("TAIL"))
    private void casinocraft$sway(PoseStack pose, float partial, CallbackInfo ci) {
        IntoxicationFx.view(pose, partial);
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void casinocraft$fov(Camera camera, float partial, boolean world, CallbackInfoReturnable<Float> cir) {
        float k = IntoxicationFx.fov(partial);
        if (k != 1f) cir.setReturnValue(cir.getReturnValue() * k);
    }
}
