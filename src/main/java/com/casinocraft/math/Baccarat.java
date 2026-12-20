package com.casinocraft.math;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Punto banco with the standard drawing tableau. */
public final class Baccarat {

    public static final class Rules {
        public int decks = 8;
        public double bankerCommission = 0.05;
        public double tiePays = 8;
        public double pairPays = 11;
        public double penetration = 0.8;
    }

    public static final class Round {
        public final List<Integer> player = new ArrayList<>();
        public final List<Integer> banker = new ArrayList<>();
        public int playerTotal() { return total(player); }
        public int bankerTotal() { return total(banker); }
        public boolean playerPair() { return Card.rank(player.get(0)) == Card.rank(player.get(1)); }
        public boolean bankerPair() { return Card.rank(banker.get(0)) == Card.rank(banker.get(1)); }
    }

    private final Rules rules;
    private final Shoe shoe;

    public Baccarat(Rules rules, RandomGenerator rng) {
        this.rules = rules;
        this.shoe = new Shoe(rules.decks, rules.penetration, rng);
    }

    public Rules rules() {
        return rules;
    }

    public static int total(List<Integer> cards) {
        int t = 0;
        for (int c : cards) t += Card.pipValue(c);
        return t % 10;
    }

    public Round play() {
        shoe.prepareRound();
        Round r = new Round();
        r.player.add(shoe.draw());
        r.banker.add(shoe.draw());
        r.player.add(shoe.draw());
        r.banker.add(shoe.draw());
        int p = r.playerTotal(), b = r.bankerTotal();
        if (p >= 8 || b >= 8) return r;
        int p3 = -1;
        if (p <= 5) {
            int c = shoe.draw();
            r.player.add(c);
            p3 = Card.pipValue(c) % 10;
        }
        boolean bankerDraws;
        if (p3 < 0) {
            bankerDraws = b <= 5;
        } else {
            bankerDraws = switch (b) {
                case 0, 1, 2 -> true;
                case 3 -> p3 != 8;
                case 4 -> p3 >= 2 && p3 <= 7;
                case 5 -> p3 >= 4 && p3 <= 7;
                case 6 -> p3 == 6 || p3 == 7;
                default -> false;
            };
        }
        if (bankerDraws) r.banker.add(shoe.draw());
        return r;
    }

    /** Return (stake included) for each bet type. */
    public long returnPlayer(Round r, long bet) {
        int p = r.playerTotal(), b = r.bankerTotal();
        if (p > b) return bet * 2;
        if (p == b) return bet;
        return 0;
    }

    public long returnBanker(Round r, long bet) {
        int p = r.playerTotal(), b = r.bankerTotal();
        if (b > p) return bet * 2 - Payout.commission(bet, rules.bankerCommission);
        if (p == b) return bet;
        return 0;
    }

    public long returnTie(Round r, long bet) {
        return r.playerTotal() == r.bankerTotal() ? bet + Payout.times(bet, rules.tiePays) : 0;
    }

    public long returnPlayerPair(Round r, long bet) {
        return r.playerPair() ? bet + Payout.times(bet, rules.pairPays) : 0;
    }

    public long returnBankerPair(Round r, long bet) {
        return r.bankerPair() ? bet + Payout.times(bet, rules.pairPays) : 0;
    }
}
