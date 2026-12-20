package com.casinocraft.config;

import com.casinocraft.math.*;

import java.util.LinkedHashMap;
import java.util.Map;

/** Fills in missing sections and clamps values so a hand-edited config can never break a game. */
final class ConfigValidator {
    private ConfigValidator() {}

    static double clamp(double v, double lo, double hi) {
        if (Double.isNaN(v)) return lo;
        return Math.max(lo, Math.min(hi, v));
    }

    static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    static CasinoConfig sanitize(CasinoConfig c) {
        if (c.currency == null) c.currency = CasinoConfig.defaultCurrency();
        Map<String, Long> cur = new LinkedHashMap<>();
        c.currency.forEach((k, v) -> {
            if (k != null && v != null && v > 0) cur.put(k, Math.min(v, 1_000_000_000L));
        });
        c.currency = cur;

        if (c.general == null) c.general = new CasinoConfig.General();
        CasinoConfig.General g = c.general;
        g.startingCredits = Math.max(0, Math.min(g.startingCredits, 1_000_000_000L));
        g.intoxicationDuration = clamp(g.intoxicationDuration, 0.1, 10);
        g.gunDamage = clamp(g.gunDamage, 0, 10);
        g.shopPriceMultiplier = clamp(g.shopPriceMultiplier, 0, 100);
        if (c.permissions == null) c.permissions = new CasinoConfig.Permissions();
        if (c.boss == null) c.boss = new CasinoConfig.Boss();
        c.boss.buyIn = Math.max(0, Math.min(c.boss.buyIn, 1_000_000_000L));
        c.boss.cooldownMinutes = clamp(c.boss.cooldownMinutes, 0, 24 * 60);
        c.boss.rewardChips = Math.max(0, Math.min(c.boss.rewardChips, 100_000_000L));
        if (c.heist == null) c.heist = new CasinoConfig.Heist();
        c.heist.drillSeconds = clamp(c.heist.drillSeconds, 10, 600);
        c.heist.cooldownMinutes = clamp(c.heist.cooldownMinutes, 0, 24 * 60);
        c.heist.cashReward = Math.max(0, Math.min(c.heist.cashReward, 100_000_000L));
        c.heist.waveSeconds = clamp(c.heist.waveSeconds, 5, 120);
        if (c.combat == null) c.combat = new CasinoConfig.Combat();
        if (c.crowd == null) c.crowd = new CasinoConfig.Crowd();
        c.combat.enemyHealth = clamp(c.combat.enemyHealth, 0.1, 10);
        c.combat.enemyDamage = clamp(c.combat.enemyDamage, 0.0, 10);
        c.combat.maxPolicePerPlayer = clamp(c.combat.maxPolicePerPlayer, 0, 12);
        c.combat.policeEverySeconds = clamp(c.combat.policeEverySeconds, 5, 600);
        c.crowd.density = clamp(c.crowd.density, 0, 1);
        c.crowd.walkers = clamp(c.crowd.walkers, 0, 1);
        c.crowd.seated = clamp(c.crowd.seated, 0, 1);
        c.crowd.gamblers = clamp(c.crowd.gamblers, 0, 1);
        if (c.loans == null) c.loans = new CasinoConfig.Loans();
        if (c.loans.amounts == null || c.loans.amounts.length == 0) c.loans.amounts = new CasinoConfig.Loans().amounts;
        c.loans.amounts = java.util.Arrays.stream(c.loans.amounts).map(v -> Math.max(1, Math.min(v, 1_000_000_000L))).limit(6).toArray();
        c.loans.interestPercent = clamp(c.loans.interestPercent, 0, 1000);
        c.loans.dueDays = clamp(c.loans.dueDays, 1, 100);
        c.loans.lateFeePercentPerDay = clamp(c.loans.lateFeePercentPerDay, 0, 1000);
        if (c.lottery == null) c.lottery = new CasinoConfig.Lottery();
        c.lottery.daysBetweenTickets = clamp(c.lottery.daysBetweenTickets, 1, 100);
        var lo = c.lottery.odds == null ? (c.lottery.odds = new com.casinocraft.math.ScratchOff.Rules()) : c.lottery.odds;
        var lottoDefault = new com.casinocraft.math.ScratchOff.Rules();
        int n = com.casinocraft.math.ScratchOff.SYMBOLS.length;
        if (lo.prizes == null || lo.prizes.length != n) lo.prizes = lottoDefault.prizes;
        if (lo.chances == null || lo.chances.length != n) lo.chances = lottoDefault.chances;
        for (int i = 0; i < n; i++) {
            lo.prizes[i] = Math.max(0, Math.min(lo.prizes[i], 100_000_000L));
            lo.chances[i] = clamp(lo.chances[i], 0, 1);
        }
        double chanceSum = java.util.Arrays.stream(lo.chances).sum();
        if (chanceSum > 1) for (int i = 0; i < n; i++) lo.chances[i] /= chanceSum;
        if (c.prices == null) c.prices = CasinoConfig.defaultPrices();
        if (c.configVersion < 3) {
            // 2.2: shops are paid in cash and guns cost 50% more. Raise gun prices still at the old defaults.
            Map<String, Long> old = Map.of("casinocraft:pistol", 500L, "casinocraft:revolver", 750L, "casinocraft:smg", 1000L,
                    "casinocraft:shotgun", 1000L, "casinocraft:assault_rifle", 2500L, "casinocraft:sniper_rifle", 5000L);
            old.forEach((k, v) -> {
                if (v.equals(c.prices.get(k))) c.prices.put(k, Math.round(v * 1.5));
            });
        }
        if (c.configVersion < 4) {
            // 2.4: bank guards come a little more often.
            if (c.heist.waveSeconds == 15) c.heist.waveSeconds = 12;
        }
        if (c.configVersion < 5) {
            // 2.6: a thinner crowd (fewer guests who only stand or sit around).
            if (c.crowd.density == 0.5) c.crowd.density = 0.42;
        }
        c.configVersion = CasinoConfig.VERSION;
        // Every shop item gets a price: saved values win, new items get their default, and
        // prices for items that no longer exist are dropped.
        Map<String, Long> prices = new LinkedHashMap<>(CasinoConfig.defaultPrices());
        Map<String, Long> saved = c.prices;
        prices.replaceAll((k, def) -> {
            Long v = saved.get(k);
            return v == null || v < 0 ? def : Math.min(v, 1_000_000_000L);
        });
        c.prices = prices;

        if (c.odds == null) c.odds = new OddsConfig();
        OddsConfig o = c.odds;
        o.minBet = Math.max(1, o.minBet);
        o.maxBet = Math.max(o.minBet, Math.min(o.maxBet, 1_000_000_000L));
        o.highLimitMinBet = Math.max(1, Math.min(o.highLimitMinBet, 1_000_000_000L));
        o.highLimitMaxBet = Math.max(o.highLimitMinBet, Math.min(o.highLimitMaxBet, 1_000_000_000L));
        o.highLimitEntry = Math.max(0, Math.min(o.highLimitEntry, 1_000_000_000_000L));

        if (o.racing == null) o.racing = new com.casinocraft.math.Racing.Rules();
        var rc = o.racing;
        rc.maxRunners = clamp(rc.maxRunners, 2, com.casinocraft.math.Racing.MAX_RUNNERS);
        rc.minRunners = clamp(rc.minRunners, 2, rc.maxRunners);
        rc.takeoutWin = clamp(rc.takeoutWin, 0, 0.9);
        rc.takeoutPlace = clamp(rc.takeoutPlace, 0, 0.9);
        rc.takeoutShow = clamp(rc.takeoutShow, 0, 0.9);
        rc.takeoutExacta = clamp(rc.takeoutExacta, 0, 0.9);
        rc.spread = clamp(rc.spread, 0, 2);
        rc.minimumPays = clamp(rc.minimumPays, 0, 1);
        if (o.slots == null) o.slots = new Slots.Rules();
        Slots.Rules s = o.slots;
        if (s.weights == null || s.weights.length != 3) s.weights = new Slots.Rules().weights;
        for (int i = 0; i < 3; i++) {
            if (s.weights[i] == null || s.weights[i].length != Slots.SYMBOLS.length) s.weights[i] = new Slots.Rules().weights[i];
            int total = 0;
            for (int j = 0; j < s.weights[i].length; j++) {
                s.weights[i][j] = clamp(s.weights[i][j], 0, 10000);
                total += s.weights[i][j];
            }
            if (total == 0) s.weights[i] = new Slots.Rules().weights[i];
        }
        s.threeDiamonds = clamp(s.threeDiamonds, 0, 100000);
        s.threeSevens = clamp(s.threeSevens, 0, 100000);
        s.threeBells = clamp(s.threeBells, 0, 100000);
        s.threeTripleBars = clamp(s.threeTripleBars, 0, 100000);
        s.threeDoubleBars = clamp(s.threeDoubleBars, 0, 100000);
        s.threeBars = clamp(s.threeBars, 0, 100000);
        s.anyThreeBars = clamp(s.anyThreeBars, 0, 100000);
        s.threeCherries = clamp(s.threeCherries, 0, 100000);
        s.twoCherries = clamp(s.twoCherries, 0, 100000);
        s.oneCherry = clamp(s.oneCherry, 0, 100000);

        if (o.blackjack == null) o.blackjack = new Blackjack.Rules();
        Blackjack.Rules bj = o.blackjack;
        bj.decks = clamp(bj.decks, 1, 8);
        bj.blackjackPays = clamp(bj.blackjackPays, 1, 2);
        bj.maxHands = clamp(bj.maxHands, 1, 4);
        bj.penetration = clamp(bj.penetration, 0.25, 0.9);

        if (o.roulette == null) o.roulette = new Roulette.Rules();
        o.roulette.zeros = clamp(o.roulette.zeros, 1, 3);

        if (o.baccarat == null) o.baccarat = new Baccarat.Rules();
        Baccarat.Rules b = o.baccarat;
        b.decks = clamp(b.decks, 1, 8);
        b.bankerCommission = clamp(b.bankerCommission, 0, 0.5);
        b.tiePays = clamp(b.tiePays, 0, 100);
        b.pairPays = clamp(b.pairPays, 0, 100);
        b.penetration = clamp(b.penetration, 0.25, 0.9);

        if (o.threeCardPoker == null) o.threeCardPoker = new ThreeCardPoker.Rules();
        ThreeCardPoker.Rules t = o.threeCardPoker;
        t.anteBonusStraightFlush = clamp(t.anteBonusStraightFlush, 0, 1000);
        t.anteBonusTrips = clamp(t.anteBonusTrips, 0, 1000);
        t.anteBonusStraight = clamp(t.anteBonusStraight, 0, 1000);
        t.pairPlusStraightFlush = clamp(t.pairPlusStraightFlush, 0, 1000);
        t.pairPlusTrips = clamp(t.pairPlusTrips, 0, 1000);
        t.pairPlusStraight = clamp(t.pairPlusStraight, 0, 1000);
        t.pairPlusFlush = clamp(t.pairPlusFlush, 0, 1000);
        t.pairPlusPair = clamp(t.pairPlusPair, 0, 1000);

        if (o.craps == null) o.craps = new Craps.Rules();
        if (o.craplessCraps == null) o.craplessCraps = new Craps.Rules();
        for (Craps.Rules r : new Craps.Rules[]{o.craps, o.craplessCraps}) {
            r.oddsMultiple = clamp(r.oddsMultiple, 0, 100);
            r.fieldPays2 = clamp(r.fieldPays2, 1, 100);
            r.fieldPays12 = clamp(r.fieldPays12, 1, 100);
            r.any7Pays = clamp(r.any7Pays, 0, 100);
            r.anyCrapsPays = clamp(r.anyCrapsPays, 0, 100);
            r.yoPays = clamp(r.yoPays, 0, 100);
            r.hard4and10Pays = clamp(r.hard4and10Pays, 0, 100);
            r.hard6and8Pays = clamp(r.hard6and8Pays, 0, 100);
        }

        if (o.videoPoker == null) o.videoPoker = new VideoPoker.Rules();
        VideoPoker.Rules v = o.videoPoker;
        v.maxCoins = clamp(v.maxCoins, 1, 10);
        v.royalFlush = clamp(v.royalFlush, 0, 10000);
        v.royalFlushMaxCoins = clamp(v.royalFlushMaxCoins, 0, 10000);
        v.straightFlush = clamp(v.straightFlush, 0, 10000);
        v.fourOfAKind = clamp(v.fourOfAKind, 0, 10000);
        v.fullHouse = clamp(v.fullHouse, 0, 10000);
        v.flush = clamp(v.flush, 0, 10000);
        v.straight = clamp(v.straight, 0, 10000);
        v.threeOfAKind = clamp(v.threeOfAKind, 0, 10000);
        v.twoPair = clamp(v.twoPair, 0, 10000);
        v.jacksOrBetter = clamp(v.jacksOrBetter, 0, 10000);

        if (o.bigSix == null) o.bigSix = new BigSix.Rules();
        BigSix.Rules bs = o.bigSix;
        BigSix.Rules bsd = new BigSix.Rules();
        if (bs.symbols == null || bs.segments == null || bs.pays == null
                || bs.symbols.length != bsd.symbols.length || bs.segments.length != bsd.segments.length || bs.pays.length != bsd.pays.length) {
            o.bigSix = bs = bsd;
        }
        int segs = 0;
        for (int i = 0; i < bs.segments.length; i++) {
            bs.segments[i] = clamp(bs.segments[i], 0, 100);
            bs.pays[i] = clamp(bs.pays[i], 0, 1000);
            segs += bs.segments[i];
        }
        if (segs == 0) o.bigSix = new BigSix.Rules();

        if (o.keno == null) o.keno = new Keno.Rules();
        Keno.Rules k = o.keno;
        if (k.pays == null || k.pays.length != 11) k.pays = new Keno.Rules().pays;
        for (int i = 1; i <= 10; i++) {
            if (k.pays[i] == null || k.pays[i].length != i + 1) k.pays[i] = new Keno.Rules().pays[i];
            for (int j = 0; j < k.pays[i].length; j++) k.pays[i][j] = clamp(k.pays[i][j], 0, 1_000_000);
        }
        return c;
    }
}
