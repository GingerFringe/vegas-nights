package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.Blackjack;
import com.casinocraft.math.BlackjackTable;
import com.casinocraft.math.Card;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Blackjack at a shared table: everyone who bets is dealt in against one dealer. Players take
 * their turns in seating order; anyone who takes too long, or walks away, stands.
 * Alone at the table it plays exactly like a private game.
 */
public final class BlackjackHandler extends GameHandler {
    static final int BET_SECONDS = 15, TURN_SECONDS = 30, AWAY_SECONDS = 5;
    /** Marks a seat whose player was already paid when they left. */
    private static final UUID PAID = new UUID(0, 0);

    private static final class TableState {
        BlackjackTable game;
        final List<UUID> order = new ArrayList<>();
        final Map<UUID, String> names = new HashMap<>();
        /** Bets already taken for the next deal. */
        final Map<UUID, Long> waiting = new LinkedHashMap<>();
        int betTicks = -1;
        int timer = -1;
        int timerTurn = -1;
        boolean paid = true;
        long round;
        final Map<UUID, String> results = new HashMap<>();

        boolean inRound() {
            return game != null && !paid;
        }

        int seatOf(UUID id) {
            return game == null ? -1 : order.indexOf(id);
        }
    }

    private final Map<Table, TableState> tables = new HashMap<>();
    private final Map<UUID, Long> lastBet = new HashMap<>();
    /** Winnings of players who logged off before their hand was settled, paid when they come back. */
    private final Map<UUID, Long> owed = new HashMap<>();

    public BlackjackHandler() {
        super(GameType.BLACKJACK);
    }

    @Override
    public boolean shared() {
        return true;
    }

    private TableState table(Table t) {
        return tables.computeIfAbsent(t, k -> new TableState());
    }

    private void payOwed(ServerPlayer p) {
        Long o = owed.remove(p.getUUID());
        if (o != null && o > 0) {
            pay(p, o);
            p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Blackjack paid you " + o + " from a hand you left"));
        }
    }

    // ---------------------------------------------------------------- state

    @Override
    public CompoundTag state(ServerPlayer p, Table t) {
        payOwed(p);
        TableState ts = table(t);
        CompoundTag tag = new CompoundTag();
        Blackjack.Rules r = odds().blackjack;
        tag.putString("rules", r.decks + " decks | Dealer " + (r.dealerHitsSoft17 ? "hits" : "stands on") + " soft 17 | Blackjack pays "
                + (r.blackjackPays == 1.5 ? "3:2" : r.blackjackPays == 1.2 ? "6:5" : fmt(r.blackjackPays) + ":1")
                + (r.lateSurrender ? " | Late surrender" : ""));
        tag.putLong("lastBet", lastBet.getOrDefault(p.getUUID(), 0L));
        tag.putBoolean("pending", ts.waiting.containsKey(p.getUUID()));
        tag.putString("tableStatus", status(ts));
        BlackjackTable g = ts.game;
        int seat = ts.seatOf(p.getUUID());
        if (g == null) {
            tag.putString("phase", "BETTING");
            return tag;
        }
        boolean reveal = g.phase() == Blackjack.Phase.SETTLED;
        // You see your own hands (or the results) if you were dealt in; otherwise you watch.
        if (seat < 0) tag.putString("phase", ts.inRound() ? "WATCHING" : "BETTING");
        else tag.putString("phase", g.phase().name());
        List<Integer> dealer = new ArrayList<>(g.dealerCards());
        if (!reveal && dealer.size() > 1) dealer.set(1, -1);
        tag.putIntArray("dealer", ints(dealer));
        tag.putInt("dealerTotal", reveal ? Blackjack.total(g.dealerCards()) : -1);
        tag.putLong("round", ts.round);
        if (seat >= 0) {
            BlackjackTable.Seat s = g.seat(seat);
            ListTag hands = new ListTag();
            for (Blackjack.Hand h : s.hands) {
                CompoundTag c = new CompoundTag();
                c.putIntArray("cards", ints(h.cards));
                c.putLong("bet", h.bet);
                c.putInt("total", h.total());
                c.putBoolean("soft", h.soft());
                c.putString("outcome", h.outcome.name());
                hands.add(c);
            }
            tag.put("hands", hands);
            tag.putInt("active", s.activeHand());
            tag.putBoolean("myTurn", g.phase() == Blackjack.Phase.PLAYING && g.turn() == seat || g.awaitingInsurance(seat));
            tag.putLong("insurance", s.insuranceBet());
            List<String> acts = new ArrayList<>();
            for (Blackjack.Action a : Blackjack.Action.values()) if (g.canAct(seat, a)) acts.add(a.name());
            tag.put("actions", strings(acts));
            tag.putLong("lastReturn", reveal ? s.totalReturn() : 0);
        }
        // The other seats, as one line each
        ListTag seats = new ListTag();
        for (int i = 0; i < ts.order.size() && i < g.seats().size(); i++) {
            if (i == seat) continue;
            CompoundTag c = new CompoundTag();
            c.putString("name", ts.names.getOrDefault(ts.order.get(i), "?"));
            c.putString("text", describe(g.seat(i), reveal));
            c.putBoolean("turn", g.phase() == Blackjack.Phase.PLAYING && g.turn() == i);
            seats.add(c);
        }
        tag.put("seats", seats);
        return tag;
    }

