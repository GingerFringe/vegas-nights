package com.casinocraft.math;

import java.util.random.RandomGenerator;

/** A multi-deck shoe with a cut card. Reshuffles automatically when the cut card is reached between rounds. */
public final class Shoe {
    private final int[] cards;
    private final double penetration;
    private final RandomGenerator rng;
    private int pos;

    public Shoe(int decks, double penetration, RandomGenerator rng) {
        this.cards = new int[Math.max(1, decks) * 52];
        for (int i = 0; i < cards.length; i++) cards[i] = i % 52;
        this.penetration = Math.max(0.1, Math.min(0.95, penetration));
        this.rng = rng;
        shuffle();
    }

    public void shuffle() {
        for (int i = cards.length - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int t = cards[i];
            cards[i] = cards[j];
            cards[j] = t;
        }
        pos = 0;
    }

    /** Call between rounds: reshuffles if the cut card has come out. */
    public void prepareRound() {
        if (pos >= cards.length * penetration) shuffle();
    }

    public int draw() {
        if (pos >= cards.length) shuffle();
        return cards[pos++];
    }

    public int size() {
        return cards.length;
    }

    public int remaining() {
        return cards.length - pos;
    }
}
