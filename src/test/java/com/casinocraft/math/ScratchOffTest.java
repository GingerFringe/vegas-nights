package com.casinocraft.math;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScratchOffTest {
    @Test
    void everyCardShowsExactlyItsPrize() {
        SplittableRandom rng = new SplittableRandom(3);
        ScratchOff.Rules rules = new ScratchOff.Rules();
        for (int i = 0; i < 200_000; i++) {
            ScratchOff.Card c = ScratchOff.draw(rules, rng);
            assertEquals(ScratchOff.PANELS, c.panels().length);
            assertEquals(c.winner(), ScratchOff.shows(c.panels()));
            int[] count = new int[ScratchOff.SYMBOLS.length];
            for (int p : c.panels()) count[p]++;
            for (int s = 0; s < count.length; s++) assertTrue(count[s] <= (s == c.winner() ? 3 : 2));
            assertEquals(c.winner() < 0 ? 0 : rules.prizes[c.winner()], c.prize());
        }
    }

    @Test
    void prizesComeUpAtTheirOdds() {
        SplittableRandom rng = new SplittableRandom(11);
        ScratchOff.Rules rules = new ScratchOff.Rules();
        int n = 2_000_000;
        int[] wins = new int[rules.prizes.length];
        double paid = 0;
        for (int i = 0; i < n; i++) {
            ScratchOff.Card c = ScratchOff.draw(rules, rng);
            if (c.winner() >= 0) wins[c.winner()]++;
            paid += c.prize();
        }
        for (int s = 0; s < wins.length; s++) {
            double expect = rules.chances[s] * n, sd = Math.sqrt(expect);
            assertEquals(expect, wins[s], 5 * sd + 1, ScratchOff.SYMBOLS[s]);
        }
        // About 130 chips a ticket on average; the 100,000 top prize is 1 in 5,000.
        assertEquals(ScratchOff.expected(rules), 129.0, 1.0);
        assertEquals(ScratchOff.expected(rules), paid / n, 15.0);
    }
}
