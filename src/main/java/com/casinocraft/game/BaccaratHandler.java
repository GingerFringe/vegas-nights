package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.Baccarat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Baccarat: one shoe per table, and everyone bets on the same coup. */
public final class BaccaratHandler extends RoundTable<long[], BaccaratHandler.Shoe> {
    static final String[] KEYS = {"player", "banker", "tie", "ppair", "bpair"};

    static final class Shoe extends RoundTable.TableState<long[]> {
        Baccarat game;
        Baccarat.Round round;
        final StringBuilder road = new StringBuilder();
    }

    public BaccaratHandler() {
        super(GameType.BACCARAT);
    }

    @Override
    protected Shoe newTable() {
        return new Shoe();
    }

    @Override
    protected String playAction() {
        return "deal";
    }

    @Override
    protected String startsIn() {
        return "Deals in";
    }

    @Override
    public CompoundTag state(ServerPlayer p, Table t) {
        Shoe s = table(t);
        Baccarat.Rules r = odds().baccarat;
        CompoundTag tag = base(p, t);
        tag.putString("rules", "Player 1:1 | Banker 1:1 less " + fmt(r.bankerCommission * 100) + "% | Tie " + fmt(r.tiePays)
                + ":1 | Pairs " + fmt(r.pairPays) + ":1");
        tag.putString("tiePays", fmt(r.tiePays));
        tag.putString("pairPays", fmt(r.pairPays));
        if (s.round != null) {
            tag.putIntArray("player", ints(s.round.player));
            tag.putIntArray("banker", ints(s.round.banker));
            tag.putInt("playerTotal", s.round.playerTotal());
            tag.putInt("bankerTotal", s.round.bankerTotal());
        }
        tag.putString("road", s.road.toString());
        long[] others = new long[KEYS.length];
        s.pending.forEach((id, pend) -> {
            if (id.equals(p.getUUID())) return;
            for (int i = 0; i < KEYS.length; i++) others[i] += pend.bets()[i];
        });
        tag.putLongArray("otherBets", others);
        Pending<long[]> mine = s.pending.get(p.getUUID());
        if (mine != null) tag.putLongArray("myBets", mine.bets());
        return tag;
    }

    @Override
    protected Pending<long[]> parse(ServerPlayer p, CompoundTag args) {
        long[] amt = new long[KEYS.length];
        long total = 0;
        for (int i = 0; i < KEYS.length; i++) {
            long a = args.getLongOr(KEYS[i], 0);
            if (a != 0) checkBet(a);
            amt[i] = a;
            total += a;
        }
        if (total <= 0) throw new GameError("Place a bet first");
        return new Pending<>(amt, total);
    }

    @Override
    protected void play(Shoe s) {
        if (s.game == null || s.game.rules() == null || !CasinoGson.same(s.game.rules(), odds().baccarat)) {
            s.game = new Baccarat(CasinoGson.copy(odds().baccarat, Baccarat.Rules.class), ServerGames.RNG);
        }
        s.round = s.game.play();
        int pt = s.round.playerTotal(), bt = s.round.bankerTotal();
        s.road.append(pt > bt ? 'P' : bt > pt ? 'B' : 'T');
        if (s.road.length() > 36) s.road.deleteCharAt(0);
    }

    @Override
    protected long payout(Shoe s, long[] amt) {
        Baccarat g = s.game;
        Baccarat.Round rd = s.round;
        return g.returnPlayer(rd, amt[0]) + g.returnBanker(rd, amt[1]) + g.returnTie(rd, amt[2])
                + g.returnPlayerPair(rd, amt[3]) + g.returnBankerPair(rd, amt[4]);
    }

    @Override
    protected String result(Shoe s, long ret) {
        int pt = s.round.playerTotal(), bt = s.round.bankerTotal();
        String winner = pt > bt ? "Player wins " + pt + " over " + bt : bt > pt ? "Banker wins " + bt + " over " + pt : "Tie at " + pt;
        return winner + (ret > 0 ? " - you get back " + ret : "");
    }
}
