package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.PokerHands;
import com.casinocraft.math.VideoPoker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class VideoPokerHandler extends GameHandler {
    private enum Phase { BETTING, DRAW, DONE }

    private static final class Session {
        Phase phase = Phase.BETTING;
        final VideoPoker vp = new VideoPoker();
        long coin = 1;
        int coins = 5;
        long lastReturn;
        String result = "";
    }

    private final Map<UUID, Session> sessions = new HashMap<>();

    public VideoPokerHandler() {
        super(GameType.VIDEO_POKER);
    }

    private Session session(ServerPlayer p) {
        return sessions.computeIfAbsent(p.getUUID(), u -> new Session());
    }

    static String name(PokerHands.Five f) {
        return switch (f) {
            case ROYAL_FLUSH -> "Royal Flush";
            case STRAIGHT_FLUSH -> "Straight Flush";
            case FOUR_OF_A_KIND -> "Four of a Kind";
            case FULL_HOUSE -> "Full House";
            case FLUSH -> "Flush";
            case STRAIGHT -> "Straight";
            case THREE_OF_A_KIND -> "Three of a Kind";
            case TWO_PAIR -> "Two Pair";
            case JACKS_OR_BETTER -> "Jacks or Better";
            default -> "";
        };
    }

    @Override
    public CompoundTag state(ServerPlayer p) {
        Session s = session(p);
        VideoPoker.Rules r = odds().videoPoker;
        CompoundTag t = new CompoundTag();
        t.putString("phase", s.phase.name());
        if (s.phase != Phase.BETTING) t.putIntArray("hand", s.vp.hand);
        t.putLong("coin", s.coin);
        t.putInt("coins", s.coins);
        t.putInt("maxCoins", r.maxCoins);
        t.putLong("lastReturn", s.lastReturn);
        t.putString("result", s.result);
        if (s.phase == Phase.DRAW) t.putInt("hint", VideoPoker.strategyHold(s.vp.hand));
        ListTag pay = new ListTag();
        for (PokerHands.Five f : PokerHands.Five.values()) {
            if (f == PokerHands.Five.LOW_PAIR || f == PokerHands.Five.NOTHING) continue;
            CompoundTag c = new CompoundTag();
            c.putString("name", name(f));
            long[] row = new long[r.maxCoins];
            for (int k = 1; k <= r.maxCoins; k++) row[k - 1] = Math.round(VideoPoker.paysPerCoin(r, f, k) * k * 100);
            c.putLongArray("pays", row);
            pay.add(c);
        }
        t.put("paytable", pay);
        return t;
    }

    @Override
    public String action(ServerPlayer p, String action, CompoundTag args) {
        Session s = session(p);
        VideoPoker.Rules r = odds().videoPoker;
        switch (action) {
            case "deal" -> {
                if (s.phase == Phase.DRAW) throw new GameError("Draw first");
                long coin = Math.max(1, args.getLongOr("coin", 1));
                int coins = Math.max(1, Math.min(r.maxCoins, args.getIntOr("coins", r.maxCoins)));
                checkBet(coin * coins);
                take(p, coin * coins);
                s.coin = coin;
                s.coins = coins;
                s.vp.deal(ServerGames.RNG);
                s.phase = Phase.DRAW;
                s.lastReturn = 0;
                PokerHands.Five f = PokerHands.classifyFive(s.vp.hand);
                s.result = name(f);
                return "Click cards to hold, then draw";
            }
            case "draw" -> {
                if (s.phase != Phase.DRAW) throw new GameError("Deal first");
                return draw(p, s, r, args.getIntOr("hold", 0) & 31);
            }
            default -> throw new GameError("Unknown action");
        }
    }

    private String draw(ServerPlayer p, Session s, VideoPoker.Rules r, int hold) {
        s.vp.draw(hold);
        long ret = VideoPoker.returnFor(r, s.vp.hand, s.coin, s.coins);
        pay(p, ret);
        s.lastReturn = ret;
        s.result = name(PokerHands.classifyFive(s.vp.hand));
        s.phase = Phase.DONE;
        return ret > 0 ? s.result + "! Win " + ret : "No win";
    }

    @Override
    public void abandon(ServerPlayer p) {
        Session s = sessions.remove(p.getUUID());
        if (s != null && s.phase == Phase.DRAW) draw(p, s, odds().videoPoker, VideoPoker.strategyHold(s.vp.hand));
    }
}
