package com.casinocraft.math;

import com.casinocraft.math.Blackjack.Action;
import com.casinocraft.math.Blackjack.Hand;
import com.casinocraft.math.Blackjack.Outcome;
import com.casinocraft.math.Blackjack.Phase;
import com.casinocraft.math.Blackjack.Rules;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * A blackjack table with several seats against one dealer and one shoe. Seats play in order;
 * the dealer plays once every seat is done. Same rules and payouts as {@link Blackjack}, which
 * is the single-seat case. Bets are deducted by the caller: the main bets before
 * {@link #deal(long[])}, and {@link #extraCost(int, Action)} before doubling, splitting or insuring.
 */
public final class BlackjackTable {
    public static final class Seat {
        public final List<Hand> hands = new ArrayList<>();
        int active;
        long insuranceBet;
        long insuranceReturn;
        boolean insuranceDecided;
        boolean surrenderAllowed;

        public int activeHand() { return active; }
        public long insuranceBet() { return insuranceBet; }

        public boolean done() {
            for (Hand h : hands) if (!h.done) return false;
            return true;
        }

        public long totalReturn() {
            long r = insuranceReturn;
            for (Hand h : hands) r += h.returned;
            return r;
        }

        public long totalWagered() {
            long r = insuranceBet;
            for (Hand h : hands) r += h.bet;
            return r;
        }

        Hand current() { return hands.get(active); }
    }

    private final Rules rules;
    private final Shoe shoe;
    private final List<Seat> seats = new ArrayList<>();
    private final List<Integer> dealer = new ArrayList<>();
    private Phase phase = Phase.BETTING;
    private int turn;

    public BlackjackTable(Rules rules, RandomGenerator rng) {
        this.rules = rules;
        this.shoe = new Shoe(rules.decks, rules.penetration, rng);
    }

    public Rules rules() { return rules; }
    public Phase phase() { return phase; }
    public List<Seat> seats() { return seats; }
    public Seat seat(int i) { return seats.get(i); }
    public List<Integer> dealerCards() { return dealer; }
    /** The seat whose turn it is while PLAYING. */
    public int turn() { return turn; }
    public Hand current() { return seats.get(turn).current(); }

    /** Starts a round with one seat per (already deducted) bet, in seating order. */
    public void deal(long[] bets) {
        if (phase != Phase.BETTING && phase != Phase.SETTLED) throw new IllegalStateException("round in progress");
        if (bets.length == 0) throw new IllegalArgumentException("no seats");
        shoe.prepareRound();
        seats.clear();
        dealer.clear();
        turn = 0;
        for (long bet : bets) {
            Seat s = new Seat();
            Hand h = new Hand();
            h.bet = bet;
            s.hands.add(h);
            s.surrenderAllowed = rules.lateSurrender;
            seats.add(s);
        }
        for (Seat s : seats) s.hands.get(0).cards.add(shoe.draw());
        dealer.add(shoe.draw());
        for (Seat s : seats) s.hands.get(0).cards.add(shoe.draw());
        dealer.add(shoe.draw());
        if (Card.pipValue(dealer.get(0)) == 1 && rules.insurance) phase = Phase.INSURANCE;
        else afterPeek();
    }

    /** Whether this seat still has to answer the insurance question. */
    public boolean awaitingInsurance(int seat) {
        return phase == Phase.INSURANCE && !seats.get(seat).insuranceDecided;
    }

    public long extraCost(int seat, Action a) {
        Seat s = seats.get(seat);
        return switch (a) {
            case DOUBLE, SPLIT -> s.current().bet;
            case INSURE -> s.hands.get(0).bet / 2;
            default -> 0;
        };
    }

    public boolean canAct(int seat, Action a) {
        if (seat < 0 || seat >= seats.size()) return false;
        Seat s = seats.get(seat);
        if (phase == Phase.INSURANCE) return !s.insuranceDecided && (a == Action.INSURE || a == Action.NO_INSURANCE);
        if (phase != Phase.PLAYING || seat != turn) return false;
        Hand h = s.current();
        return switch (a) {
            case HIT -> !h.splitAces || rules.hitSplitAces;
            case STAND -> true;
            case DOUBLE -> h.cards.size() == 2 && (!h.fromSplit || rules.doubleAfterSplit) && (!h.splitAces || rules.hitSplitAces)
                    && (rules.doubleAnyTwo || (h.total() >= 9 && h.total() <= 11 && !h.soft()));
            case SPLIT -> h.cards.size() == 2 && s.hands.size() < rules.maxHands
                    && Card.pipValue(h.cards.get(0)) == Card.pipValue(h.cards.get(1))
                    && (!h.splitAces || rules.resplitAces);
            case SURRENDER -> s.surrenderAllowed && s.hands.size() == 1 && h.cards.size() == 2;
            default -> false;
        };
    }

    /** Applies an action for a seat. Any extra stake must already have been taken. */
    public void act(int seat, Action a) {
        if (!canAct(seat, a)) throw new IllegalStateException("action not allowed: " + a);
        Seat s = seats.get(seat);
        if (phase == Phase.INSURANCE) {
            if (a == Action.INSURE) s.insuranceBet = s.hands.get(0).bet / 2;
            s.insuranceDecided = true;
            for (Seat o : seats) if (!o.insuranceDecided) return;
            afterPeek();
            return;
        }
        Hand h = s.current();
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
                s.hands.add(s.active + 1, n);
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
        s.surrenderAllowed = false;
        advance();
    }

    /** Stands on every hand of a seat that is still playing (a player who left or ran out of time). */
    public void standSeat(int seat) {
        if (phase == Phase.INSURANCE && !seats.get(seat).insuranceDecided) act(seat, Action.NO_INSURANCE);
        while (phase == Phase.PLAYING && turn == seat) act(seat, Action.STAND);
    }

    private void afterPeek() {
        int up = Card.pipValue(dealer.get(0));
        boolean dealerBj = total(dealer) == 21;
        // Dealer peeks under aces and tens (American hole-card rules).
        if ((up == 1 || up == 10) && dealerBj) {
            for (Seat s : seats) for (Hand h : s.hands) h.done = true;
            settle();
            return;
        }
        for (Seat s : seats) {
            Hand first = s.hands.get(0);
            if (first.isBlackjack()) {
                first.done = true;
                s.surrenderAllowed = false;
            }
        }
        phase = Phase.PLAYING;
        turn = 0;
        advance();
    }

    private void advance() {
        while (turn < seats.size()) {
            Seat s = seats.get(turn);
            while (s.active < s.hands.size() && s.hands.get(s.active).done) s.active++;
            if (s.active < s.hands.size()) return;
            s.active = s.hands.size() - 1;
            turn++;
        }
        turn = seats.size() - 1;
        finishDealer();
    }

    private void finishDealer() {
        boolean anyLive = false;
        for (Seat s : seats)
            for (Hand h : s.hands) if (h.outcome != Outcome.SURRENDER && h.total() <= 21 && !h.isBlackjack()) anyLive = true;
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
        for (Seat s : seats) {
            if (s.insuranceBet > 0) s.insuranceReturn = dealerBj ? s.insuranceBet * 3 : 0;
            for (Hand h : s.hands) {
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
        }
        phase = Phase.SETTLED;
    }

    private static int total(List<Integer> cards) {
        return Blackjack.total(cards);
    }

    private static boolean isSoft(List<Integer> cards) {
        return Blackjack.isSoft(cards);
    }
}
