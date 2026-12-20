package com.casinocraft.math;

import java.util.Arrays;
import java.util.random.RandomGenerator;

/**
 * A race book: horse racing (and its race-car twin) with fixed odds set before each race, the way
 * a casino race book quotes them. Each runner has a chance to win; the finishing order is drawn
 * with the Harville model (winner by its chance, then the next among those left, and so on), and
 * every price is the fair price minus the takeout, rounded down. Bets: win, place (first or
 * second), show (top three) and exacta (first and second in order).
 */
public final class Racing {
    private Racing() {}

    public static final int MAX_RUNNERS = 7;

    public static final class Rules {
        /** Runners in a race; each race draws a field size in this range. */
        public int minRunners = 5;
        public int maxRunners = 7;
        /** The house's cut of each bet type, as at a real track (about 15-25%). */
        public double takeoutWin = 0.16;
        public double takeoutPlace = 0.16;
        public double takeoutShow = 0.16;
        public double takeoutExacta = 0.20;
        /** How uneven the field is: 0 = every runner equal, higher = clear favourites and long shots. */
        public double spread = 0.65;
        /** The lowest price offered, to 1. A bet that would pay less (a heavy favourite to show) is closed. */
        public double minimumPays = 0.05;
    }

    /** One race: the runners' chances and the prices quoted for them, "to 1". */
    public static final class Card {
        public final double[] p;
        public final double[] win, place, show;
        private final double exTakeout;

        Card(double[] p, Rules r) {
            this.p = p;
            int n = p.length;
            win = new double[n];
            place = new double[n];
            show = new double[n];
            for (int i = 0; i < n; i++) {
                win[i] = price(p[i], r.takeoutWin, r.minimumPays);
                place[i] = price(pTop(p, i, 2), r.takeoutPlace, r.minimumPays);
                show[i] = price(pTop(p, i, 3), r.takeoutShow, r.minimumPays);
            }
            exTakeout = r.takeoutExacta;
        }

        public int runners() {
            return p.length;
        }

        /** What an exacta on first then second pays, to 1. */
        public double exacta(int first, int second) {
            if (first == second || first < 0 || second < 0 || first >= p.length || second >= p.length) return 0;
            return price(pExacta(p, first, second), exTakeout, 0.05);
        }
    }

    /** The quoted price for an outcome with chance q: fair odds after the takeout, rounded down to the usual steps. */
    static double price(double q, double takeout, double minimum) {
        double fair = (1 - takeout) / Math.max(q, 1e-9) - 1;
        double step = fair < 2 ? 0.05 : fair < 10 ? 0.1 : fair < 50 ? 0.5 : 1;
        double v = Math.floor(fair / step + 1e-9) * step;
        v = Math.round(v * 100) / 100.0;
        return v < minimum ? 0 : v; // a price under the minimum isn't offered
    }

    /** Draws a field of runners with uneven chances. */
    public static Card newCard(Rules r, RandomGenerator rng) {
        int lo = Math.max(2, Math.min(MAX_RUNNERS, r.minRunners));
        int hi = Math.max(lo, Math.min(MAX_RUNNERS, r.maxRunners));
        int n = lo + rng.nextInt(hi - lo + 1);
        double[] s = new double[n];
        double sum = 0;
        for (int i = 0; i < n; i++) {
            s[i] = Math.exp(rng.nextGaussian() * r.spread);
            sum += s[i];
        }
        for (int i = 0; i < n; i++) s[i] /= sum;
        return new Card(s, r);
    }

    /** Chance that runner i finishes in the top k (Harville model). */
    static double pTop(double[] p, int i, int k) {
        return topRec(p, i, k, new boolean[p.length], 1.0);
    }

    private static double topRec(double[] p, int i, int k, boolean[] used, double left) {
        if (k == 0) return 0;
        double total = 0;
        // i finishes next
        total += p[i] / left;
        if (k == 1) return total;
        for (int j = 0; j < p.length; j++) {
            if (used[j] || j == i) continue;
            used[j] = true;
            total += p[j] / left * topRec(p, i, k - 1, used, left - p[j]);
            used[j] = false;
        }
        return total;
    }

