package com.casinocraft.math;

/** Integer money helpers. All rounding goes in the house's favour, as at a real table. */
public final class Payout {
    private Payout() {}

    /** Winnings for a bet at odds num:den, rounded down. */
    public static long odds(long bet, double num, double den) {
        return (long) Math.floor(bet * num / den + 1e-9);
    }

    /** Winnings for a bet at a decimal multiplier, rounded down. */
    public static long times(long bet, double mult) {
        return (long) Math.floor(bet * mult + 1e-9);
    }

    /** A commission charged on winnings, rounded up. */
    public static long commission(long winnings, double rate) {
        return (long) Math.ceil(winnings * rate - 1e-9);
    }
}
