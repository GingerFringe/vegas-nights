package com.casinocraft.math;

/**
 * An immutable playing card encoded as a single int: id = (rank - 2) * 4 + suit.
 * Rank runs 2..14 (11 = Jack, 12 = Queen, 13 = King, 14 = Ace); suit runs 0..3
 * (0 = clubs, 1 = diamonds, 2 = hearts, 3 = spades).
 */
public final class Card {
    public static final String RANKS = "23456789TJQKA";
    public static final String SUITS = "cdhs";

    private Card() {}

    public static int of(int rank, int suit) {
        return (rank - 2) * 4 + suit;
    }

    public static int rank(int card) {
        return card / 4 + 2;
    }

    public static int suit(int card) {
        return card % 4;
    }

    /** Blackjack/baccarat face value with ace as 1 and tens/faces as 10. */
    public static int pipValue(int card) {
        int r = rank(card);
        if (r == 14) return 1;
        return Math.min(r, 10);
    }

    public static boolean isRed(int card) {
        int s = suit(card);
        return s == 1 || s == 2;
    }

    public static String name(int card) {
        return "" + RANKS.charAt(rank(card) - 2) + SUITS.charAt(suit(card));
    }

    public static int parse(String s) {
        return of(RANKS.indexOf(Character.toUpperCase(s.charAt(0))) + 2, SUITS.indexOf(Character.toLowerCase(s.charAt(1))));
    }
}
