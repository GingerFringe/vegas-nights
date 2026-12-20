package com.casinocraft.math;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RacingTest {
    @Test
    void harvilleChancesAddUp() {
        SplittableRandom rng = new SplittableRandom(5);
        for (int k = 0; k < 50; k++) {
            Racing.Card c = Racing.newCard(new Racing.Rules(), rng);
            int n = c.runners();
            double win = 0, place = 0, show = 0, ex = 0;
            for (int i = 0; i < n; i++) {
                win += c.p[i];
                place += Racing.pTop(c.p, i, 2);
                show += Racing.pTop(c.p, i, 3);
                for (int j = 0; j < n; j++) if (i != j) ex += Racing.pExacta(c.p, i, j);
            }
            assertEquals(1, win, 1e-9);
            assertEquals(2, place, 1e-9);
            assertEquals(3, show, 1e-9);
            assertEquals(1, ex, 1e-9);
        }
    }

    @Test
    void theRaceMatchesTheChances() {
        SplittableRandom rng = new SplittableRandom(9);
        Racing.Card c = Racing.newCard(new Racing.Rules(), rng);
        int[] wins = new int[c.runners()];
        int races = 200_000;
        for (int i = 0; i < races; i++) wins[Racing.run(c, rng)[0]]++;
        for (int i = 0; i < c.runners(); i++) assertEquals(c.p[i], wins[i] / (double) races, 0.01);
    }

    @Test
    void everyPriceFavoursTheHouse() {
        SplittableRandom rng = new SplittableRandom(3);
        for (int k = 0; k < 200; k++) {
            Racing.Card c = Racing.newCard(new Racing.Rules(), rng);
            for (int i = 0; i < c.runners(); i++) {
                assertTrue(Racing.exactReturn(c, Racing.Bet.WIN, i) < 1);
                for (Racing.Bet b : Racing.Bet.values())
                    if (Racing.offered(c, b, i)) assertTrue(Racing.exactReturn(c, b, i) < 1, b + " " + i);
            }
        }
        assertEquals("5/2", Racing.odds(2.5));
        assertEquals("7/5", Racing.odds(1.4));
    }
}
