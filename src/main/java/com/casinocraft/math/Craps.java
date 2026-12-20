package com.casinocraft.math;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * A craps table for one player, covering both standard and crapless craps.
 * Stakes are deducted by the caller when a bet is placed; each roll returns the money
 * paid back (stakes included) and the bets it resolved.
 */
public final class Craps {

    public static final class Rules {
        /** Free odds limit; 0 means the usual 3-4-5x odds. */
        public int oddsMultiple = 0;
        public double fieldPays2 = 2;
        public double fieldPays12 = 3;
        public double any7Pays = 4;
        public double anyCrapsPays = 7;
        public double yoPays = 15;
        public double hard4and10Pays = 7;
        public double hard6and8Pays = 9;
        /** Hard ways are off on the come-out roll unless this is true. */
        public boolean hardwaysWorkOnComeOut = false;
        /** Place bets are off on the come-out roll unless this is true. */
        public boolean placeWorkOnComeOut = false;
    }

    public enum Bet {
        PASS, DONT_PASS, PASS_ODDS, DONT_ODDS, COME, DONT_COME, FIELD,
        PLACE_2, PLACE_3, PLACE_4, PLACE_5, PLACE_6, PLACE_8, PLACE_9, PLACE_10, PLACE_11, PLACE_12,
        ANY_SEVEN, ANY_CRAPS, YO, HARD_4, HARD_6, HARD_8, HARD_10;

        public boolean isPlace() { return name().startsWith("PLACE_"); }
        public int placeNumber() { return Integer.parseInt(name().substring(6)); }
        public boolean isHard() { return name().startsWith("HARD_"); }
        public int hardNumber() { return Integer.parseInt(name().substring(5)); }
    }

    public record Resolution(String bet, long wagered, long returned) {}

    public static final class RollResult {
        public int d1, d2;
        public long returned;
        public final List<Resolution> resolved = new ArrayList<>();
        public String message = "";
    }

    private final Rules rules;
    private final boolean crapless;
    private int point;
    private final EnumMap<Bet, Long> bets = new EnumMap<>(Bet.class);
    /** Come and don't-come bets that have travelled to a number: index = number. */
    private final long[] comePoints = new long[13];
    private final long[] dontComePoints = new long[13];
    private int lastD1 = 1, lastD2 = 1;

    public Craps(Rules rules, boolean crapless) {
        this.rules = rules;
        this.crapless = crapless;
    }

    public boolean crapless() { return crapless; }
    public int point() { return point; }
    public Map<Bet, Long> bets() { return bets; }
    public long[] comePoints() { return comePoints; }
    public long[] dontComePoints() { return dontComePoints; }
    public int lastD1() { return lastD1; }
    public int lastD2() { return lastD2; }

    public long bet(Bet b) { return bets.getOrDefault(b, 0L); }

    public static boolean isPointNumber(int n, boolean crapless) {
        if (crapless) return n != 7 && n >= 2 && n <= 12;
        return n == 4 || n == 5 || n == 6 || n == 8 || n == 9 || n == 10;
    }

    public long maxOdds(long flat, int pt) {
        if (rules.oddsMultiple > 0) return flat * rules.oddsMultiple;
        return switch (pt) {
            case 4, 10 -> flat * 3;
            case 5, 9 -> flat * 4;
            case 6, 8 -> flat * 5;
            default -> flat * 3; // crapless 2, 3, 11, 12
        };
    }

