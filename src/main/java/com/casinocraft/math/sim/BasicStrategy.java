package com.casinocraft.math.sim;

import com.casinocraft.math.Blackjack;
import com.casinocraft.math.Card;

/** Multi-deck blackjack basic strategy (double after split, late surrender, S17 or H17). */
public final class BasicStrategy {
    private BasicStrategy() {}

    public static Blackjack.Action decide(Blackjack bj) {
        return decide(bj.current(), bj.dealerCards().get(0), bj.rules(), bj::canAct);
    }

    /** The play for the turn seat's current hand at a shared table. */
    public static Blackjack.Action decide(com.casinocraft.math.BlackjackTable t) {
        return decide(t.current(), t.dealerCards().get(0), t.rules(), a -> t.canAct(t.turn(), a));
    }

    public static Blackjack.Action decide(Blackjack.Hand h, int upCard, Blackjack.Rules rules,
                                          java.util.function.Predicate<Blackjack.Action> can) {
        int up = Card.pipValue(upCard);
        if (up == 1) up = 11;
        boolean h17 = rules.dealerHitsSoft17;
        int total = h.total();
        boolean soft = h.soft();
        boolean canDouble = can.test(Blackjack.Action.DOUBLE);
        boolean canSplit = can.test(Blackjack.Action.SPLIT);
        boolean canSurrender = can.test(Blackjack.Action.SURRENDER);

        if (canSplit) {
            int p = Card.pipValue(h.cards.get(0));
            boolean split = switch (p) {
                case 1 -> true;
                case 10 -> false;
                case 9 -> up != 7 && up != 10 && up != 11;
                case 8 -> true;
                case 7 -> up <= 7;
                case 6 -> up <= 6;
                case 5 -> false;
                case 4 -> up == 5 || up == 6;
                default -> up <= 7; // 2s and 3s
            };
            if (p == 8 && up == 11 && h17 && canSurrender) return Blackjack.Action.SURRENDER;
            if (split) return Blackjack.Action.SPLIT;
        }

        if (canSurrender && !soft) {
            if (total == 16 && (up >= 9)) return Blackjack.Action.SURRENDER;
            if (total == 15 && (up == 10 || (h17 && up == 11))) return Blackjack.Action.SURRENDER;
            if (total == 17 && h17 && up == 11) return Blackjack.Action.SURRENDER;
        }

        if (soft) {
            switch (total) {
                case 21, 20: return Blackjack.Action.STAND;
                case 19:
                    if (h17 && up == 6 && canDouble) return Blackjack.Action.DOUBLE;
                    return Blackjack.Action.STAND;
                case 18:
                    if (canDouble && (up >= 3 && up <= 6 || (h17 && up == 2))) return Blackjack.Action.DOUBLE;
                    if (up <= 8) return Blackjack.Action.STAND;
                    return Blackjack.Action.HIT;
                case 17:
                    if (canDouble && up >= 3 && up <= 6) return Blackjack.Action.DOUBLE;
                    return Blackjack.Action.HIT;
                case 16, 15:
                    if (canDouble && up >= 4 && up <= 6) return Blackjack.Action.DOUBLE;
                    return Blackjack.Action.HIT;
                default:
                    if (canDouble && up >= 5 && up <= 6) return Blackjack.Action.DOUBLE;
                    return Blackjack.Action.HIT;
            }
        }

        if (total >= 17) return Blackjack.Action.STAND;
        if (total >= 13) return up <= 6 ? Blackjack.Action.STAND : Blackjack.Action.HIT;
        if (total == 12) return up >= 4 && up <= 6 ? Blackjack.Action.STAND : Blackjack.Action.HIT;
        if (total == 11) {
            if (canDouble && (up != 11 || h17)) return Blackjack.Action.DOUBLE;
            return Blackjack.Action.HIT;
        }
        if (total == 10) return canDouble && up <= 9 ? Blackjack.Action.DOUBLE : Blackjack.Action.HIT;
        if (total == 9) return canDouble && up >= 3 && up <= 6 ? Blackjack.Action.DOUBLE : Blackjack.Action.HIT;
        return Blackjack.Action.HIT;
    }
}
