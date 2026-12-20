package com.casinocraft.math;

import java.util.random.RandomGenerator;

/** Three card poker: ante/play against the dealer plus the independent Pair Plus bet. */
public final class ThreeCardPoker {

    public static final class Rules {
        /** Ante bonus paid on the ante regardless of the dealer's hand: straight flush, trips, straight. */
        public double anteBonusStraightFlush = 5;
        public double anteBonusTrips = 4;
        public double anteBonusStraight = 1;
        /** Pair Plus pays: straight flush, trips, straight, flush, pair. */
        public double pairPlusStraightFlush = 40;
        public double pairPlusTrips = 30;
        public double pairPlusStraight = 6;
        public double pairPlusFlush = 4;
        public double pairPlusPair = 1;
    }

    public static final int QUEEN_HIGH = 12 * 225; // minimum qualifying high-card score base

    public final int[] player = new int[3];
    public final int[] dealer = new int[3];

    public void deal(RandomGenerator rng) {
        int[] deck = new int[52];
        for (int i = 0; i < 52; i++) deck[i] = i;
        for (int i = 0; i < 6; i++) {
            int j = i + rng.nextInt(52 - i);
            int t = deck[i]; deck[i] = deck[j]; deck[j] = t;
        }
        System.arraycopy(deck, 0, player, 0, 3);
        System.arraycopy(deck, 3, dealer, 0, 3);
    }

    public static boolean dealerQualifies(int score) {
        if (score >= 1_000_000) return true;
        // high card: highest card must be a queen or better
        return score / 225 >= 12;
    }

    /** The optimal ante strategy: play with Q-6-4 or better. */
    public static boolean shouldPlay(int score) {
        if (score >= 1_000_000) return true;
        int hi = score / 225, mid = (score / 15) % 15, lo = score % 15;
        if (hi != 12) return hi > 12;
        if (mid != 6) return mid > 6;
        return lo >= 4;
    }

    public static long anteBonus(Rules r, int score, long ante) {
        return switch (PokerHands.categoryThree(score)) {
            case STRAIGHT_FLUSH -> Payout.times(ante, r.anteBonusStraightFlush);
            case THREE_OF_A_KIND -> Payout.times(ante, r.anteBonusTrips);
            case STRAIGHT -> Payout.times(ante, r.anteBonusStraight);
            default -> 0;
        };
    }

    public static long pairPlusReturn(Rules r, int score, long bet) {
        double m = switch (PokerHands.categoryThree(score)) {
            case STRAIGHT_FLUSH -> r.pairPlusStraightFlush;
            case THREE_OF_A_KIND -> r.pairPlusTrips;
            case STRAIGHT -> r.pairPlusStraight;
            case FLUSH -> r.pairPlusFlush;
            case PAIR -> r.pairPlusPair;
            default -> -1;
        };
        return m < 0 ? 0 : bet + Payout.times(bet, m);
    }

    /** Return (stakes included) of the ante and play bets when the player plays. */
    public static long playReturn(Rules r, int playerScore, int dealerScore, long ante) {
        long play = ante;
        long bonus = anteBonus(r, playerScore, ante);
        if (!dealerQualifies(dealerScore)) return ante * 2 + play + bonus;
        if (playerScore > dealerScore) return ante * 2 + play * 2 + bonus;
        if (playerScore == dealerScore) return ante + play + bonus;
        return bonus;
    }
}
