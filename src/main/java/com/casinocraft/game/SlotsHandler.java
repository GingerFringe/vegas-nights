package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.Slots;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SlotsHandler extends GameHandler {
    private record Last(int[] reels, long bet, long win, long n) {}

    private final Map<UUID, Last> last = new HashMap<>();

    public SlotsHandler() {
        super(GameType.SLOTS);
    }

    @Override
    public CompoundTag state(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        Last l = last.get(p.getUUID());
        if (l != null) {
            t.putIntArray("reels", l.reels);
            t.putLong("bet", l.bet);
            t.putLong("win", l.win);
            t.putLong("n", l.n);
        }
        Slots.Rules r = odds().slots;
        ListTag pay = new ListTag();
        addPay(pay, new int[]{7, 7, 7}, r.threeDiamonds);
        addPay(pay, new int[]{6, 6, 6}, r.threeSevens);
        addPay(pay, new int[]{4, 4, 4}, r.threeTripleBars);
        addPay(pay, new int[]{5, 5, 5}, r.threeBells);
        addPay(pay, new int[]{3, 3, 3}, r.threeDoubleBars);
        addPay(pay, new int[]{1, 1, 1}, r.threeCherries);
        addPay(pay, new int[]{2, 2, 2}, r.threeBars);
        addPay(pay, new int[]{-2, -2, -2}, r.anyThreeBars);
        addPay(pay, new int[]{1, 1, -1}, r.twoCherries);
        addPay(pay, new int[]{1, -1, -1}, r.oneCherry);
        t.put("paytable", pay);
        return t;
    }

    private static void addPay(ListTag list, int[] pattern, double pays) {
        CompoundTag c = new CompoundTag();
        c.putIntArray("p", pattern);
        c.putString("x", fmt(pays));
        list.add(c);
    }

    @Override
    public String action(ServerPlayer p, String action, CompoundTag args) {
        if (!action.equals("spin")) throw new GameError("Unknown action");
        long bet = checkBet(args.getLongOr("bet", 0));
        take(p, bet);
        Slots.Rules r = odds().slots;
        int[] reels = Slots.spin(r, ServerGames.RNG);
        long win = Slots.returnFor(r, reels, bet);
        pay(p, win);
        Last prev = last.get(p.getUUID());
        last.put(p.getUUID(), new Last(reels, bet, win, prev == null ? 1 : prev.n + 1));
        return null;
    }

    @Override
    public void abandon(ServerPlayer p) {
        last.remove(p.getUUID());
    }
}
