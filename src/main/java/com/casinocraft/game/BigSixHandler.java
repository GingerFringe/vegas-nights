package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.BigSix;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The Big Six wheel: everyone at the wheel bets on the same spin. */
public final class BigSixHandler extends RoundTable<long[], BigSixHandler.Wheel> {
    static final class Wheel extends RoundTable.TableState<long[]> {
        int result = -1;
        int symbol = -1;
    }

    private final Map<UUID, long[]> lastBets = new HashMap<>();

    public BigSixHandler() {
        super(GameType.BIG_SIX);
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
        BigSix.Rules r = odds().bigSix;
        CompoundTag tag = base(p, t);
        tag.put("symbols", strings(Arrays.asList(r.symbols)));
        tag.putLongArray("pays", scaled(r.pays));
        tag.putIntArray("layout", BigSix.layout(r));
        tag.putInt("result", w.result);
        tag.putLongArray("lastBets", lastBets.getOrDefault(p.getUUID(), new long[0]));
        long[] others = new long[r.symbols.length];
        w.pending.forEach((id, pend) -> {
            if (id.equals(p.getUUID())) return;
            for (int i = 0; i < Math.min(others.length, pend.bets().length); i++) others[i] += pend.bets()[i];
        });
        tag.putLongArray("otherBets", others);
        Pending<long[]> mine = w.pending.get(p.getUUID());
        if (mine != null) tag.putLongArray("myBets", mine.bets());
        return tag;
    }

    @Override
    protected Pending<long[]> parse(ServerPlayer p, CompoundTag args) {
        BigSix.Rules r = odds().bigSix;
        long[] bets = args.getLongArray("bets").orElse(new long[0]);
        if (bets.length != r.symbols.length) throw new GameError("Place a bet first");
        long total = 0;
        for (long b : bets) {
            if (b != 0) checkBet(b);
            total += b;
        }
        if (total <= 0) throw new GameError("Place a bet first");
        return new Pending<>(bets.clone(), total);
    }

    @Override
    protected void remember(ServerPlayer p, long[] bets) {
        lastBets.put(p.getUUID(), bets);
    }

    @Override
    protected void play(Wheel w) {
        int[] layout = BigSix.layout(odds().bigSix);
        w.result = BigSix.spin(layout, ServerGames.RNG);
        w.symbol = layout[w.result];
    }

    @Override
    protected long payout(Wheel w, long[] bets) {
        BigSix.Rules r = odds().bigSix;
        long ret = 0;
        for (int i = 0; i < bets.length && i < r.symbols.length; i++) ret += BigSix.returnFor(r, i, w.symbol, bets[i]);
        return ret;
    }

    @Override
    protected String result(Wheel w, long ret) {
        BigSix.Rules r = odds().bigSix;
        String sym = w.symbol >= 0 && w.symbol < r.symbols.length ? r.symbols[w.symbol] : "?";
        return sym + (ret > 0 ? " - you win " + ret : "");
    }
}