    private static String describe(BlackjackTable.Seat s, boolean reveal) {
        StringBuilder b = new StringBuilder();
        for (Blackjack.Hand h : s.hands) {
            if (!b.isEmpty()) b.append(" / ");
            for (int c : h.cards) b.append(card(c)).append(' ');
            int total = h.total();
            switch (h.outcome) {
                case BLACKJACK -> b.append("BJ!");
                case WIN -> b.append("win");
                case PUSH -> b.append("push");
                case SURRENDER -> b.append("surr.");
                case LOSE -> b.append("lose");
                case BUST -> b.append("bust");
                default -> b.append(total > 21 ? "bust" : Integer.toString(total));
            }
        }
        return b.toString();
    }

    private static String card(int c) {
        char r = Card.RANKS.charAt(Card.rank(c) - 2);
        String suit = switch (Card.suit(c)) {
            case 0 -> "\u2663";
            case 1 -> "\u2666";
            case 2 -> "\u2665";
            default -> "\u2660";
        };
        return (r == 'T' ? "10" : String.valueOf(r)) + suit;
    }

    private String status(TableState ts) {
        if (ts.betTicks >= 0) return "Deals in " + (ts.betTicks + 19) / 20 + "s";
        if (ts.inRound() && ts.game.phase() == Blackjack.Phase.PLAYING && ts.timer >= 0) {
            String who = ts.names.getOrDefault(ts.order.get(ts.game.turn()), "?");
            return who + "'s turn (" + (ts.timer + 19) / 20 + "s)";
        }
        if (ts.inRound() && ts.game.phase() == Blackjack.Phase.INSURANCE && ts.timer >= 0) return "Insurance? (" + (ts.timer + 19) / 20 + "s)";
        return "";
    }

    @Override
    public CompoundTag seatInfo(UUID player, Table t) {
        TableState ts = table(t);
        CompoundTag c = new CompoundTag();
        int seat = ts.seatOf(player);
        Long w = ts.waiting.get(player);
        String line;
        if (w != null) line = fmt(w) + " bet in for the next hand";
        else if (seat >= 0 && seat < ts.game.seats().size())
            line = describe(ts.game.seat(seat), ts.game.phase() == Blackjack.Phase.SETTLED);
        else line = "watching";
        c.putString("line", line);
        return c;
    }

    // ---------------------------------------------------------------- actions

