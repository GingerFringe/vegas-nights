package com.casinocraft.game;

/** A rejected action; its message is shown to the player. */
public class GameError extends RuntimeException {
    public GameError(String message) {
        super(message, null, false, false);
    }
}
