package com.casinocraft.math;

import java.util.random.RandomGenerator;

/**
 * A three-reel, single-line slot machine with weighted virtual reels, like the stepper
 * machines on a casino floor. Symbols: 0 blank, 1 cherry, 2 bar, 3 double bar,
 * 4 triple bar, 5 bell, 6 seven, 7 diamond.
 */
public final class Slots {

    public static final String[] SYMBOLS = {"BLANK", "CHERRY", "BAR", "DOUBLE_BAR", "TRIPLE_BAR", "BELL", "SEVEN", "DIAMOND"};

    public static final class Rules {
        /** weights[reel][symbol] — stops on each virtual reel. */
        public int[][] weights = {
                {26, 6, 12, 8, 5, 4, 2, 1},
                {28, 5, 11, 8, 5, 4, 2, 1},
                {30, 4, 11, 7, 5, 4, 2, 1},
        };
        public double threeDiamonds = 2500;
        public double threeSevens = 300;
        public double threeBells = 80;
        public double threeTripleBars = 100;
        public double threeDoubleBars = 50;
        public double threeBars = 15;
        public double anyThreeBars = 8;
        public double threeCherries = 20;
        public double twoCherries = 10;
        public double oneCherry = 3;
    }

    public static int[] spin(Rules r, RandomGenerator rng) {
        int[] out = new int[3];
        for (int reel = 0; reel < 3; reel++) {
            int total = 0;
            for (int w : r.weights[reel]) total += w;
            int x = rng.nextInt(total);
            int s = 0;
            while (x >= r.weights[reel][s]) { x -= r.weights[reel][s]; s++; }
            out[reel] = s;
        }
        return out;
    }

    /** Multiple of the bet paid (stake included) for a line. */
    public static double pays(Rules r, int[] line) {
        int a = line[0], b = line[1], c = line[2];
        if (a == b && b == c) {
            switch (a) {
                case 7: return r.threeDiamonds;
                case 6: return r.threeSevens;
                case 5: return r.threeBells;
                case 4: return r.threeTripleBars;
                case 3: return r.threeDoubleBars;
                case 2: return r.threeBars;
                case 1: return r.threeCherries;
                default: break;
            }
        }
        if (isBar(a) && isBar(b) && isBar(c)) return r.anyThreeBars;
        // Cherries count from the left reel: one on reel 1, or on reels 1 and 2.
        if (a == 1 && b == 1) return r.twoCherries;
        if (a == 1) return r.oneCherry;
        return 0;
    }

    private static boolean isBar(int s) {
        return s >= 2 && s <= 4;
    }

    public static long returnFor(Rules r, int[] line, long bet) {
        return Payout.times(bet, pays(r, line));
    }

    /** Exact return to player, computed by enumerating every reel stop combination. */
    public static double exactReturn(Rules r) {
        double[] tot = new double[3];
        for (int i = 0; i < 3; i++) for (int w : r.weights[i]) tot[i] += w;
        double ret = 0;
        int n = SYMBOLS.length;
        int[] line = new int[3];
        for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) for (int c = 0; c < n; c++) {
            double p = r.weights[0][a] / tot[0] * r.weights[1][b] / tot[1] * r.weights[2][c] / tot[2];
            line[0] = a; line[1] = b; line[2] = c;
            ret += p * pays(r, line);
        }
        return ret;
    }
}
