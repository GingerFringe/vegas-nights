package com.casinocraft.math;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Roulette on a single-, double- or triple-zero wheel. Pockets 0..36 are the numbers,
 * 37 is "00" and 38 is "000". A bet covers a set of pockets and pays (36 / k - 1) to 1,
 * the standard payout for covering k numbers.
 */
public final class Roulette {

    public static final class Rules {
        /** 1 = European single zero, 2 = American double zero, 3 = triple zero. */
        public int zeros = 1;
        /** Single-zero only: even-money bets lose half instead of all when the ball lands on 0. */
        public boolean laPartage = false;
    }

    public static final int[] RED = {1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36};

    public static boolean isRed(int n) {
        for (int r : RED) if (r == n) return true;
        return false;
    }

    public static boolean isZero(int n) {
        return n == 0 || n > 36;
    }

    public static String label(int pocket) {
        return switch (pocket) {
            case 37 -> "00";
            case 38 -> "000";
            default -> Integer.toString(pocket);
        };
    }

    public record Bet(String kind, int[] numbers, long amount) {}

    public static int pockets(Rules r) {
        return 36 + Math.max(1, Math.min(3, r.zeros));
    }

    public static int spin(Rules r, RandomGenerator rng) {
        int n = rng.nextInt(pockets(r));
        return n; // 0..36, then 37 (00), 38 (000)
    }

    /** Builds the numbers a named bet covers, or null if the name is unknown. */
    public static int[] numbersFor(String kind, int arg, Rules r) {
        switch (kind) {
            case "straight": {
                if (arg < 0 || arg >= pockets(r)) return null;
                return new int[]{arg};
            }
            case "red": return filter(n -> isRed(n));
            case "black": return filter(n -> !isRed(n));
            case "odd": return filter(n -> n % 2 == 1);
            case "even": return filter(n -> n % 2 == 0);
            case "low": return filter(n -> n <= 18);
            case "high": return filter(n -> n >= 19);
            case "dozen": {
                if (arg < 1 || arg > 3) return null;
                return filter(n -> (n - 1) / 12 == arg - 1);
            }
            case "column": {
                if (arg < 1 || arg > 3) return null;
                return filter(n -> (n - 1) % 3 == arg - 1);
            }
            case "split": {
                // arg = lower number * 100 + higher number; must be adjacent on the layout
                int a = arg / 100, b = arg % 100;
                if (a < 1 || b > 36 || a >= b) return null;
                boolean side = b - a == 1 && (a - 1) / 3 == (b - 1) / 3;
                boolean vert = b - a == 3;
                return side || vert ? new int[]{a, b} : null;
            }
            case "street": {
                if (arg < 1 || arg > 12) return null;
                int s = (arg - 1) * 3 + 1;
                return new int[]{s, s + 1, s + 2};
            }
            case "corner": {
                // arg = top-left number; covers n, n+1, n+3, n+4
                if (arg < 1 || arg > 32 || arg % 3 == 0) return null;
                return new int[]{arg, arg + 1, arg + 3, arg + 4};
            }
            case "sixline": {
                if (arg < 1 || arg > 11) return null;
                int s = (arg - 1) * 3 + 1;
                return new int[]{s, s + 1, s + 2, s + 3, s + 4, s + 5};
            }
            default: return null;
        }
    }

    private interface P { boolean t(int n); }

    private static int[] filter(P p) {
        int c = 0;
        int[] tmp = new int[36];
        for (int n = 1; n <= 36; n++) if (p.t(n)) tmp[c++] = n;
        int[] out = new int[c];
        System.arraycopy(tmp, 0, out, 0, c);
        return out;
    }

    public static boolean evenMoney(Bet b) {
        return b.numbers().length == 18;
    }

    /** Amount returned to the player for one bet (stake included); 0 if lost. */
    public static long returnFor(Bet bet, int pocket, Rules r) {
        for (int n : bet.numbers()) {
            if (n == pocket) {
                int k = bet.numbers().length;
                long win = bet.amount() * (36 / k - 1);
                return bet.amount() + win;
            }
        }
        if (pocket == 0 && r.zeros == 1 && r.laPartage && evenMoney(bet)) {
            return bet.amount() - Payout.commission(bet.amount(), 0.5);
        }
        return 0;
    }

    public static long totalReturn(List<Bet> bets, int pocket, Rules r) {
        long t = 0;
        for (Bet b : bets) t += returnFor(b, pocket, r);
        return t;
    }

    /** European wheel order, used for drawing the wheel. */
    public static final int[] WHEEL_SINGLE = {0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26};
    /** American wheel order (37 = 00). */
    public static final int[] WHEEL_DOUBLE = {0, 28, 9, 26, 30, 11, 7, 20, 32, 17, 5, 22, 34, 15, 3, 24, 36, 13, 1, 37, 27, 10, 25, 29, 12, 8, 19, 31, 18, 6, 21, 33, 16, 4, 23, 35, 14, 2};
}
