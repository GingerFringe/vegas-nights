package com.casinocraft;

import java.util.Locale;

/** Every casino block and the screen it opens. */
public enum GameType {
    SLOTS("Slot Machine", Shape.MACHINE),
    BLACKJACK("Blackjack Table", Shape.TABLE),
    ROULETTE("Roulette Table", Shape.TABLE),
    BACCARAT("Baccarat Table", Shape.TABLE),
    THREE_CARD_POKER("Three Card Poker Table", Shape.TABLE),
    CRAPS("Craps Table", Shape.TABLE),
    CRAPLESS_CRAPS("Crapless Craps Table", Shape.TABLE),
    VIDEO_POKER("Video Poker Machine", Shape.MACHINE),
    BIG_SIX("Big Six Wheel", Shape.WHEEL),
    KENO("Keno Terminal", Shape.MACHINE),
    CASHIER("Cashier Cage", Shape.COUNTER),
    HORSE_RACING("Horse Racing Terminal", Shape.MACHINE),
    CAR_RACING("Race Car Terminal", Shape.MACHINE);

    public enum Shape { TABLE, MACHINE, WHEEL, COUNTER }

    public final String displayName;
    public final Shape shape;

    GameType(String displayName, Shape shape) {
        this.displayName = displayName;
        this.shape = shape;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static GameType byId(String id) {
        for (GameType t : values()) if (t.id().equals(id)) return t;
        return null;
    }
}
