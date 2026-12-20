package com.casinocraft.math;

import java.util.random.RandomGenerator;

/** Keno: 20 balls are drawn from 80; the player marks 1-10 spots and is paid by catches. */
public final class Keno {

    public static final class Rules {
        /** pays[spots][catches] = total paid per unit bet (stake included), as on a casino ticket. */
        public double[][] pays = {
                {},
                {0, 3},
                {0, 0, 12},
                {0, 0, 1, 42},
                {0, 0, 1, 4, 110},
                {0, 0, 0, 1, 18, 700},
                {0, 0, 0, 1, 4, 80, 1500},
                {0, 0, 0, 1, 2, 15, 250, 5000},
                {0, 0, 0, 0, 2, 10, 50, 1000, 10000},
                {0, 0, 0, 0, 1, 5, 30, 250, 3000, 20000},
                {2, 0, 0, 0, 0, 2, 18, 120, 1000, 5000, 25000},
        };
    }

    public static final int BALLS = 80;
    public static final int DRAWN = 20;

    public static int[] draw(RandomGenerator rng) {
        int[] all = new int[BALLS];
        for (int i = 0; i < BALLS; i++) all[i] = i + 1;
        for (int i = 0; i < DRAWN; i++) {
            int j = i + rng.nextInt(BALLS - i);
            int t = all[i]; all[i] = all[j]; all[j] = t;
        }
        int[] out = new int[DRAWN];
        System.arraycopy(all, 0, out, 0, DRAWN);
        return out;
    }

    public static int catches(int[] picks, int[] drawn) {
        int c = 0;
        for (int p : picks) for (int d : drawn) if (p == d) { c++; break; }
        return c;
    }

    public static double paysFor(Rules r, int spots, int catches) {
        if (spots < 1 || spots >= r.pays.length) return 0;
        double[] row = r.pays[spots];
        return catches < row.length ? row[catches] : 0;
    }

    public static long returnFor(Rules r, int spots, int catches, long bet) {
        return Payout.times(bet, paysFor(r, spots, catches));
    }

    /** Exact probability of catching c of s spots. */
    public static double probability(int s, int c) {
        return choose(s, c) * choose(BALLS - s, DRAWN - c) / choose(BALLS, DRAWN);
    }

    /** Exact return to player for a ticket with s spots. */
    public static double exactReturn(Rules r, int s) {
        double t = 0;
        for (int c = 0; c <= s; c++) t += probability(s, c) * paysFor(r, s, c);
        return t;
    }

    static double choose(int n, int k) {
        if (k < 0 || k > n) return 0;
        double r = 1;
        for (int i = 1; i <= k; i++) r = r * (n - k + i) / i;
        return r;
    }
}