    /** Checks whether a bet of the given extra amount may be placed now; returns null if fine or a reason. */
    public String canPlace(Bet b, long amount) {
        if (amount <= 0) return "Bet must be positive";
        switch (b) {
            case PASS:
                if (point != 0) return "Pass line only on the come-out";
                return null;
            case DONT_PASS:
                if (crapless) return "No don't bets in crapless craps";
                if (point != 0) return "Don't pass only on the come-out";
                return null;
            case PASS_ODDS:
                if (point == 0 || bet(Bet.PASS) == 0) return "Need a pass bet and a point";
                if (bet(Bet.PASS_ODDS) + amount > maxOdds(bet(Bet.PASS), point)) return "Odds limit is " + maxOdds(bet(Bet.PASS), point);
                return null;
            case DONT_ODDS:
                if (point == 0 || bet(Bet.DONT_PASS) == 0) return "Need a don't pass bet and a point";
                long maxLay = layMax(bet(Bet.DONT_PASS), point);
                if (bet(Bet.DONT_ODDS) + amount > maxLay) return "Lay limit is " + maxLay;
                return null;
            case COME:
                if (point == 0) return "Come bets need a point";
                return null;
            case DONT_COME:
                if (crapless) return "No don't bets in crapless craps";
                if (point == 0) return "Don't come bets need a point";
                return null;
            default:
                if (b.isPlace()) {
                    int n = b.placeNumber();
                    if (!isPointNumber(n, crapless)) return "Not a place number here";
                }
                return null;
        }
    }

    /** The most a don't bettor may lay: the amount that would win the odds limit. */
    private long layMax(long flat, int pt) {
        long win = maxOdds(flat, pt);
        double[] o = trueOdds(pt);
        return (long) Math.floor(win * o[1] / o[0]);
    }

    public void place(Bet b, long amount) {
        String err = canPlace(b, amount);
        if (err != null) throw new IllegalStateException(err);
        bets.merge(b, amount, Long::sum);
    }

    /** Bets the player may take down: place bets, hard ways, odds, and don't bets (which only helps the house). */
    public static boolean removable(Bet b) {
        return b.isPlace() || b.isHard() || b == Bet.PASS_ODDS || b == Bet.DONT_ODDS || b == Bet.DONT_PASS;
    }

    /** Takes a bet down and returns its stake (0 if not removable). */
    public long remove(Bet b) {
        if (!removable(b)) return 0;
        if (b == Bet.DONT_PASS && bet(Bet.DONT_ODDS) > 0) return 0;
        Long v = bets.remove(b);
        return v == null ? 0 : v;
    }

    /** True odds of making the point before a seven, as {win, lose} weights. */
    public static double[] trueOdds(int n) {
        int ways = ways(n);
        return new double[]{6, ways}; // pays 6:ways
    }

    public static int ways(int n) {
        return 6 - Math.abs(7 - n);
    }

    private double[] placePays(int n) {
        return switch (n) {
            case 4, 10 -> new double[]{9, 5};
            case 5, 9 -> new double[]{7, 5};
            case 6, 8 -> new double[]{7, 6};
            case 2, 12 -> new double[]{11, 2};
            case 3, 11 -> new double[]{11, 4};
            default -> new double[]{0, 1};
        };
    }

    /**
     * Sits down at a game already in progress: the new player's point follows the table's.
     * Only allowed before they have any bets down.
     */
    public void joinAt(int tablePoint) {
        if (hasActionOnTable()) throw new IllegalStateException("bets already down");
        if (tablePoint != 0 && !isPointNumber(tablePoint, crapless)) throw new IllegalArgumentException("not a point: " + tablePoint);
        point = tablePoint;
    }

    public boolean hasActionOnTable() {
        if (!bets.isEmpty()) return true;
        for (int i = 0; i < 13; i++) if (comePoints[i] > 0 || dontComePoints[i] > 0) return true;
        return false;
    }

    /** True if there are bets that cannot be taken down and must be rolled out. */
    public boolean hasContractBets() {
        if (bet(Bet.PASS) > 0 || bet(Bet.COME) > 0 || bet(Bet.DONT_COME) > 0 || bet(Bet.FIELD) > 0
                || bet(Bet.ANY_SEVEN) > 0 || bet(Bet.ANY_CRAPS) > 0 || bet(Bet.YO) > 0) return true;
        for (int i = 0; i < 13; i++) if (comePoints[i] > 0 || dontComePoints[i] > 0) return true;
        return false;
    }

