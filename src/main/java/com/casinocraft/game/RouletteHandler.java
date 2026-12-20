package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.Roulette;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Roulette: everyone at the wheel bets on the same spin. */
public final class RouletteHandler extends RoundTable<RouletteHandler.Bets, RouletteHandler.Wheel> {
    record Bets(List<Roulette.Bet> bets, ListTag clean) {}

    static final class Wheel extends RoundTable.TableState<Bets> {
        final List<Integer> history = new ArrayList<>();
        int result = -1;
    }

    private final Map<UUID, ListTag> lastBets = new HashMap<>();

    public RouletteHandler() {
        super(GameType.ROULETTE);
    }

    @Override
    protected Wheel newTable() {
        return new Wheel();
    }

    @Override
    protected String playAction() {
        return "spin";
    }

    @Override
    public CompoundTag state(ServerPlayer p, Table t) {
        Wheel w = table(t);
        Roulette.Rules r = odds().roulette;
        CompoundTag tag = base(p, t);
        tag.putInt("zeros", r.zeros);
        tag.putBoolean("laPartage", r.laPartage);
        tag.putInt("result", w.result);
        tag.putIntArray("history", ints(w.history));
        tag.put("lastBets", lastBets.getOrDefault(p.getUUID(), new ListTag()).copy());
        // Everyone's chips on the layout, so you can see what the others are betting
        ListTag others = new ListTag();
        w.pending.forEach((id, pend) -> {
            if (id.equals(p.getUUID())) return;
            for (int i = 0; i < pend.bets().clean().size(); i++) others.add(pend.bets().clean().getCompoundOrEmpty(i).copy());
        });
        tag.put("otherBets", others);
        Pending<Bets> mine = w.pending.get(p.getUUID());
        if (mine != null) tag.put("myBets", mine.bets().clean().copy());
        return tag;
    }

    @Override
    protected Pending<Bets> parse(ServerPlayer p, CompoundTag args) {
        Roulette.Rules r = odds().roulette;
        ListTag list = args.getListOrEmpty("bets");
        if (list.isEmpty()) throw new GameError("Place your chips first");
        if (list.size() > 60) throw new GameError("Too many bets");
        List<Roulette.Bet> bets = new ArrayList<>();
        long total = 0;
        ListTag clean = new ListTag();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag b = list.getCompoundOrEmpty(i);
            String kind = b.getStringOr("k", "");
            int arg = b.getIntOr("a", 0);
            long amt = checkBet(b.getLongOr("m", 0));
            int[] nums = Roulette.numbersFor(kind, arg, r);
            if (nums == null) throw new GameError("Invalid bet");
            bets.add(new Roulette.Bet(kind, nums, amt));
            CompoundTag c = new CompoundTag();
            c.putString("k", kind);
            c.putInt("a", arg);
            c.putLong("m", amt);
            clean.add(c);
            total += amt;
        }
        return new Pending<>(new Bets(bets, clean), total);
    }

    @Override
    protected void remember(ServerPlayer p, Bets bets) {
        lastBets.put(p.getUUID(), bets.clean());
    }

    @Override
    protected void play(Wheel w) {
        w.result = Roulette.spin(odds().roulette, ServerGames.RNG);
        w.history.add(0, w.result);
        while (w.history.size() > 14) w.history.remove(w.history.size() - 1);
    }

    @Override
    protected long payout(Wheel w, Bets bets) {
        return Roulette.totalReturn(bets.bets(), w.result, odds().roulette);
    }

    @Override
    protected String result(Wheel w, long ret) {
        int pocket = w.result;
        String color = Roulette.isZero(pocket) ? "green" : Roulette.isRed(pocket) ? "red" : "black";
        return Roulette.label(pocket) + " " + color + (ret > 0 ? " - you win " + ret : "");
    }
}