    /** Chance of first then second (Harville). */
    static double pExacta(double[] p, int first, int second) {
        return p[first] * p[second] / (1 - p[first]);
    }

    /** Runs the race: the finishing order, winner first. */
    public static int[] run(Card c, RandomGenerator rng) {
        int n = c.p.length;
        int[] order = new int[n];
        boolean[] done = new boolean[n];
        double left = 1;
        for (int pos = 0; pos < n; pos++) {
            double x = rng.nextDouble() * left, acc = 0;
            int pick = -1;
            for (int i = 0; i < n; i++) {
                if (done[i]) continue;
                pick = i;
                acc += c.p[i];
                if (x < acc) break;
            }
            order[pos] = pick;
            done[pick] = true;
            left -= c.p[pick];
            if (left < 1e-12) left = 1e-12;
        }
        return order;
    }

    static int placeOf(int[] order, int runner) {
        for (int i = 0; i < order.length; i++) if (order[i] == runner) return i;
        return order.length;
    }

    /** Bet types, in the order the client sends them. */
    public enum Bet { WIN, PLACE, SHOW }

    /** True if the book takes this bet (its price isn't closed). */
    public static boolean offered(Card c, Bet bet, int runner) {
        if (runner < 0 || runner >= c.p.length) return false;
        return switch (bet) {
            case WIN -> c.win[runner] > 0;
            case PLACE -> c.place[runner] > 0;
            case SHOW -> c.show[runner] > 0;
        };
    }

    /** What a bet returns, stake included, for a finished race. */
    public static long returnFor(Card c, Bet bet, int runner, int[] order, long amount) {
        if (amount <= 0 || runner < 0 || runner >= c.p.length) return 0;
        int at = placeOf(order, runner);
        return switch (bet) {
            case WIN -> at == 0 ? amount + Payout.times(amount, c.win[runner]) : 0;
            case PLACE -> at <= 1 ? amount + Payout.times(amount, c.place[runner]) : 0;
            case SHOW -> at <= 2 ? amount + Payout.times(amount, c.show[runner]) : 0;
        };
    }

    public static long exactaReturn(Card c, int first, int second, int[] order, long amount) {
        if (amount <= 0 || order.length < 2 || order[0] != first || order[1] != second) return 0;
        return amount + Payout.times(amount, c.exacta(first, second));
    }

    /** The exact expected return of a bet on a card (for the house-edge check). */
    public static double exactReturn(Card c, Bet bet, int runner) {
        return switch (bet) {
            case WIN -> c.p[runner] * (1 + c.win[runner]);
            case PLACE -> pTop(c.p, runner, 2) * (1 + c.place[runner]);
            case SHOW -> pTop(c.p, runner, 3) * (1 + c.show[runner]);
        };
    }

    public static double exactExactaReturn(Card c, int first, int second) {
        return pExacta(c.p, first, second) * (1 + c.exacta(first, second));
    }

    /** Finishing times for the animation: the winner at 1.0, the rest a little behind in order. */
    public static double[] finishTimes(int[] order, RandomGenerator rng) {
        double[] t = new double[order.length];
        double at = 1.0;
        for (int pos = 0; pos < order.length; pos++) {
            t[order[pos]] = at;
            at += 0.008 + rng.nextDouble() * 0.03;
        }
        return t;
    }

    /** Formats a "to 1" price the way a tote board shows it: 5/2, 3/1, 7/5 when exact, else decimal. */
    public static String odds(double toOne) {
        for (int den : new int[]{1, 2, 5, 10, 20}) {
            double num = toOne * den;
            if (Math.abs(num - Math.round(num)) < 1e-6) return Math.round(num) + "/" + den;
        }
        return String.format("%.2f", toOne) + "/1";
    }

    static String debug(Card c) {
        return Arrays.toString(c.p);
    }
}
