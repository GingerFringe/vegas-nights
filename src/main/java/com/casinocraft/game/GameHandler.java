package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Credits;
import com.casinocraft.math.OddsConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Server-side logic for one casino screen. All money moves through here. */
public abstract class GameHandler {
    public final GameType type;

    protected GameHandler(GameType type) {
        this.type = type;
    }

    /** The full state the client needs to draw the screen (games every player plays alone). */
    public CompoundTag state(ServerPlayer p) {
        throw new UnsupportedOperationException(type + " is played at a shared table");
    }

    /** Performs an action and returns a message for the player (or null). Throw GameError to reject. */
    public String action(ServerPlayer p, String action, CompoundTag args) {
        throw new UnsupportedOperationException(type + " is played at a shared table");
    }

    /** True when everyone at the same block plays one round together. */
    public boolean shared() {
        return false;
    }

    /** The state for a player at a particular table. Games played alone ignore the table. */
    public CompoundTag state(ServerPlayer p, Table t) {
        return state(p);
    }

    /** An action at a particular table. Games played alone ignore the table. */
    public String action(ServerPlayer p, Table t, String action, CompoundTag args) {
        return action(p, action, args);
    }

    /** What the others at a shared table see about this player: their bet, whether they are ready, etc. */
    public CompoundTag seatInfo(java.util.UUID player, Table t) {
        return new CompoundTag();
    }

    /** Called every server tick, for countdowns and turn timers at shared tables. */
    public void tick(net.minecraft.server.MinecraftServer server) {}

    /** Called when the player leaves the game (disconnects or the server stops) mid-round. */
    public void abandon(ServerPlayer p) {}

    protected static OddsConfig odds() {
        return CasinoConfig.get().odds;
    }

    /** True while handling an action at a table in a high-limit room (the server is single-threaded). */
    static boolean highLimit;

    public static long minBet() {
        return highLimit ? odds().highLimitMinBet : odds().minBet;
    }

    public static long maxBet() {
        return highLimit ? odds().highLimitMaxBet : odds().maxBet;
    }

    /** Validates a single bet against the table limits. */
    protected static long checkBet(long amount) {
        if (amount < minBet()) throw new GameError("Minimum bet here is " + String.format("%,d", minBet()));
        if (amount > maxBet()) throw new GameError("Maximum bet here is " + String.format("%,d", maxBet()));
        return amount;
    }

    /** Takes credits or rejects the action. */
    protected static void take(ServerPlayer p, long amount) {
        if (!Credits.take(p, amount)) throw new GameError("Not enough credits - visit the cashier");
    }

    protected static void pay(ServerPlayer p, long amount) {
        Credits.add(p, amount);
    }

    protected static ListTag strings(List<String> list) {
        ListTag t = new ListTag();
        for (String s : list) t.add(StringTag.valueOf(s));
        return t;
    }

    protected static int[] ints(List<Integer> list) {
        int[] a = new int[list.size()];
        for (int i = 0; i < a.length; i++) a[i] = list.get(i);
        return a;
    }

    protected static long[] scaled(double[] values) {
        long[] a = new long[values.length];
        for (int i = 0; i < a.length; i++) a[i] = Math.round(values[i] * 100);
        return a;
    }

    protected static String fmt(double pays) {
        if (pays == Math.floor(pays)) return Long.toString((long) pays);
        return String.format("%.2f", pays).replaceAll("0+$", "");
    }
}
