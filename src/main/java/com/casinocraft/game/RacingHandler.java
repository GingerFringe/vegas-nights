package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.Racing;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * The race book: horse racing at the saloon, race cars at the grand casino. Everyone at a terminal
 * bets on the same race. Bets are one array: win, place and show stakes per runner, then the
 * exacta's first runner, second runner and stake.
 */
public final class RacingHandler extends RoundTable<long[], RacingHandler.Track> {
    static final int N = Racing.MAX_RUNNERS;
    static final int EX_FIRST = 3 * N, EX_SECOND = 3 * N + 1, EX_AMOUNT = 3 * N + 2, LEN = 3 * N + 3;

    private static final String[] HORSES = {"Desert Thunder", "Lucky Spur", "Neon Dancer", "Midnight Ace", "Golden Jackpot",
            "Silver Dollar", "High Roller", "Velvet Storm", "Royal Flush", "Dust Devil", "Copper Canyon", "Sagebrush Sally",
            "Whiskey Run", "Long Shot Larry", "Mesa Moon", "Tumbleweed", "Big Six Betty", "Snake Eyes", "Rattlesnake Rose",
            "Prairie Fire", "Coyote Kid", "Painted Lady", "Sundown Sam", "Iron Horseshoe", "Gold Rush", "Mustang Sally"};
    private static final String[] CARS = {"#7 Venom GT", "#12 Blaze", "#3 Phantom", "#21 Nitro King", "#44 Thunderbolt",
            "#8 Redline", "#15 Apex", "#99 Comet", "#5 Sandstorm", "#27 Turbo Jet", "#11 Quicksilver", "#33 Inferno",
            "#18 Neon Rush", "#64 Jackpot Express", "#2 Ace of Speed", "#77 Lucky Streak", "#9 Velocity", "#50 Desert Storm"};

    static final class Track extends RoundTable.TableState<long[]> {
        Racing.Card card;
        String[] names;
        long raceNo = 1;
        // the race just run, for the animation and results
        Racing.Card lastCard;
        String[] lastNames;
        int[] lastOrder;
        double[] lastTimes;
        long lastSeed;
    }

    private final boolean cars;
    private final Map<UUID, long[]> lastBets = new HashMap<>();

    public RacingHandler(GameType type, boolean cars) {
        super(type);
        this.cars = cars;
    }

    @Override
    protected Track newTable() {
        Track t = new Track();
        newRace(t);
        return t;
    }

    private void newRace(Track t) {
        t.card = Racing.newCard(odds().racing, ServerGames.RNG);
        String[] pool = (cars ? CARS : HORSES).clone();
        // shuffle and take one name per runner
        for (int i = pool.length - 1; i > 0; i--) {
            int j = ServerGames.RNG.nextInt(i + 1);
            String x = pool[i];
            pool[i] = pool[j];
            pool[j] = x;
        }
        t.names = java.util.Arrays.copyOf(pool, t.card.runners());
    }

    @Override
    protected String playAction() {
        return "race";
    }

    @Override
    protected String startsIn() {
        return cars ? "Green flag in" : "Post time in";
    }

    private static ListTag runners(Racing.Card c, String[] names) {
        ListTag l = new ListTag();
        for (int i = 0; i < c.runners(); i++) {
            CompoundTag r = new CompoundTag();
            r.putString("name", names[i]);
            r.putString("win", c.win[i] > 0 ? Racing.odds(c.win[i]) : "-");
            r.putString("place", c.place[i] > 0 ? Racing.odds(c.place[i]) : "-");
            r.putString("show", c.show[i] > 0 ? Racing.odds(c.show[i]) : "-");
            l.add(r);
        }
        return l;
    }

