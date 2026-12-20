package com.casinocraft.math;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * One seat of blackjack against the dealer. Bets are deducted by the caller when placed:
 * {@link #deal(long)} for the main bet, and {@link #extraCost(Action)} before doubling,
 * splitting or insuring. When the round settles, {@link #totalReturn()} is what the
 * player gets back (stakes included).
 */
public final class Blackjack {

    public static final class Rules {
        public int decks = 6;
        public boolean dealerHitsSoft17 = false;
        public double blackjackPays = 1.5;
        public boolean doubleAfterSplit = true;
        public boolean doubleAnyTwo = true;
        public int maxHands = 4;
        public boolean resplitAces = false;
        public boolean hitSplitAces = false;
        public boolean lateSurrender = true;
        public boolean insurance = true;
        public double penetration = 0.75;
    }

    public enum Phase { BETTING, INSURANCE, PLAYING, SETTLED }

    public enum Action { HIT, STAND, DOUBLE, SPLIT, SURRENDER, INSURE, NO_INSURANCE }

    public enum Outcome { NONE, WIN, BLACKJACK, PUSH, LOSE, BUST, SURRENDER }

    public static final class Hand {
        public final List<Integer> cards = new ArrayList<>();
        public long bet;
        public boolean doubled;
        public boolean done;
        public boolean fromSplit;
        public boolean splitAces;
        public Outcome outcome = Outcome.NONE;
        public long returned;

        public int total() { return Blackjack.total(cards); }
        public boolean soft() { return Blackjack.isSoft(cards); }
        public boolean isBlackjack() { return cards.size() == 2 && total() == 21 && !fromSplit; }
    }

    private final Rules rules;
    private final Shoe shoe;
    private final List<Hand> hands = new ArrayList<>();
    private final List<Integer> dealer = new ArrayList<>();
    private Phase phase = Phase.BETTING;
    private int active;
    private long insuranceBet;
    private long insuranceReturn;
    private boolean surrenderAllowedNow;

    public Blackjack(Rules rules, RandomGenerator rng) {
        this.rules = rules;
        this.shoe = new Shoe(rules.decks, rules.penetration, rng);
    }

    public static int total(List<Integer> cards) {
        int t = 0;
        boolean ace = false;
        for (int c : cards) {
            int v = Card.pipValue(c);
            t += v;
            if (v == 1) ace = true;
        }
        if (ace && t + 10 <= 21) t += 10;
        return t;
    }

    public static boolean isSoft(List<Integer> cards) {
        int t = 0;
        boolean ace = false;
        for (int c : cards) {
            int v = Card.pipValue(c);
            t += v;
            if (v == 1) ace = true;
        }
        return ace && t + 10 <= 21;
    }

    public Rules rules() { return rules; }
    public Phase phase() { return phase; }
    public List<Hand> hands() { return hands; }
    public List<Integer> dealerCards() { return dealer; }
    public int activeHand() { return active; }
    public long insuranceBet() { return insuranceBet; }
    public int shoeRemaining() { return shoe.remaining(); }

    /** Starts a round with the given (already deducted) bet. */
    public void deal(long bet) {
        if (phase != Phase.BETTING && phase != Phase.SETTLED) throw new IllegalStateException("round in progress");
        shoe.prepareRound();
        hands.clear();
        dealer.clear();
        insuranceBet = 0;
        insuranceReturn = 0;
        active = 0;
        Hand h = new Hand();
        h.bet = bet;
        hands.add(h);
        h.cards.add(shoe.draw());
        dealer.add(shoe.draw());
        h.cards.add(shoe.draw());
        dealer.add(shoe.draw());
        surrenderAllowedNow = rules.lateSurrender;
        if (Card.pipValue(dealer.get(0)) == 1 && rules.insurance) {
            phase = Phase.INSURANCE;
        } else {
            afterPeek();
        }
    }

    private void afterPeek() {
        int up = Card.pipValue(dealer.get(0));
        boolean dealerBj = total(dealer) == 21;
        // Dealer peeks under aces and tens (American hole-card rules).
        if ((up == 1 || up == 10) && dealerBj) {
            settle();
            return;
        }
        if (hands.get(0).isBlackjack()) {
            settle();
            return;
        }
        phase = Phase.PLAYING;
    }

    /** Extra stake the action needs, to be deducted before calling {@link #act}. */
    public long extraCost(Action a) {
        return switch (a) {
            case DOUBLE, SPLIT -> current().bet;
            case INSURE -> hands.get(0).bet / 2;
            default -> 0;
        };
    }

    public Hand current() {
        return hands.get(active);
    }

    public boolean canAct(Action a) {
        if (phase == Phase.INSURANCE) return a == Action.INSURE || a == Action.NO_INSURANCE;
        if (phase != Phase.PLAYING) return false;
        Hand h = current();
        return switch (a) {
            case HIT -> !h.splitAces || rules.hitSplitAces;
            case STAND -> true;
            case DOUBLE -> h.cards.size() == 2 && (!h.fromSplit || rules.doubleAfterSplit) && (!h.splitAces || rules.hitSplitAces)
                    && (rules.doubleAnyTwo || (h.total() >= 9 && h.total() <= 11 && !h.soft()));
            case SPLIT -> h.cards.size() == 2 && hands.size() < rules.maxHands
                    && Card.pipValue(h.cards.get(0)) == Card.pipValue(h.cards.get(1))
                    && (!h.splitAces || rules.resplitAces);
            case SURRENDER -> surrenderAllowedNow && hands.size() == 1 && h.cards.size() == 2;
            default -> false;
        };
    }

    /** Applies an action. Any extra stake must already have been taken from the player. */
    public void act(Action a) {
        if (!canAct(a)) throw new IllegalStateException("action not allowed: " + a);
        if (phase == Phase.INSURANCE) {
            if (a == Action.INSURE) insuranceBet = hands.get(0).bet / 2;
            afterPeek();
            return;
        }
        Hand h = current();
        switch (a) {
            case HIT -> {
                h.cards.add(shoe.draw());
                if (h.total() >= 21) h.done = true;
            }
            case STAND -> h.done = true;
            case DOUBLE -> {
                h.bet *= 2;
                h.doubled = true;
                h.cards.add(shoe.draw());
                h.done = true;
            }
            case SPLIT -> {
                Hand n = new Hand();
                n.bet = h.bet;
                n.fromSplit = true;
                h.fromSplit = true;
                boolean aces = Card.pipValue(h.cards.get(0)) == 1;
                n.splitAces = aces;
                h.splitAces = aces;
                n.cards.add(h.cards.remove(1));
                h.cards.add(shoe.draw());
                n.cards.add(shoe.draw());
                hands.add(active + 1, n);
                if (aces && !rules.hitSplitAces) {
                    h.done = true;
                    n.done = true;
                } else {
                    if (h.total() == 21) h.done = true;
                    if (n.total() == 21) n.done = true;
                }
            }
            case SURRENDER -> {
                h.outcome = Outcome.SURRENDER;
                h.done = true;
            }
            default -> {}
        }
        surrenderAllowedNow = false;
        advance();
    }

    private void advance() {
        while (active < hands.size() && hands.get(active).done) active++;
        if (active >= hands.size()) {
            active = hands.size() - 1;
            finishDealer();
        }
    }

    private void finishDealer() {
        boolean anyLive = false;
        for (Hand h : hands) if (h.outcome != Outcome.SURRENDER && h.total() <= 21) anyLive = true;
        if (anyLive) {
            while (true) {
                int t = total(dealer);
                if (t < 17 || (t == 17 && rules.dealerHitsSoft17 && isSoft(dealer))) dealer.add(shoe.draw());
                else break;
            }
        }
        settle();
    }

    private void settle() {
        int d = total(dealer);
        boolean dealerBj = dealer.size() == 2 && d == 21;
        if (insuranceBet > 0) insuranceReturn = dealerBj ? insuranceBet * 3 : 0;
        for (Hand h : hands) {
            if (h.outcome == Outcome.SURRENDER) {
                h.returned = h.bet - Payout.commission(h.bet, 0.5);
                continue;
            }
            int t = h.total();
            if (h.isBlackjack()) {
                if (dealerBj) { h.outcome = Outcome.PUSH; h.returned = h.bet; }
                else { h.outcome = Outcome.BLACKJACK; h.returned = h.bet + Payout.times(h.bet, rules.blackjackPays); }
            } else if (t > 21) {
                h.outcome = Outcome.BUST;
            } else if (dealerBj) {
                h.outcome = Outcome.LOSE;
            } else if (d > 21 || t > d) {
                h.outcome = Outcome.WIN; h.returned = h.bet * 2;
            } else if (t == d) {
                h.outcome = Outcome.PUSH; h.returned = h.bet;
            } else {
                h.outcome = Outcome.LOSE;
            }
        }
        phase = Phase.SETTLED;
    }

    public long totalReturn() {
        if (phase != Phase.SETTLED) return 0;
        long r = insuranceReturn;
        for (Hand h : hands) r += h.returned;
        return r;
    }

    public long totalWagered() {
        long r = insuranceBet;
        for (Hand h : hands) r += h.bet;
        return r;
    }

    /** Finishes the round by standing on every remaining hand (used if a player walks away). */
    public void standAll() {
        if (phase == Phase.INSURANCE) act(Action.NO_INSURANCE);
        while (phase == Phase.PLAYING) act(Action.STAND);
    }
}