    public RollResult roll(RandomGenerator rng) {
        return roll(rng.nextInt(6) + 1, rng.nextInt(6) + 1);
    }

    public RollResult roll(int d1, int d2) {
        RollResult res = new RollResult();
        res.d1 = d1;
        res.d2 = d2;
        lastD1 = d1;
        lastD2 = d2;
        int s = d1 + d2;
        boolean hard = d1 == d2;
        boolean comeOut = point == 0;

        // One-roll bets
        resolveOneRoll(res, Bet.FIELD, s == 3 || s == 4 || s == 9 || s == 10 || s == 11 || s == 2 || s == 12,
                s == 2 ? rules.fieldPays2 : s == 12 ? rules.fieldPays12 : 1);
        resolveOneRoll(res, Bet.ANY_SEVEN, s == 7, rules.any7Pays);
        resolveOneRoll(res, Bet.ANY_CRAPS, s == 2 || s == 3 || s == 12, rules.anyCrapsPays);
        resolveOneRoll(res, Bet.YO, s == 11, rules.yoPays);

        // Hard ways
        if (!comeOut || rules.hardwaysWorkOnComeOut) {
            for (Bet b : new Bet[]{Bet.HARD_4, Bet.HARD_6, Bet.HARD_8, Bet.HARD_10}) {
                long amt = bet(b);
                if (amt == 0) continue;
                int n = b.hardNumber();
                if (s == n && hard) {
                    double m = (n == 4 || n == 10) ? rules.hard4and10Pays : rules.hard6and8Pays;
                    long win = Payout.times(amt, m);
                    res.returned += win; // bet stays up
                    res.resolved.add(new Resolution(b.name(), amt, amt + win));
                } else if (s == 7 || s == n) {
                    bets.remove(b);
                    res.resolved.add(new Resolution(b.name(), amt, 0));
                }
            }
        }

        // Place bets
        if (!comeOut || rules.placeWorkOnComeOut) {
            for (Bet b : Bet.values()) {
                if (!b.isPlace()) continue;
                long amt = bet(b);
                if (amt == 0) continue;
                int n = b.placeNumber();
                if (s == n) {
                    double[] p = placePays(n);
                    long win = Payout.odds(amt, p[0], p[1]);
                    res.returned += win; // bet stays up
                    res.resolved.add(new Resolution(b.name(), amt, amt + win));
                } else if (s == 7) {
                    bets.remove(b);
                    res.resolved.add(new Resolution(b.name(), amt, 0));
                }
            }
        }

        // Come points already established (odds on come bets are not offered)
        for (int n = 2; n <= 12; n++) {
            long c = comePoints[n];
            if (c > 0 && (s == n || s == 7)) {
                comePoints[n] = 0;
                long r = s == n ? c * 2 : 0;
                res.returned += r;
                res.resolved.add(new Resolution("COME_" + n, c, r));
            }
            long dc = dontComePoints[n];
            if (dc > 0 && (s == n || s == 7)) {
                dontComePoints[n] = 0;
                long r = s == 7 ? dc * 2 : 0;
                res.returned += r;
                res.resolved.add(new Resolution("DONT_COME_" + n, dc, r));
            }
        }

        // New come / don't come bets behave like line bets on their own come-out
        long come = bet(Bet.COME);
        if (come > 0) {
            bets.remove(Bet.COME);
            int r = lineComeOut(s, true);
            if (r == 1) { res.returned += come * 2; res.resolved.add(new Resolution("COME", come, come * 2)); }
            else if (r == -1) res.resolved.add(new Resolution("COME", come, 0));
            else comePoints[s] += come;
        }
        long dcome = bet(Bet.DONT_COME);
        if (dcome > 0) {
            bets.remove(Bet.DONT_COME);
            int r = lineComeOut(s, false);
            if (r == 1) { res.returned += dcome * 2; res.resolved.add(new Resolution("DONT_COME", dcome, dcome * 2)); }
            else if (r == -1) res.resolved.add(new Resolution("DONT_COME", dcome, 0));
            else if (r == 2) { res.returned += dcome; res.resolved.add(new Resolution("DONT_COME", dcome, dcome)); }
            else dontComePoints[s] += dcome;
        }

        // Line bets
        long pass = bet(Bet.PASS), dont = bet(Bet.DONT_PASS);
        if (comeOut) {
            int rp = lineComeOut(s, true);
            if (pass > 0 && rp != 0) {
                bets.remove(Bet.PASS);
                long r = rp == 1 ? pass * 2 : 0;
                res.returned += r;
                res.resolved.add(new Resolution("PASS", pass, r));
            }
            int rd = lineComeOut(s, false);
            if (dont > 0 && rd != 0) {
                bets.remove(Bet.DONT_PASS);
                long r = rd == 1 ? dont * 2 : rd == 2 ? dont : 0;
                res.returned += r;
                res.resolved.add(new Resolution("DONT_PASS", dont, r));
            }
            if (isPointNumber(s, crapless)) {
                point = s;
                res.message = "Point is " + s;
            } else {
                res.message = s == 7 || (!crapless && s == 11) ? "Winner " + s + "!" : "Craps " + s;
            }
        } else if (s == point || s == 7) {
            boolean made = s == point;
            long odds = bet(Bet.PASS_ODDS), lay = bet(Bet.DONT_ODDS);
            double[] to = trueOdds(point);
            if (pass > 0) {
                bets.remove(Bet.PASS);
                long r = made ? pass * 2 : 0;
                res.returned += r;
                res.resolved.add(new Resolution("PASS", pass, r));
            }
            if (odds > 0) {
                bets.remove(Bet.PASS_ODDS);
                long r = made ? odds + Payout.odds(odds, to[0], to[1]) : 0;
                res.returned += r;
                res.resolved.add(new Resolution("PASS_ODDS", odds, r));
            }
            if (dont > 0) {
                bets.remove(Bet.DONT_PASS);
                long r = made ? 0 : dont * 2;
                res.returned += r;
                res.resolved.add(new Resolution("DONT_PASS", dont, r));
            }
            if (lay > 0) {
                bets.remove(Bet.DONT_ODDS);
                long r = made ? 0 : lay + Payout.odds(lay, to[1], to[0]);
                res.returned += r;
                res.resolved.add(new Resolution("DONT_ODDS", lay, r));
            }
            res.message = made ? "Point " + point + " made!" : "Seven out";
            point = 0;
        } else {
            res.message = "Rolled " + s;
        }
        res.returned += 0;
        return res;
    }

    /** Come-out decision for a line bet: 1 win, -1 lose, 2 push, 0 no decision (a point is set). */
    private int lineComeOut(int s, boolean right) {
        if (crapless) {
            if (!right) return 0;
            return s == 7 ? 1 : 0;
        }
        if (right) {
            if (s == 7 || s == 11) return 1;
            if (s == 2 || s == 3 || s == 12) return -1;
            return 0;
        }
        if (s == 2 || s == 3) return 1;
        if (s == 12) return 2;
        if (s == 7 || s == 11) return -1;
        return 0;
    }

    private void resolveOneRoll(RollResult res, Bet b, boolean win, double pays) {
        long amt = bet(b);
        if (amt == 0) return;
        bets.remove(b);
        long r = win ? amt + Payout.times(amt, pays) : 0;
        res.returned += r;
        res.resolved.add(new Resolution(b.name(), amt, r));
    }

    /** Takes down everything removable and returns its stake. */
    public long takeDownAll() {
        long r = 0;
        for (Bet b : Bet.values()) if (removable(b) && b != Bet.DONT_PASS) r += remove(b);
        return r;
    }
}
