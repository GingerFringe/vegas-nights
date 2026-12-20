package com.casinocraft.math.sim;

import com.casinocraft.math.*;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

/**
 * Plays every game many times with fixed bets and reports the measured house edge next to
 * the textbook figure for the default rules. Run with {@code ./gradlew simulate}.
 */
public final class HouseEdgeSimulator {

    /** Measured edge with its standard error; expected is NaN where no textbook figure applies. */
    public record Result(String game, String bet, double edge, double stdErr, double expected, long rounds) {
        public double error() { return Math.abs(edge - expected); }
        public boolean consistent(double sigmas) {
            return Double.isNaN(expected) || error() <= sigmas * stdErr + 0.0005;
        }
    }

    /** Accumulates wagers and returns per decision. */
    static final class Acc {
        long n;
        double wagered, returned, sumNet, sumNetSq;
        void add(long w, long r) {
            n++;
            wagered += w;
            returned += r;
            double net = r - w;
            sumNet += net;
            sumNetSq += net * net;
        }
    }

    private final OddsConfig cfg;
    private final RandomGenerator rng;
    private final int rounds;
    private final List<Result> results = new ArrayList<>();

    public HouseEdgeSimulator(OddsConfig cfg, long seed, int rounds) {
        this.cfg = cfg;
        this.rng = new SplittableRandom(seed);
        this.rounds = rounds;
    }

    public static void main(String[] args) {
        int rounds = args.length > 0 ? Integer.parseInt(args[0]) : 2_000_000;
        HouseEdgeSimulator sim = new HouseEdgeSimulator(new OddsConfig(), 20261216L, rounds);
        List<Result> rs = sim.runAll();
        System.out.printf("%-17s %-26s %10s %8s %10s %10s %4s%n", "Game", "Bet", "Simulated", "+/-", "Expected", "Decisions", "OK");
        System.out.println("-".repeat(92));
        for (Result r : rs) {
            String exp = Double.isNaN(r.expected) ? "n/a" : String.format("%.3f%%", r.expected * 100);
            System.out.printf("%-17s %-26s %9.3f%% %7.3f%% %10s %10d %4s%n", r.game, r.bet, r.edge * 100, r.stdErr * 100,
                    exp, r.rounds, r.consistent(4) ? "yes" : "NO");
        }
    }

    public List<Result> runAll() {
        slots();
        blackjack();
        roulette();
        baccarat();
        threeCardPoker();
        craps(false);
        craps(true);
        videoPoker();
        bigSix();
        keno();
        racing();
        return results;
    }

    private void add(String game, String bet, Acc a, double expected) {
        double meanW = a.wagered / a.n;
        double meanNet = a.sumNet / a.n;
        double var = a.sumNetSq / a.n - meanNet * meanNet;
        double se = Math.sqrt(var / a.n) / meanW;
        results.add(new Result(game, bet, (a.wagered - a.returned) / a.wagered, se, expected, a.n));
    }

    public void slots() {
        Acc a = new Acc();
        for (int i = 0; i < rounds; i++) {
            int[] line = Slots.spin(cfg.slots, rng);
            a.add(100, Slots.returnFor(cfg.slots, line, 100));
        }
        add("Slots", "1 line", a, 1 - Slots.exactReturn(cfg.slots));
    }

    public void blackjack() {
        Blackjack bj = new Blackjack(cfg.blackjack, rng);
        Acc a = new Acc();
        long bet = 100;
        int n = rounds * 2;
        for (int i = 0; i < n; i++) {
            bj.deal(bet);
            if (bj.phase() == Blackjack.Phase.INSURANCE) bj.act(Blackjack.Action.NO_INSURANCE);
            while (bj.phase() == Blackjack.Phase.PLAYING) {
                Blackjack.Action act = BasicStrategy.decide(bj);
                bj.act(act);
            }
            // The edge is quoted per initial bet: extra stakes from doubles and splits count as net.
            a.add(bet, bj.totalReturn() - (bj.totalWagered() - bet));
        }
        double expected = Double.NaN;
        Blackjack.Rules br = cfg.blackjack;
        if (br.decks == 6 && br.blackjackPays == 1.5 && br.doubleAfterSplit && br.lateSurrender && br.maxHands == 4
                && !br.resplitAces && !br.hitSplitAces && br.doubleAnyTwo) {
            expected = br.dealerHitsSoft17 ? 0.0064 : 0.0043;
        }
        add("Blackjack", "basic strategy", a, expected);
    }

