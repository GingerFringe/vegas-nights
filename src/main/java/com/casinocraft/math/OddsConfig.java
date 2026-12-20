package com.casinocraft.math;

/** Every adjustable rule and payout, grouped per game. Defaults are realistic casino rules. */
public final class OddsConfig {
    public long minBet = 1;
    public long maxBet = 10000;
    /** Bet limits at the tables in high-limit rooms. */
    public long highLimitMinBet = 1000;
    public long highLimitMaxBet = 250000;
    /** Credits (plus chips) a player needs to be let into a high-limit room. */
    public long highLimitEntry = 150000;
    public Slots.Rules slots = new Slots.Rules();
    public Blackjack.Rules blackjack = new Blackjack.Rules();
    public Roulette.Rules roulette = new Roulette.Rules();
    public Baccarat.Rules baccarat = new Baccarat.Rules();
    public ThreeCardPoker.Rules threeCardPoker = new ThreeCardPoker.Rules();
    public Craps.Rules craps = new Craps.Rules();
    public Craps.Rules craplessCraps = new Craps.Rules();
    public VideoPoker.Rules videoPoker = new VideoPoker.Rules();
    public BigSix.Rules bigSix = new BigSix.Rules();
    public Keno.Rules keno = new Keno.Rules();
    public Racing.Rules racing = new Racing.Rules();
}
