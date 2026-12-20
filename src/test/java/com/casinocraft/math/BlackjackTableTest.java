package com.casinocraft.math;

import com.casinocraft.math.sim.BasicStrategy;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlackjackTableTest {
    /** Three seats playing basic strategy face the same edge as one seat alone (about 0.43% for the default rules). */
    @Test
    void sharedTableKeepsTheSingleSeatEdge() {
        BlackjackTable t = new BlackjackTable(new Blackjack.Rules(), new SplittableRandom(7));
        long bet = 100, staked = 0, net = 0;
        int seats = 3;
        for (int round = 0; round < 400_000; round++) {
            long[] bets = new long[seats];
            java.util.Arrays.fill(bets, bet);
            t.deal(bets);
            for (int s = 0; s < seats; s++) if (t.awaitingInsurance(s)) t.act(s, Blackjack.Action.NO_INSURANCE);
            while (t.phase() == Blackjack.Phase.PLAYING) t.act(t.turn(), BasicStrategy.decide(t));
            assertEquals(Blackjack.Phase.SETTLED, t.phase());
            for (BlackjackTable.Seat s : t.seats()) {
                staked += bet;
                net += s.totalReturn() - s.totalWagered();
            }
        }
        double edge = -net / (double) staked;
        assertTrue(Math.abs(edge - 0.0043) < 0.004, "edge " + edge);
    }

    /** Seats take turns, and nobody can act out of turn. */
    @Test
    void seatsPlayInOrder() {
        BlackjackTable t = new BlackjackTable(new Blackjack.Rules(), new SplittableRandom(3));
        for (int round = 0; round < 2000; round++) {
            t.deal(new long[]{10, 10});
            for (int s = 0; s < 2; s++) if (t.awaitingInsurance(s)) t.act(s, Blackjack.Action.NO_INSURANCE);
            int lastTurn = 0;
            while (t.phase() == Blackjack.Phase.PLAYING) {
                int turn = t.turn();
                assertTrue(turn >= lastTurn);
                assertTrue(!t.canAct(1 - turn, Blackjack.Action.STAND));
                lastTurn = turn;
                t.act(turn, Blackjack.Action.STAND);
            }
            for (BlackjackTable.Seat s : t.seats()) assertTrue(s.done());
        }
    }
}
