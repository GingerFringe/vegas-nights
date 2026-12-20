package com.casinocraft.effect;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.registry.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** How drinks and smokables stack their effects. */
public final class Intoxication {
    private Intoxication() {}

    private static boolean on() {
        return CasinoConfig.get().general.intoxicationEffects;
    }

    private static int ticks(int base) {
        return (int) Math.max(20, base * CasinoConfig.get().general.intoxicationDuration);
    }

    static final String[] DRUNK_LEVELS = {"tipsy", "buzzed", "drunk", "hammered", "blackout drunk"};
    static final String[] HIGH_LEVELS = {"relaxed", "high", "baked", "stoned", "couch-locked"};

    /** Raises an effect by `levels` up to `max`, and extends it to at least `duration` ticks per level. Returns the new amplifier. */
    private static int stack(LivingEntity e, Holder<MobEffect> effect, int levels, int max, int perLevel) {
        MobEffectInstance cur = e.getEffect(effect);
        int amp = cur == null ? levels - 1 : Math.min(max, cur.getAmplifier() + levels);
        amp = Math.min(max, amp);
        int dur = ticks(perLevel * (amp + 1));
        if (cur != null) dur = Math.max(dur, cur.getDuration());
        e.addEffect(new MobEffectInstance(effect, dur, amp));
        return amp;
    }

    /** Tells the player how they feel when the level goes up (or that it can't go any higher). */
    private static void announce(LivingEntity e, int before, int after, String[] names, ChatFormatting color) {
        if (!(e instanceof Player p)) return;
        String msg = after > before ? "You're " + names[after] + (after == names.length - 1 ? "!" : "")
                : "You can't get any more " + (names == DRUNK_LEVELS ? "drunk" : "high") + " than this";
        p.displayClientMessage(Component.literal(msg).withStyle(color), true);
    }

    private static int level(LivingEntity e, Holder<MobEffect> effect) {
        MobEffectInstance cur = e.getEffect(effect);
        return cur == null ? -1 : cur.getAmplifier();
    }

    /** strength 0 = no alcohol, 1 = beer or wine, 2 = cocktail, 3 = a shot of liquor. Five levels, tipsy to blackout. */
    public static void drink(LivingEntity e, int strength) {
        if (!on() || strength <= 0) return;
        int before = level(e, ModEffects.DRUNK);
        int after = stack(e, ModEffects.DRUNK, strength >= 3 ? 2 : 1, 4, 1800);
        announce(e, before, after, DRUNK_LEVELS, ChatFormatting.GOLD);
    }

    /** potency 1 = a hit, 2 = a strong hit or edible. Five levels, relaxed to couch-locked. A little regeneration and night vision come with it. */
    public static void smoke(LivingEntity e, int potency) {
        if (!on()) return;
        int before = level(e, ModEffects.HIGH);
        int after = stack(e, ModEffects.HIGH, potency, 4, 2400);
        announce(e, before, after, HIGH_LEVELS, ChatFormatting.GREEN);
        int t = ticks(1200 * potency);
        e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, t / 6, 0));
        e.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, t, 0, false, false, true));
    }

    public static void nicotine(LivingEntity e, int seconds) {
        if (!on()) return;
        MobEffectInstance cur = e.getEffect(ModEffects.BUZZED);
        int dur = seconds * 20;
        if (cur != null) dur = Math.min(dur * 3, cur.getDuration() + dur / 2);
        e.addEffect(new MobEffectInstance(ModEffects.BUZZED, dur, 0));
    }

    public static void energy(LivingEntity e) {
        if (!on()) return;
        e.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks(1200), 1));
        e.addEffect(new MobEffectInstance(MobEffects.HASTE, ticks(1200), 0));
        e.removeEffect(ModEffects.DRUNK);
    }
}
