package com.casinocraft.client;

import com.casinocraft.registry.ModEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;

/**
 * What being drunk or high looks like from the inside. Levels run 1 to 5; every effect grows with the level.
 * <ul>
 * <li>Drunk: the world rolls and sways, your aim drifts, the edges glow amber and close in, and at the
 * top level the screen keeps fading to black.</li>
 * <li>High: the view breathes in and out, colors slowly cycle, a rainbow haze rings the screen and
 * little lights float around you.</li>
 * </ul>
 * Levels are eased in and out so nothing snaps when an effect starts, stacks or ends.
 */
public final class IntoxicationFx {
    private IntoxicationFx() {}

    private static float drunk, high, drunkO, highO;
    private static final RandomSource RANDOM = RandomSource.create();

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick(mc));
    }

    /** Effect level 0..5, faded out over the last 5 seconds. */
    private static float target(LocalPlayer p, boolean isDrunk) {
        MobEffectInstance e = p.getEffect(isDrunk ? ModEffects.DRUNK : ModEffects.HIGH);
        if (e == null) return 0;
        float fade = e.isInfiniteDuration() ? 1f : Mth.clamp(e.getDuration() / 100f, 0f, 1f);
        return (e.getAmplifier() + 1) * fade;
    }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        drunkO = drunk;
        highO = high;
        if (p == null) {
            drunk = high = 0;
            return;
        }
        drunk += (target(p, true) - drunk) * 0.03f;
        high += (target(p, false) - high) * 0.03f;
        if (drunk < 0.01f) drunk = 0;
        if (high < 0.01f) high = 0;
        if (mc.isPaused()) return;
        float t = p.tickCount;
        // Drunk: your aim wanders on its own
        if (drunk > 0.5f) {
            float d = drunk - 0.5f;
            float dy = (Mth.sin(t * 0.031f) * 0.10f + Mth.sin(t * 0.083f + 1.7f) * 0.05f) * d;
            float dx = Mth.sin(t * 0.047f + 0.6f) * 0.04f * d;
            p.setYRot(p.getYRot() + dy);
            p.setXRot(Mth.clamp(p.getXRot() + dx, -90f, 90f));
        }
        // High: smoke wisps and drifting lights around you
        if (high > 0.3f && mc.level != null) {
            Vec3 eye = p.getEyePosition();
            Vec3 look = p.getLookAngle();
            if (RANDOM.nextFloat() < 0.04f * high) {
                Vec3 at = eye.add(look.scale(1.2)).add(RANDOM.nextGaussian() * 0.4, -0.3, RANDOM.nextGaussian() * 0.4);
                mc.level.addParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 0, 0.01, 0);
            }
            if (high > 2.5f && RANDOM.nextFloat() < 0.12f * (high - 2f)) {
                Vec3 at = eye.add(look.scale(2 + RANDOM.nextFloat() * 4)).add(RANDOM.nextGaussian() * 2, RANDOM.nextGaussian(), RANDOM.nextGaussian() * 2);
                mc.level.addParticle(ParticleTypes.GLOW, at.x, at.y, at.z, RANDOM.nextGaussian() * 0.02, 0.01, RANDOM.nextGaussian() * 0.02);
            }
        }
    }

    public static float drunk(float partial) {
        return Mth.lerp(partial, drunkO, drunk);
    }

    public static float high(float partial) {
        return Mth.lerp(partial, highO, high);
    }

    private static float time(float partial) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 0 : mc.player.tickCount + partial;
    }

    /** Rolls and sways the camera (called from the camera bob, so it also moves the hand). */
    public static void view(PoseStack pose, float partial) {
        float d = drunk(partial), h = high(partial);
        if (d <= 0 && h <= 0) return;
        float t = time(partial);
        float roll = 0, pitch = 0, yaw = 0;
        if (d > 0) {
            roll += (Mth.sin(t * 0.045f) * 2.2f + Mth.sin(t * 0.11f + 1.3f) * 0.8f) * d;
            pitch += Mth.sin(t * 0.07f + 0.4f) * 0.7f * d;
            yaw += Mth.cos(t * 0.038f) * 1.1f * d;
            if (d > 3) roll += Mth.sin(t * 0.21f) * 1.5f * (d - 3); // the room really spins now
        }
        if (h > 0) {
            roll += Mth.sin(t * 0.018f) * 1.2f * h;
            pitch += Mth.sin(t * 0.026f + 2f) * 0.5f * h;
            pose.translate(0, Mth.sin(t * 0.05f) * 0.015f * h, 0);
        }
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    /** Multiplies the field of view: high breathes in and out, drunk wobbles. */
    public static float fov(float partial) {
        float d = drunk(partial), h = high(partial);
        if (d <= 0 && h <= 0) return 1f;
        float t = time(partial);
        return 1f + Mth.sin(t * 0.04f) * 0.045f * h + Mth.sin(t * 0.09f + 0.8f) * 0.018f * d;
    }
}
