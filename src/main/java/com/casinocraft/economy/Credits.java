package com.casinocraft.economy;

import com.casinocraft.CasinoCraft;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.player.Player;

/** Each player's casino credit balance, saved with the player and kept through death. */
public final class Credits {
    private Credits() {}

    public static final AttachmentType<Long> BALANCE = AttachmentRegistry.create(CasinoCraft.id("credits"),
            builder -> builder.persistent(Codec.LONG).initializer(() -> 0L).copyOnDeath());

    public static void init() {
        // class load registers the attachment
    }

    public static long get(Player p) {
        Long v = p.getAttached(BALANCE);
        return v == null ? 0 : v;
    }

    public static void set(Player p, long amount) {
        p.setAttached(BALANCE, Math.max(0, amount));
    }

    public static void add(Player p, long amount) {
        if (amount != 0) set(p, saturatedAdd(get(p), amount));
    }

    private static long saturatedAdd(long a, long b) {
        long r = a + b;
        if (((a ^ r) & (b ^ r)) < 0) return b > 0 ? Long.MAX_VALUE : 0;
        return r;
    }

    /** Takes credits if the player has enough; returns false (and takes nothing) otherwise. */
    public static boolean take(Player p, long amount) {
        if (amount < 0) return false;
        long have = get(p);
        if (have < amount) return false;
        set(p, have - amount);
        return true;
    }
}