    public void roulette() {
        Roulette.Rules rr = cfg.roulette;
        int pockets = Roulette.pockets(rr);
        double expected = (pockets - 36) / (double) pockets;
        Acc[] a = {new Acc(), new Acc(), new Acc()};
        Roulette.Bet straight = new Roulette.Bet("straight", Roulette.numbersFor("straight", 17, rr), 100);
        Roulette.Bet red = new Roulette.Bet("red", Roulette.numbersFor("red", 0, rr), 100);
        Roulette.Bet dozen = new Roulette.Bet("dozen", Roulette.numbersFor("dozen", 2, rr), 100);
        for (int i = 0; i < rounds; i++) {
            int p = Roulette.spin(rr, rng);
            a[0].add(100, Roulette.returnFor(straight, p, rr));
            a[1].add(100, Roulette.returnFor(red, p, rr));
            a[2].add(100, Roulette.returnFor(dozen, p, rr));
        }
        add("Roulette", "straight up", a[0], expected);
        add("Roulette", "red", a[1], rr.laPartage && rr.zeros == 1 ? expected / 2 : expected);
        add("Roulette", "dozen", a[2], expected);
    }

    public void baccarat() {
        Baccarat b = new Baccarat(cfg.baccarat, rng);
        Acc[] a = {new Acc(), new Acc(), new Acc(), new Acc()};
        for (int i = 0; i < rounds; i++) {
            Baccarat.Round rd = b.play();
            a[0].add(100, b.returnPlayer(rd, 100));
            a[1].add(100, b.returnBanker(rd, 100));
            a[2].add(100, b.returnTie(rd, 100));
            a[3].add(100, b.returnPlayerPair(rd, 100));
        }
        Baccarat.Rules br = cfg.baccarat;
        boolean std = br.decks == 8;
        add("Baccarat", "player", a[0], std ? 0.0124 : Double.NaN);
        add("Baccarat", "banker", a[1], std && br.bankerCommission == 0.05 ? 0.0106 : Double.NaN);
        add("Baccarat", "tie " + (int) br.tiePays + ":1", a[2], std && br.tiePays == 8 ? 0.1436 : Double.NaN);
        add("Baccarat", "player pair " + (int) br.pairPays + ":1", a[3], std && br.pairPays == 11 ? 0.1036 : Double.NaN);
    }

    public void threeCardPoker() {
        ThreeCardPoker t = new ThreeCardPoker();
        ThreeCardPoker.Rules rules = cfg.threeCardPoker;
        Acc ante = new Acc(), pp = new Acc();
        for (int i = 0; i < rounds; i++) {
            t.deal(rng);
            int ps = PokerHands.scoreThree(t.player), ds = PokerHands.scoreThree(t.dealer);
            // Edge per ante: the play bet's stake is counted in the net result.
            long r = ThreeCardPoker.shouldPlay(ps) ? ThreeCardPoker.playReturn(rules, ps, ds, 100) - 100 : 0;
            ante.add(100, r);
            pp.add(100, ThreeCardPoker.pairPlusReturn(rules, ps, 100));
        }
        boolean stdAnte = rules.anteBonusStraightFlush == 5 && rules.anteBonusTrips == 4 && rules.anteBonusStraight == 1;
        boolean stdPp = rules.pairPlusStraightFlush == 40 && rules.pairPlusTrips == 30 && rules.pairPlusStraight == 6
                && rules.pairPlusPair == 1 && (rules.pairPlusFlush == 4 || rules.pairPlusFlush == 3);
        add("Three Card Poker", "ante (Q-6-4 strategy)", ante, stdAnte ? 0.0337 : Double.NaN);
        add("Three Card Poker", "pair plus", pp, stdPp ? (rules.pairPlusFlush == 4 ? 0.0232 : 0.0728) : Double.NaN);
    }

