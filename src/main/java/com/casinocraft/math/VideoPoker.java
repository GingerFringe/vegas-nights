package com.casinocraft.math;

import java.util.random.RandomGenerator;

/** Jacks or Better draw poker. Pays are per coin; the royal flush pays its bonus only on max coins. */
public final class VideoPoker {

    public static final class Rules {
        public int maxCoins = 5;
        public double royalFlush = 250;
        public double royalFlushMaxCoins = 800;
        public double straightFlush = 50;
        public double fourOfAKind = 25;
        /** 9/6 "full pay" by default. */
        public double fullHouse = 9;
        public double flush = 6;
        public double straight = 4;
        public double threeOfAKind = 3;
        public double twoPair = 2;
        public double jacksOrBetter = 1;
    }

    public final int[] hand = new int[5];
    private final int[] deck = new int[52];
    private int next;

    public void deal(RandomGenerator rng) {
        for (int i = 0; i < 52; i++) deck[i] = i;
        for (int i = 0; i < 10; i++) {
            int j = i + rng.nextInt(52 - i);
            int t = deck[i]; deck[i] = deck[j]; deck[j] = t;
        }
        System.arraycopy(deck, 0, hand, 0, 5);
        next = 5;
    }

    /** Replaces every card not held. holdMask bit i = keep card i. */
    public void draw(int holdMask) {
        for (int i = 0; i < 5; i++) if ((holdMask & (1 << i)) == 0) hand[i] = deck[next++];
    }

    public static double paysPerCoin(Rules r, PokerHands.Five f, int coins) {
        return switch (f) {
            case ROYAL_FLUSH -> coins >= r.maxCoins ? r.royalFlushMaxCoins : r.royalFlush;
            case STRAIGHT_FLUSH -> r.straightFlush;
            case FOUR_OF_A_KIND -> r.fourOfAKind;
            case FULL_HOUSE -> r.fullHouse;
            case FLUSH -> r.flush;
            case STRAIGHT -> r.straight;
            case THREE_OF_A_KIND -> r.threeOfAKind;
            case TWO_PAIR -> r.twoPair;
            case JACKS_OR_BETTER -> r.jacksOrBetter;
            default -> 0;
        };
    }

    /** Total credits returned for the final hand with the given coin size and number of coins. */
    public static long returnFor(Rules r, int[] hand, long coinValue, int coins) {
        PokerHands.Five f = PokerHands.classifyFive(hand);
        return Payout.times(coinValue * coins, paysPerCoin(r, f, coins));
    }

    /**
     * The standard "simple strategy" for 9/6 Jacks or Better, used by the simulator and the
     * optional hint. Returns the hold mask.
     */
    public static int strategyHold(int[] h) {
        int best = 0, bestRank = 99, bestTie = Integer.MAX_VALUE;
        for (int mask = 0; mask < 32; mask++) {
            int[] held = new int[Integer.bitCount(mask)];
            int k = 0;
            for (int i = 0; i < 5; i++) if ((mask & (1 << i)) != 0) held[k++] = h[i];
            int rank = patternRank(held, h);
            if (rank < 0) continue;
            // Prefer keeping more cards (a full house over its trips), then the lowest cards.
            int tie = (5 - held.length) * 1000;
            for (int c : held) tie += Card.rank(c);
            if (rank < bestRank || (rank == bestRank && tie < bestTie)) {
                bestRank = rank;
                best = mask;
                bestTie = tie;
            }
        }
        return best;
    }

    private static int patternRank(int[] held, int[] full) {
        int n = held.length;
        if (n == 5) {
            PokerHands.Five f = PokerHands.classifyFive(held);
            switch (f) {
                case ROYAL_FLUSH, STRAIGHT_FLUSH, FOUR_OF_A_KIND: return 1;
                case FULL_HOUSE, FLUSH, STRAIGHT: return 3;
                default: return -1;
            }
        }
        if (n == 0) return 16;
        boolean suited = sameSuit(held);
        int[] counts = new int[15];
        for (int c : held) counts[Card.rank(c)]++;
        int maxCount = 0, pairs = 0, distinct = 0, highs = 0, lo = 15, hi = 0;
        for (int r = 2; r <= 14; r++) {
            if (counts[r] > 0) { distinct++; lo = Math.min(lo, r); hi = Math.max(hi, r); }
            maxCount = Math.max(maxCount, counts[r]);
            if (counts[r] == 2) pairs++;
            if (r >= 11) highs += counts[r];
        }
        boolean allDistinct = distinct == n;
        if (n == 4) {
            if (maxCount == 4) return 1;
            if (suited && allDistinct && lo >= 10) return 2;
            if (suited && allDistinct && straightPossible(counts)) return 4;
            if (pairs == 2) return 5;
            if (suited) return 8;
            if (allDistinct && hi - lo == 3 && lo >= 2 && hi <= 13) return 10;
            return -1;
        }
        if (n == 3) {
            if (maxCount == 3) return 3;
            if (suited && allDistinct && lo >= 10) return 7;
            if (suited && allDistinct && straightPossible(counts)) return 12;
            return -1;
        }
        if (n == 2) {
            if (pairs == 1) {
                return lo >= 11 ? 6 : 9;
            }
            if (highs == 2) return suited ? 11 : 13;
            if (suited && (counts[10] == 1) && hi >= 11 && hi <= 13) return 14;
            return -1;
        }
        // n == 1
        if (highs == 1) return 15;
        return -1;
    }

    private static boolean sameSuit(int[] cards) {
        for (int c : cards) if (Card.suit(c) != Card.suit(cards[0])) return false;
        return true;
    }

    /** Whether the held ranks fit inside one five-rank straight window (ace high or low). */
    private static boolean straightPossible(int[] counts) {
        for (int low = 1; low <= 10; low++) {
            boolean ok = true;
            for (int r = 2; r <= 14; r++) {
                if (counts[r] == 0) continue;
                int rr = r;
                boolean inWindow = rr >= low && rr <= low + 4;
                if (r == 14 && low == 1) inWindow = true;
                if (!inWindow) { ok = false; break; }
            }
            if (ok) return true;
        }
        return false;
    }
}
