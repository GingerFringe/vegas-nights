package com.casinocraft.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PokerHandsTest {
    private static int c(int rank, int suit) {
        return Card.of(rank, suit);
    }

    @Test
    void fiveCardCategories() {
        assertEquals(PokerHands.Five.ROYAL_FLUSH, PokerHands.classifyFive(new int[]{c(10, 0), c(11, 0), c(12, 0), c(13, 0), c(14, 0)}));
        assertEquals(PokerHands.Five.STRAIGHT_FLUSH, PokerHands.classifyFive(new int[]{c(14, 1), c(2, 1), c(3, 1), c(4, 1), c(5, 1)}));
        assertEquals(PokerHands.Five.FOUR_OF_A_KIND, PokerHands.classifyFive(new int[]{c(9, 0), c(9, 1), c(9, 2), c(9, 3), c(5, 1)}));
        assertEquals(PokerHands.Five.FULL_HOUSE, PokerHands.classifyFive(new int[]{c(9, 0), c(9, 1), c(9, 2), c(5, 3), c(5, 1)}));
        assertEquals(PokerHands.Five.FLUSH, PokerHands.classifyFive(new int[]{c(2, 2), c(7, 2), c(9, 2), c(11, 2), c(13, 2)}));
        assertEquals(PokerHands.Five.STRAIGHT, PokerHands.classifyFive(new int[]{c(6, 0), c(7, 1), c(8, 2), c(9, 3), c(10, 0)}));
        assertEquals(PokerHands.Five.THREE_OF_A_KIND, PokerHands.classifyFive(new int[]{c(4, 0), c(4, 1), c(4, 2), c(9, 3), c(10, 0)}));
        assertEquals(PokerHands.Five.TWO_PAIR, PokerHands.classifyFive(new int[]{c(4, 0), c(4, 1), c(9, 2), c(9, 3), c(10, 0)}));
        assertEquals(PokerHands.Five.JACKS_OR_BETTER, PokerHands.classifyFive(new int[]{c(11, 0), c(11, 1), c(3, 2), c(9, 3), c(6, 0)}));
        assertEquals(PokerHands.Five.LOW_PAIR, PokerHands.classifyFive(new int[]{c(10, 0), c(10, 1), c(3, 2), c(9, 3), c(6, 0)}));
        assertEquals(PokerHands.Five.NOTHING, PokerHands.classifyFive(new int[]{c(2, 0), c(5, 1), c(8, 2), c(11, 3), c(13, 0)}));
    }

    @Test
    void threeCardOrdering() {
        int sf = PokerHands.scoreThree(new int[]{c(4, 0), c(5, 0), c(6, 0)});
        int trips = PokerHands.scoreThree(new int[]{c(14, 0), c(14, 1), c(14, 2)});
        int straight = PokerHands.scoreThree(new int[]{c(14, 0), c(2, 1), c(3, 2)});
        int flush = PokerHands.scoreThree(new int[]{c(2, 3), c(9, 3), c(13, 3)});
        int pair = PokerHands.scoreThree(new int[]{c(7, 0), c(7, 1), c(2, 2)});
        int high = PokerHands.scoreThree(new int[]{c(12, 0), c(6, 1), c(4, 2)});
        assertTrue(sf > trips && trips > straight && straight > flush && flush > pair && pair > high);
        assertEquals(PokerHands.Three.STRAIGHT, PokerHands.categoryThree(straight));
    }
}