    @Override
    public String action(ServerPlayer p, Table t, String action, CompoundTag args) {
        TableState ts = table(t);
        MinecraftServer server = p.level().getServer();
        ts.names.put(p.getUUID(), p.getName().getString());
        switch (action) {
            case "deal" -> {
                if (ts.inRound()) throw new GameError("Wait for this hand to finish");
                if (ts.waiting.containsKey(p.getUUID())) throw new GameError("Your bet is already in");
                long bet = checkBet(args.getLongOr("bet", 0));
                take(p, bet);
                lastBet.put(p.getUUID(), bet);
                ts.waiting.put(p.getUUID(), bet);
                if (everyoneIn(server, t, ts)) return start(server, t, ts, p);
                if (ts.betTicks < 0) ts.betTicks = BET_SECONDS * 20;
                return "Bet in. Dealing when everyone's ready (" + (ts.betTicks + 19) / 20 + "s)";
            }
            case "cancel" -> {
                Long w = ts.waiting.remove(p.getUUID());
                if (w == null) throw new GameError("You have no bet waiting");
                pay(p, w);
                if (ts.waiting.isEmpty()) ts.betTicks = -1;
                return "Bet taken back";
            }
            default -> {
                int seat = ts.seatOf(p.getUUID());
                if (!ts.inRound() || seat < 0) throw new GameError("You're not in this hand");
                Blackjack.Action a;
                try {
                    a = Blackjack.Action.valueOf(action.toUpperCase());
                } catch (IllegalArgumentException e) {
                    throw new GameError("Unknown action");
                }
                BlackjackTable g = ts.game;
                if (!g.canAct(seat, a)) {
                    if (g.phase() == Blackjack.Phase.PLAYING && g.turn() != seat) throw new GameError("Wait for your turn");
                    throw new GameError("You can't do that now");
                }
                long extra = g.extraCost(seat, a);
                if (extra > 0) take(p, extra);
                g.act(seat, a);
                return afterMove(server, t, ts, p);
            }
        }
    }

    private boolean everyoneIn(MinecraftServer server, Table t, TableState ts) {
        for (ServerPlayer o : ServerGames.atTable(server, type, t)) if (!ts.waiting.containsKey(o.getUUID())) return false;
        return true;
    }

    /** Deals everyone with a bet in. */
    private String start(MinecraftServer server, Table t, TableState ts, ServerPlayer actor) {
        if (ts.game == null || !CasinoGson.same(ts.game.rules(), odds().blackjack))
            ts.game = new BlackjackTable(CasinoGson.copy(odds().blackjack, Blackjack.Rules.class), ServerGames.RNG);
        ts.order.clear();
        ts.order.addAll(ts.waiting.keySet());
        long[] bets = new long[ts.order.size()];
        for (int i = 0; i < bets.length; i++) bets[i] = ts.waiting.get(ts.order.get(i));
        for (UUID id : ts.order) {
            ServerPlayer o = server.getPlayerList().getPlayer(id);
            if (o != null) ts.names.put(id, o.getName().getString());
        }
        ts.waiting.clear();
        ts.betTicks = -1;
        ts.paid = false;
        ts.round++;
        ts.results.clear();
        ts.timerTurn = -1;
        ts.game.deal(bets);
        return afterMove(server, t, ts, actor);
    }

    /** After any move: restart the turn timer when the turn passes, and pay out when the round ends. */
    private String afterMove(MinecraftServer server, Table t, TableState ts, ServerPlayer actor) {
        BlackjackTable g = ts.game;
        if (g.phase() == Blackjack.Phase.SETTLED) return settle(server, t, ts, actor);
        int turnKey = g.phase() == Blackjack.Phase.INSURANCE ? -2 : g.turn();
        if (turnKey != ts.timerTurn) {
            ts.timerTurn = turnKey;
            ts.timer = (g.phase() == Blackjack.Phase.INSURANCE ? BET_SECONDS : TURN_SECONDS) * 20;
        }
        Map<UUID, String> msgs = new HashMap<>();
        if (g.phase() == Blackjack.Phase.PLAYING) {
            UUID next = ts.order.get(g.turn());
            if (actor == null || !next.equals(actor.getUUID())) msgs.put(next, "Your turn");
        }
        ServerGames.push(server, type, t, actor, msgs);
        return actor != null && msgs.containsKey(actor.getUUID()) ? msgs.get(actor.getUUID()) : null;
    }