    /** Plays one bet on its own until it resolves and returns {wagered, returned}. */
    private long[] crapsDecision(boolean crapless, Craps.Bet bet, boolean withOdds) {
        Craps c = new Craps(crapless ? cfg.craplessCraps : cfg.craps, crapless);
        long amount = 60; // a multiple of 5 and 6 so place bets pay exactly
        long wagered = 0;
        long returned = 0;
        boolean placed = false;
        for (int guard = 0; guard < 10000; guard++) {
            if (!placed && c.canPlace(bet, amount) == null) {
                c.place(bet, amount);
                wagered += amount;
                placed = true;
            }
            if (withOdds && placed && c.point() != 0 && c.bet(Craps.Bet.PASS_ODDS) == 0 && c.bet(Craps.Bet.PASS) > 0) {
                long o = c.maxOdds(amount, c.point());
                c.place(Craps.Bet.PASS_ODDS, o);
                wagered += o;
            }
            Craps.RollResult rr = c.roll(rng);
            boolean decided = false;
            for (Craps.Resolution res : rr.resolved) {
                if (res.bet().startsWith(bet.name()) || (withOdds && res.bet().equals("PASS_ODDS"))) {
                    returned += res.returned();
                    if (res.bet().equals(bet.name()) || res.bet().startsWith("COME_") || res.bet().startsWith("DONT_COME_")) {
                        if (!(bet == Craps.Bet.COME && res.bet().equals("COME") && res.returned() == 0 && c.comePoints()[rr.d1 + rr.d2] > 0)) decided = true;
                    }
                }
            }
            // A place or hard way bet that wins stays up: count one decision and take it down.
            // (The resolution already counted the stake as returned, so it is just taken off the table.)
            if ((bet.isPlace() || bet.isHard()) && placed && c.bet(bet) > 0 && decidedWin(rr, bet)) {
                c.remove(bet);
                decided = true;
            }
            if (bet == Craps.Bet.COME || bet == Craps.Bet.DONT_COME) {
                boolean travelling = false;
                for (int n = 2; n <= 12; n++) if (c.comePoints()[n] > 0 || c.dontComePoints()[n] > 0) travelling = true;
                decided = placed && c.bet(bet) == 0 && !travelling;
            }
            if (placed && decided && !c.hasActionOnTable()) break;
            if (placed && decided) {
                // only odds might be left; roll on
                if (!c.hasActionOnTable()) break;
            }
        }
        return new long[]{wagered, returned};
    }

    private static boolean decidedWin(Craps.RollResult rr, Craps.Bet bet) {
        for (Craps.Resolution res : rr.resolved) if (res.bet().equals(bet.name()) && res.returned() > 0) return true;
        return false;
    }

    public void craps(boolean crapless) {
        String game = crapless ? "Crapless Craps" : "Craps";
        Object[][] bets = crapless ? new Object[][]{
                {Craps.Bet.PASS, false, 0.0538, "pass line"},
                {Craps.Bet.PASS, true, 0.0, "pass + 3-4-5x odds"},
                {Craps.Bet.PLACE_2, false, 0.0714, "place 2"},
                {Craps.Bet.PLACE_3, false, 0.0625, "place 3"},
                {Craps.Bet.PLACE_6, false, 0.0152, "place 6"},
                {Craps.Bet.FIELD, false, 0.0278, "field (2x/3x)"},
        } : new Object[][]{
                {Craps.Bet.PASS, false, 0.0141, "pass line"},
                {Craps.Bet.DONT_PASS, false, 0.0136, "don't pass"},
                {Craps.Bet.PASS, true, 0.00374, "pass + 3-4-5x odds"},
                {Craps.Bet.COME, false, 0.0141, "come"},
                {Craps.Bet.DONT_COME, false, 0.0136, "don't come"},
                {Craps.Bet.FIELD, false, 0.0278, "field (2x/3x)"},
                {Craps.Bet.PLACE_6, false, 0.0152, "place 6"},
                {Craps.Bet.PLACE_5, false, 0.0400, "place 5"},
                {Craps.Bet.PLACE_4, false, 0.0667, "place 4"},
                {Craps.Bet.ANY_SEVEN, false, 0.1667, "any seven"},
                {Craps.Bet.ANY_CRAPS, false, 0.1111, "any craps"},
                {Craps.Bet.YO, false, 0.1111, "yo (11)"},
                {Craps.Bet.HARD_8, false, 0.0909, "hard 8"},
                {Craps.Bet.HARD_4, false, 0.1111, "hard 4"},
        };
        for (Object[] b : bets) {
            Craps.Bet bet = (Craps.Bet) b[0];
            boolean odds = (Boolean) b[1];
            Acc a = new Acc();
            int n = rounds / 2;
            for (int i = 0; i < n; i++) {
                long[] x = crapsDecision(crapless, bet, odds);
                a.add(x[0], x[1]);
            }
            double expected = (Double) b[2];
            if (odds && crapless) expected = Double.NaN; // no single textbook figure
            if (!defaultCraps(crapless ? cfg.craplessCraps : cfg.craps)) expected = Double.NaN;
            add(game, (String) b[3], a, expected);
        }
    }

