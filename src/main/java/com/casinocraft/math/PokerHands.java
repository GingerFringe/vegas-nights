package com.casinocraft.math;

import java.util.Arrays;

/** Poker hand classification for five-card (video poker) and three-card hands. */
public final class PokerHands {
    private PokerHands() {}

    // Five-card categories, best first.
    public enum Five {
        ROYAL_FLUSH, STRAIGHT_FLUSH, FOUR_OF_A_KIND, FULL_HOUSE, FLUSH, STRAIGHT,
        THREE_OF_A_KIND, TWO_PAIR, JACKS_OR_BETTER, LOW_PAIR, NOTHING
    }

    public static Five classifyFive(int[] hand) {
        int[] counts = new int[15];
        boolean flush = true;
        int suit = Card.suit(hand[0]);
        for (int c : hand) {
            counts[Card.rank(c)]++;
            if (Card.suit(c) != suit) flush = false;
        }
        int pairs = 0, trips = 0, quads = 0, highPair = 0, distinct = 0;
        for (int r = 2; r <= 14; r++) {
            if (counts[r] > 0) distinct++;
            if (counts[r] == 2) { pairs++; if (r >= 11) highPair++; }
            if (counts[r] == 3) trips++;
            if (counts[r] == 4) quads++;
        }
        boolean straight = false;
        boolean royal = false;
        if (distinct == 5) {
            int lo = 15, hi = 0;
            for (int c : hand) { lo = Math.min(lo, Card.rank(c)); hi = Math.max(hi, Card.rank(c)); }
            if (hi - lo == 4) straight = true;
            if (counts[14] == 1 && counts[2] == 1 && counts[3] == 1 && counts[4] == 1 && counts[5] == 1) straight = true;
            royal = lo == 10 && hi == 14;
        }
        if (straight && flush) return royal ? Five.ROYAL_FLUSH : Five.STRAIGHT_FLUSH;
        if (quads > 0) return Five.FOUR_OF_A_KIND;
        if (trips > 0 && pairs > 0) return Five.FULL_HOUSE;
        if (flush) return Five.FLUSH;
        if (straight) return Five.STRAIGHT;
        if (trips > 0) return Five.THREE_OF_A_KIND;
        if (pairs == 2) return Five.TWO_PAIR;
        if (highPair == 1) return Five.JACKS_OR_BETTER;
        if (pairs == 1) return Five.LOW_PAIR;
        return Five.NOTHING;
    }

    // Three-card categories, best first.
    public enum Three { STRAIGHT_FLUSH, THREE_OF_A_KIND, STRAIGHT, FLUSH, PAIR, HIGH_CARD }

    /**
     * Scores a three-card hand: higher score is a better hand. The category is
     * score / 1_000_000 (5 = straight flush ... 0 = high card).
     */
    public static int scoreThree(int[] hand) {
        int[] r = {Card.rank(hand[0]), Card.rank(hand[1]), Card.rank(hand[2])};
        Arrays.sort(r);
        boolean flush = Card.suit(hand[0]) == Card.suit(hand[1]) && Card.suit(hand[1]) == Card.suit(hand[2]);
        boolean straight = false;
        int straightHigh = 0;
        if (r[0] != r[1] && r[1] != r[2]) {
            if (r[2] - r[0] == 2) { straight = true; straightHigh = r[2]; }
            if (r[0] == 2 && r[1] == 3 && r[2] == 14) { straight = true; straightHigh = 3; }
        }
        int cat;
        int tiebreak;
        if (straight && flush) { cat = 5; tiebreak = straightHigh; }
        else if (r[0] == r[2]) { cat = 4; tiebreak = r[0]; }
        else if (straight) { cat = 3; tiebreak = straightHigh; }
        else if (flush) { cat = 2; tiebreak = r[2] * 225 + r[1] * 15 + r[0]; }
        else if (r[0] == r[1] || r[1] == r[2]) {
            cat = 1;
            int pair = r[1];
            int kicker = r[0] == r[1] ? r[2] : r[0];
            tiebreak = pair * 15 + kicker;
        } else { cat = 0; tiebreak = r[2] * 225 + r[1] * 15 + r[0]; }
        return cat * 1_000_000 + tiebreak;
    }

    public static Three categoryThree(int score) {
        return switch (score / 1_000_000) {
            case 5 -> Three.STRAIGHT_FLUSH;
            case 4 -> Three.THREE_OF_A_KIND;
            case 3 -> Three.STRAIGHT;
            case 2 -> Three.FLUSH;
            case 1 -> Three.PAIR;
            default -> Three.HIGH_CARD;
        };
    }
}
