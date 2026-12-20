package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.PokerHands;
import com.casinocraft.math.ThreeCardPoker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ThreeCardPokerHandler extends GameHandler {
    private enum Phase { BETTING, DECIDE, DONE }

    private static final class Session {
        Phase phase = Phase.BETTING;
        final ThreeCardPoker hand = new ThreeCardPoker();
        long ante, pairPlus, lastReturn, play;
        String result = "";
    }

    private final Map<UUID, Session> sessions = new HashMap<>();

    public ThreeCardPokerHandler() {
        super(GameType.THREE_CARD_POKER);
    }

    private Session session(ServerPlayer p) {
        return sessions.computeIfAbsent(p.getUUID(), u -> new Session());
    }

    static String handName(int score) {
        return switch (PokerHands.categoryThree(score)) {
            case STRAIGHT_FLUSH -> "Straight Flush";
            case THREE_OF_A_KIND -> "Three of a Kind";
            case STRAIGHT -> "Straight";
            case FLUSH -> "Flush";
            case PAIR -> "Pair";
            case HIGH_CARD -> "High Card";
        };
    }

    @Override
    public CompoundTag state(ServerPlayer p) {
        Session s = session(p);
        ThreeCardPoker.Rules r = odds().threeCardPoker;
        CompoundTag t = new CompoundTag();
        t.putString("phase", s.phase.name());
        t.putString("ppTable", "Pair Plus: SF " + fmt(r.pairPlusStraightFlush) + " | Trips " + fmt(r.pairPlusTrips) + " | Straight "
                + fmt(r.pairPlusStraight) + " | Flush " + fmt(r.pairPlusFlush) + " | Pair " + fmt(r.pairPlusPair));
        t.putString("anteTable", "Ante bonus: SF " + fmt(r.anteBonusStraightFlush) + " | Trips " + fmt(r.anteBonusTrips)
                + " | Straight " + fmt(r.anteBonusStraight) + " | Dealer qualifies with Queen high");
        if (s.phase != Phase.BETTING) {
            t.putIntArray("player", s.hand.player);
            t.putString("playerHand", handName(PokerHands.scoreThree(s.hand.player)));
        }
        if (s.phase == Phase.DONE) {
            t.putIntArray("dealer", s.hand.dealer);
            t.putString("dealerHand", handName(PokerHands.scoreThree(s.hand.dealer)));
        }
        t.putLong("ante", s.ante);
        t.putLong("pairPlus", s.pairPlus);
        t.putLong("play", s.play);
        t.putLong("lastReturn", s.lastReturn);
        t.putString("result", s.result);
        return t;
    }

    @Override
    public String action(ServerPlayer p, String action, CompoundTag args) {
        Session s = session(p);
        ThreeCardPoker.Rules r = odds().threeCardPoker;
        switch (action) {
            case "deal" -> {
                if (s.phase == Phase.DECIDE) throw new GameError("Play or fold first");
                long ante = args.getLongOr("ante", 0);
                long pp = args.getLongOr("pairPlus", 0);
                if (ante == 0 && pp == 0) throw new GameError("Place an ante or Pair Plus bet");
                if (ante != 0) checkBet(ante);
                if (pp != 0) checkBet(pp);
                take(p, ante + pp);
                s.ante = ante;
                s.pairPlus = pp;
                s.play = 0;
                s.lastReturn = 0;
                s.hand.deal(ServerGames.RNG);
                if (ante == 0) {
                    // Pair Plus only: settle at once
                    return finish(p, s, r, false);
                }
                s.phase = Phase.DECIDE;
                s.result = "";
                return "Play (bet " + ante + " more) or fold?";
            }
            case "play" -> {
                if (s.phase != Phase.DECIDE) throw new GameError("Deal first");
                take(p, s.ante);
                s.play = s.ante;
                return finish(p, s, r, true);
            }
            case "fold" -> {
                if (s.phase != Phase.DECIDE) throw new GameError("Deal first");
                return finish(p, s, r, false);
            }
            default -> throw new GameError("Unknown action");
        }
    }

    private String finish(ServerPlayer p, Session s, ThreeCardPoker.Rules r, boolean played) {
        int ps = PokerHands.scoreThree(s.hand.player), ds = PokerHands.scoreThree(s.hand.dealer);
        long ret = ThreeCardPoker.pairPlusReturn(r, ps, s.pairPlus);
        String res;
        if (s.ante == 0) {
            res = ret > 0 ? "Pair Plus wins" : "Pair Plus loses";
        } else if (!played) {
            res = "Folded";
        } else {
            ret += ThreeCardPoker.playReturn(r, ps, ds, s.ante);
            if (!ThreeCardPoker.dealerQualifies(ds)) res = "Dealer does not qualify - ante wins";
            else if (ps > ds) res = "You beat the dealer";
            else if (ps == ds) res = "Push";
            else res = "Dealer wins";
        }
        pay(p, ret);
        s.lastReturn = ret;
        s.result = res;
        s.phase = Phase.DONE;
        return res + (ret > 0 ? " - you get back " + ret : "");
    }

    @Override
    public void abandon(ServerPlayer p) {
        Session s = sessions.remove(p.getUUID());
        if (s == null || s.phase != Phase.DECIDE) return;
        ThreeCardPoker.Rules r = odds().threeCardPoker;
        boolean play = ThreeCardPoker.shouldPlay(PokerHands.scoreThree(s.hand.player)) && com.casinocraft.economy.Credits.take(p, s.ante);
        if (play) s.play = s.ante;
        finish(p, s, r, play);
    }
}
