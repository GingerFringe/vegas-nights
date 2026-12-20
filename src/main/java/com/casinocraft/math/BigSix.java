package com.casinocraft.math;

import java.util.random.RandomGenerator;

/** The Big Six money wheel: 54 segments; a bet on a symbol pays its listed odds. */
public final class BigSix {

    public static final class Rules {
        public String[] symbols = {"1", "2", "5", "10", "20", "JOKER", "LOGO"};
        public int[] segments = {24, 15, 7, 4, 2, 1, 1};
        public double[] pays = {1, 2, 5, 10, 20, 40, 40};
    }

    /** Standard wheel layout order, derived from the segment counts and spread evenly. */
    public static int[] layout(Rules r) {
        int total = 0;
        for (int s : r.segments) total += s;
        int[] out = new int[total];
        double[] next = new double[r.segments.length];
        for (int i = 0; i < next.length; i++) next[i] = r.segments[i] > 0 ? 0.5 / r.segments[i] : Double.MAX_VALUE;
        int[] used = new int[r.segments.length];
        for (int pos = 0; pos < total; pos++) {
            int best = -1;
            for (int i = 0; i < next.length; i++) {
                if (used[i] < r.segments[i] && (best < 0 || next[i] < next[best])) best = i;
            }
            out[pos] = best;
            used[best]++;
            next[best] += 1.0 / r.segments[best];
        }
        return out;
    }

    /** Returns the winning segment index into the layout. */
    public static int spin(int[] layout, RandomGenerator rng) {
        return rng.nextInt(layout.length);
    }

    public static long returnFor(Rules r, int symbol, int winningSymbol, long bet) {
        return symbol == winningSymbol ? bet + Payout.times(bet, r.pays[symbol]) : 0;
    }
}