    private static boolean defaultCraps(Craps.Rules r) {
        Craps.Rules d = new Craps.Rules();
        return r.oddsMultiple == d.oddsMultiple && r.fieldPays2 == d.fieldPays2 && r.fieldPays12 == d.fieldPays12
                && r.any7Pays == d.any7Pays && r.anyCrapsPays == d.anyCrapsPays && r.yoPays == d.yoPays
                && r.hard4and10Pays == d.hard4and10Pays && r.hard6and8Pays == d.hard6and8Pays;
    }

    public void videoPoker() {
        VideoPoker vp = new VideoPoker();
        VideoPoker.Rules rules = cfg.videoPoker;
        Acc a = new Acc();
        int n = rounds * 2;
        for (int i = 0; i < n; i++) {
            vp.deal(rng);
            vp.draw(VideoPoker.strategyHold(vp.hand));
            a.add(100L * rules.maxCoins, VideoPoker.returnFor(rules, vp.hand, 100, rules.maxCoins));
        }
        // 9/6 Jacks or Better returns 99.54% with perfect play; the simple strategy gives up about 0.08%.
        VideoPoker.Rules d = new VideoPoker.Rules();
        boolean full = rules.fullHouse == 9 && rules.flush == 6 && rules.royalFlushMaxCoins == d.royalFlushMaxCoins
                && rules.straight == d.straight && rules.fourOfAKind == d.fourOfAKind && rules.twoPair == d.twoPair;
        add("Video Poker", "9/6 JoB, simple strategy", a, full ? 0.0054 : Double.NaN);
    }

    public void bigSix() {
        BigSix.Rules rules = cfg.bigSix;
        int[] layout = BigSix.layout(rules);
        int k = rules.symbols.length;
        Acc[] a = new Acc[k];
        for (int s = 0; s < k; s++) a[s] = new Acc();
        for (int i = 0; i < rounds; i++) {
            int seg = BigSix.spin(layout, rng);
            for (int s = 0; s < k; s++) a[s].add(100, BigSix.returnFor(rules, s, layout[seg], 100));
        }
        int total = layout.length;
        for (int s = 0; s < k; s++) {
            double expected = 1 - rules.segments[s] * (rules.pays[s] + 1) / total;
            add("Big Six", rules.symbols[s] + " (" + (int) rules.pays[s] + ":1)", a[s], expected);
        }
    }

    public void keno() {
        Keno.Rules rules = cfg.keno;
        for (int spots : new int[]{1, 4, 6, 8, 10}) {
            int[] picks = new int[spots];
            for (int i = 0; i < spots; i++) picks[i] = i * 7 + 3;
            Acc a = new Acc();
            for (int i = 0; i < rounds; i++) {
                int[] drawn = Keno.draw(rng);
                a.add(100, Keno.returnFor(rules, spots, Keno.catches(picks, drawn), 100));
            }
            add("Keno", spots + " spot", a, 1 - Keno.exactReturn(rules, spots));
        }
    }

    /** A fresh random card every race; each bet's exact return on that card is the expected value. */
    public void racing() {
        Racing.Rules rules = cfg.racing;
        String[] names = {"Win", "Place", "Show"};
        Acc[] a = new Acc[4];
        double[] expected = new double[4], wagered = new double[4];
        for (int b = 0; b < 4; b++) a[b] = new Acc();
        int races = rounds / 4;
        for (int i = 0; i < races; i++) {
            Racing.Card c = Racing.newCard(rules, rng);
            int[] order = Racing.run(c, rng);
            int runner = rng.nextInt(c.runners());
            for (int b = 0; b < 3; b++) {
                Racing.Bet bet = Racing.Bet.values()[b];
                if (!Racing.offered(c, bet, runner)) continue;
                a[b].add(1000, Racing.returnFor(c, bet, runner, order, 1000));
                expected[b] += (1 - Racing.exactReturn(c, bet, runner)) * 1000;
                wagered[b] += 1000;
            }
            int second = (runner + 1 + rng.nextInt(c.runners() - 1)) % c.runners();
            a[3].add(1000, Racing.exactaReturn(c, runner, second, order, 1000));
            expected[3] += (1 - Racing.exactExactaReturn(c, runner, second)) * 1000;
            wagered[3] += 1000;
        }
        for (int b = 0; b < 3; b++) add("Racing", names[b] + " (random runner)", a[b], expected[b] / wagered[b]);
        add("Racing", "Exacta (random pair)", a[3], expected[3] / wagered[3]);
    }
}
