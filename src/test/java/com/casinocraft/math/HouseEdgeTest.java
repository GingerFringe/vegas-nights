package com.casinocraft.math;

import com.casinocraft.math.sim.HouseEdgeSimulator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HouseEdgeTest {
    @Test
    void everyBetMatchesTheTextbookEdge() {
        List<HouseEdgeSimulator.Result> rs = new HouseEdgeSimulator(new OddsConfig(), 42L, 200_000).runAll();
        assertFalse(rs.isEmpty());
        for (HouseEdgeSimulator.Result r : rs) {
            assertTrue(r.consistent(5), r.game() + " " + r.bet() + ": " + r.edge() + " vs " + r.expected());
            assertTrue(r.edge() > 0, r.game() + " " + r.bet() + " should favour the house");
        }
    }

    @Test
    void slotsAndKenoReturnLessThanTheStake() {
        double slots = Slots.exactReturn(new Slots.Rules());
        assertTrue(slots > 0.90 && slots < 0.99, "slots RTP " + slots);
        Keno.Rules k = new Keno.Rules();
        for (int s = 1; s <= 10; s++) {
            double r = Keno.exactReturn(k, s);
            assertTrue(r > 0.6 && r < 0.95, s + "-spot return " + r);
        }
    }

    @Test
    void payoutsRoundInTheHouseFavour() {
        assertEquals(15, Payout.times(10, 1.5));
        assertEquals(17, Payout.times(7, 2.5)); // 17.5 rounds down
    }
}
