package com.casinocraft.math;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The free scratch-off ticket: nine panels, and three matching symbols win that symbol's prize.
 * The prize is drawn first, from the odds below, and the card is then laid out to show it, so a
 * card never shows two winning lines and a losing card never shows three of anything.
 */
public final class ScratchOff {
    private ScratchOff() {}

    public static final int PANELS = 9;

    /** Symbol names, cheapest prize first. */
    public static final String[] SYMBOLS = {"cherry", "bell", "bar", "star", "seven", "diamond", "crown"};

    public static final class Rules {
        /** Chips each symbol pays when three of it show. */
        public long[] prizes = {25, 100, 250, 1_000, 5_000, 25_000, 100_000};
        /** Chance of each prize per ticket (the rest of the time the ticket loses). */
        public double[] chances = {1 / 4.0, 1 / 6.0, 1 / 12.0, 1 / 50.0, 1 / 250.0, 1 / 1_000.0, 1 / 5_000.0};
    }

    /** A scratched card: the symbol index in each panel, and the winning symbol (-1 if none). */
    public record Card(int[] panels, int winner, long prize) {}

    public static Card draw(Rules rules, RandomGenerator rng) {
        int winner = -1;
        double u = rng.nextDouble(), acc = 0;
        for (int i = rules.chances.length - 1; i >= 0; i--) { // rarest first, so tiny chances stay exact
            acc += rules.chances[i];
            if (u < acc) {
                winner = i;
                break;
            }
        }
        int[] panels = new int[PANELS];
        int[] count = new int[SYMBOLS.length];
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < PANELS; i++) slots.add(i);
        shuffle(slots, rng);
        int next = 0;
        if (winner >= 0) {
            for (int k = 0; k < 3; k++) panels[slots.get(next++)] = winner;
            count[winner] = 3;
        }
        // Fill the rest with at most two of any other symbol.
        while (next < PANELS) {
            int s = rng.nextInt(SYMBOLS.length);
            if (s == winner || count[s] >= 2) continue;
            count[s]++;
            panels[slots.get(next++)] = s;
        }
        return new Card(panels, winner, winner < 0 ? 0 : rules.prizes[winner]);
    }

    /** Average chips a ticket pays. */
    public static double expected(Rules rules) {
        double ev = 0;
        for (int i = 0; i < rules.prizes.length; i++) ev += rules.prizes[i] * rules.chances[i];
        return ev;
    }

    /** The winning symbol a card shows (three of a kind), or -1. */
    public static int shows(int[] panels) {
        int[] count = new int[SYMBOLS.length];
        for (int p : panels) count[p]++;
        for (int i = 0; i < count.length; i++) if (count[i] >= 3) return i;
        return -1;
    }

    private static void shuffle(List<Integer> l, RandomGenerator rng) {
        for (int i = l.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Integer t = l.get(i);
            l.set(i, l.get(j));
            l.set(j, t);
        }
    }
}