    private String settle(MinecraftServer server, Table t, TableState ts, ServerPlayer actor) {
        ts.paid = true;
        ts.timer = -1;
        BlackjackTable g = ts.game;
        Map<UUID, String> msgs = new HashMap<>();
        for (int i = 0; i < ts.order.size(); i++) {
            UUID id = ts.order.get(i);
            if (id.equals(PAID)) continue;
            BlackjackTable.Seat s = g.seat(i);
            long r = s.totalReturn();
            ServerPlayer o = server.getPlayerList().getPlayer(id);
            if (o != null) pay(o, r);
            else if (r > 0) owed.merge(id, r, Long::sum);
            long net = r - s.totalWagered();
            boolean bj = s.hands.size() == 1 && s.hands.get(0).outcome == Blackjack.Outcome.BLACKJACK;
            msgs.put(id, bj ? "Blackjack! You win " + net : net > 0 ? "You win " + net : net == 0 ? (r > 0 ? "Push" : "Dealer wins") : "Dealer wins");
        }
        int d = Blackjack.total(g.dealerCards());
        for (ServerPlayer o : ServerGames.atTable(server, type, t))
            msgs.putIfAbsent(o.getUUID(), d > 21 ? "Dealer busts" : "Dealer has " + d);
        ServerGames.push(server, type, t, actor, msgs);
        return actor == null ? null : msgs.get(actor.getUUID());
    }

    // ---------------------------------------------------------------- timers

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<Table, TableState> e : tables.entrySet()) {
            Table t = e.getKey();
            TableState ts = e.getValue();
            if (ts.betTicks >= 0) {
                if (ts.waiting.isEmpty()) ts.betTicks = -1;
                else if (everyoneIn(server, t, ts) || --ts.betTicks <= 0) start(server, t, ts, null);
                else if (ts.betTicks % 20 == 0) ServerGames.push(server, type, t, null, null);
                continue;
            }
            if (!ts.inRound() || ts.timer < 0) continue;
            BlackjackTable g = ts.game;
            // Someone who walked away only holds the table up a few seconds.
            if (g.phase() == Blackjack.Phase.PLAYING) {
                ServerPlayer turn = server.getPlayerList().getPlayer(ts.order.get(g.turn()));
                boolean away = turn == null || !ServerGames.atTable(server, type, t).contains(turn);
                if (away && ts.timer > AWAY_SECONDS * 20) ts.timer = AWAY_SECONDS * 20;
            }
            if (--ts.timer > 0) {
                if (ts.timer % 20 == 0) ServerGames.push(server, type, t, null, null);
                continue;
            }
            // Time's up: undecided insurance is declined, a slow player stands.
            if (g.phase() == Blackjack.Phase.INSURANCE) {
                for (int i = 0; i < g.seats().size(); i++) if (g.awaitingInsurance(i)) g.act(i, Blackjack.Action.NO_INSURANCE);
            } else if (g.phase() == Blackjack.Phase.PLAYING) {
                g.standSeat(g.turn());
            }
            ts.timerTurn = Integer.MIN_VALUE;
            afterMove(server, t, ts, null);
        }
    }

    /** A player who logs off stands on their hands and gets back any bet waiting for a deal. */
    @Override
    public void abandon(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        for (Map.Entry<Table, TableState> e : tables.entrySet()) {
            TableState ts = e.getValue();
            Long w = ts.waiting.remove(p.getUUID());
            if (w != null) pay(p, w);
            int seat = ts.seatOf(p.getUUID());
            if (!ts.inRound() || seat < 0) continue;
            ts.game.standSeat(seat);
            if (ts.game.phase() == Blackjack.Phase.SETTLED) {
                // Pay this player directly: they may already be off the player list.
                long r = ts.game.seat(seat).totalReturn();
                owed.merge(p.getUUID(), r, Long::sum);
                payOwed(p);
                ts.order.set(seat, PAID);
                settle(server, e.getKey(), ts, null);
            } else {
                afterMove(server, e.getKey(), ts, null);
            }
        }
    }
}