    @Override
    public CompoundTag state(ServerPlayer p, Table t) {
        Track tr = table(t);
        CompoundTag tag = base(p, t);
        tag.putBoolean("cars", cars);
        tag.putLong("race", tr.raceNo);
        tag.put("runners", runners(tr.card, tr.names));
        long[] ex = new long[N * N];
        for (int a = 0; a < tr.card.runners(); a++)
            for (int b = 0; b < tr.card.runners(); b++) ex[a * N + b] = Math.round(tr.card.exacta(a, b) * 100);
        tag.putLongArray("exacta", ex);
        if (tr.lastOrder != null) {
            tag.put("lastRunners", runners(tr.lastCard, tr.lastNames));
            tag.putIntArray("order", tr.lastOrder);
            long[] times = new long[tr.lastTimes.length];
            for (int i = 0; i < times.length; i++) times[i] = Math.round(tr.lastTimes[i] * 10000);
            tag.putLongArray("times", times);
            tag.putLong("seed", tr.lastSeed);
        }
        tag.putLongArray("lastBets", lastBets.getOrDefault(p.getUUID(), new long[0]));
        Pending<long[]> mine = tr.pending.get(p.getUUID());
        if (mine != null) tag.putLongArray("myBets", mine.bets());
        return tag;
    }

    /** Exacta price shown when the player picks a pair. */
    @Override
    public String action(ServerPlayer p, Table t, String action, CompoundTag args) {
        if (action.equals("quote")) {
            Track tr = table(t);
            int a = args.getIntOr("first", -1), b = args.getIntOr("second", -1);
            double x = tr.card.exacta(a, b);
            if (x <= 0) throw new GameError("Pick two different runners");
            return "Exacta " + tr.names[a] + " over " + tr.names[b] + " pays " + Racing.odds(x);
        }
        return super.action(p, t, action, args);
    }

    @Override
    protected Pending<long[]> parse(ServerPlayer p, CompoundTag args) {
        throw new IllegalStateException();
    }

    @Override
    protected Pending<long[]> parse(ServerPlayer p, Table t, CompoundTag args) {
        Track tr = table(t);
        long[] bets = args.getLongArray("bets").orElse(new long[0]);
        if (bets.length != LEN) throw new GameError("Place a bet first");
        Racing.Card c = tr.card;
        long total = 0;
        for (int k = 0; k < 3; k++) {
            for (int i = 0; i < N; i++) {
                long b = bets[k * N + i];
                if (b == 0) continue;
                if (b < 0 || i >= c.runners()) throw new GameError("That runner isn't in this race");
                if (!Racing.offered(c, Racing.Bet.values()[k], i))
                    throw new GameError("The book isn't taking " + Racing.Bet.values()[k].name().toLowerCase() + " bets on " + tr.names[i]);
                checkBet(b);
                total += b;
            }
        }
        long ex = bets[EX_AMOUNT];
        if (ex != 0) {
            int a = (int) bets[EX_FIRST], b = (int) bets[EX_SECOND];
            if (ex < 0 || c.exacta(a, b) <= 0) throw new GameError("Pick two different runners for the exacta");
            checkBet(ex);
            total += ex;
        }
        if (total <= 0) throw new GameError("Place a bet first");
        return new Pending<>(bets.clone(), total);
    }

    @Override
    protected void remember(ServerPlayer p, long[] bets) {
        lastBets.put(p.getUUID(), bets);
    }

    @Override
    protected void play(Track tr) {
        tr.lastCard = tr.card;
        tr.lastNames = tr.names;
        tr.lastOrder = Racing.run(tr.card, ServerGames.RNG);
        tr.lastTimes = Racing.finishTimes(tr.lastOrder, ServerGames.RNG);
        tr.lastSeed = ServerGames.RNG.nextLong();
        tr.raceNo++;
        newRace(tr);
    }

    @Override
    protected long payout(Track tr, long[] bets) {
        Racing.Card c = tr.lastCard;
        long ret = 0;
        for (int k = 0; k < 3; k++)
            for (int i = 0; i < c.runners(); i++)
                ret += Racing.returnFor(c, Racing.Bet.values()[k], i, tr.lastOrder, bets[k * N + i]);
        ret += Racing.exactaReturn(c, (int) bets[EX_FIRST], (int) bets[EX_SECOND], tr.lastOrder, bets[EX_AMOUNT]);
        return ret;
    }

    @Override
    protected String result(Track tr, long ret) {
        List<String> top = new ArrayList<>();
        for (int i = 0; i < Math.min(3, tr.lastOrder.length); i++) top.add((i + 1) + ". " + tr.lastNames[tr.lastOrder[i]]);
        return String.join("  ", top) + (ret > 0 ? " - you win " + String.format("%,d", ret) : "");
    }
}
