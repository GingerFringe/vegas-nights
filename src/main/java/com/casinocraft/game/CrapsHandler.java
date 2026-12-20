package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.Craps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Standard and crapless craps share one handler. Everyone at a table bets on the same dice:
 * whoever rolls is the shooter, and every player's bets ride on that roll.
 */
public final class CrapsHandler extends GameHandler {
    /** One player's bets at one table. */
    private static final class Seat {
        final Craps bets;
        long lastReturn;
        long lastN = -1;
        String lastMessage = "";

        Seat(Craps bets) {
            this.bets = bets;
        }
    }

    private static final class TableState {
        final Map<UUID, Seat> seats = new LinkedHashMap<>();
        int point;
        int d1 = 3, d2 = 4;
        long n;
        String shooter = "";
        final List<Integer> history = new ArrayList<>();
    }

    private final boolean crapless;
    private final Map<Table, TableState> tables = new HashMap<>();

    public CrapsHandler(GameType type, boolean crapless) {
        super(type);
        this.crapless = crapless;
    }

    @Override
    public boolean shared() {
        return true;
    }

    private Craps.Rules rules() {
        return crapless ? odds().craplessCraps : odds().craps;
    }

    private TableState table(Table t) {
        return tables.computeIfAbsent(t, k -> new TableState());
    }

    /** A player's bets at this table; a newcomer picks up the table's point. */
    private Seat seat(UUID id, TableState ts) {
        return ts.seats.computeIfAbsent(id, k -> {
            Craps c = new Craps(rules(), crapless);
            c.joinAt(ts.point);
            return new Seat(c);
        });
    }

    @Override
    public CompoundTag state(ServerPlayer p, Table t) {
        TableState ts = table(t);
        Seat s = seat(p.getUUID(), ts);
        Craps c = s.bets;
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("crapless", crapless);
        tag.putInt("point", ts.point);
        CompoundTag bets = new CompoundTag();
        c.bets().forEach((b, v) -> bets.putLong(b.name(), v));
        tag.put("bets", bets);
        tag.putLongArray("come", c.comePoints().clone());
        tag.putLongArray("dontCome", c.dontComePoints().clone());
        tag.putInt("d1", ts.d1);
        tag.putInt("d2", ts.d2);
        boolean mine = s.lastN == ts.n;
        tag.putLong("lastReturn", mine ? s.lastReturn : 0);
        tag.putLong("n", ts.n);
        tag.putString("lastMessage", mine ? s.lastMessage : "");
        tag.putIntArray("history", ints(ts.history));
        tag.putString("tableStatus", ts.shooter.isEmpty() ? "" : "Shooter: " + ts.shooter);
        Craps.Rules r = rules();
        tag.putString("rules", "Odds " + (r.oddsMultiple == 0 ? "3-4-5x" : r.oddsMultiple + "x") + " | Field 2 pays " + fmt(r.fieldPays2)
                + ", 12 pays " + fmt(r.fieldPays12) + " | Place bets off on come-out");
        return tag;
    }

    @Override
    public CompoundTag seatInfo(UUID player, Table t) {
        TableState ts = table(t);
        Seat s = ts.seats.get(player);
        CompoundTag c = new CompoundTag();
        long down = 0;
        if (s != null) {
            for (long v : s.bets.bets().values()) down += v;
            for (int i = 0; i < 13; i++) down += s.bets.comePoints()[i] + s.bets.dontComePoints()[i];
        }
        long won = s != null && s.lastN == ts.n ? s.lastReturn : 0;
        c.putString("line", (down > 0 ? fmt(down) + " on the table" : "watching") + (won > 0 ? ", just won " + won : ""));
        return c;
    }

    @Override
    public String action(ServerPlayer p, Table t, String action, CompoundTag args) {
        TableState ts = table(t);
        Seat s = seat(p.getUUID(), ts);
        Craps c = s.bets;
        switch (action) {
            case "bet" -> {
                Craps.Bet b = parse(args.getStringOr("bet", ""));
                long amt = args.getLongOr("amount", 0);
                boolean odds = b == Craps.Bet.PASS_ODDS || b == Craps.Bet.DONT_ODDS;
                if (!odds) {
                    checkBet(amt);
                    if (c.bet(b) + amt > maxBet()) throw new GameError("Maximum bet here is " + String.format("%,d", maxBet()));
                } else if (amt <= 0) {
                    throw new GameError("Bet must be positive");
                }
                String err = c.canPlace(b, amt);
                if (err != null) throw new GameError(err);
                take(p, amt);
                c.place(b, amt);
                return null;
            }
            case "remove" -> {
                Craps.Bet b = parse(args.getStringOr("bet", ""));
                if (!Craps.removable(b)) throw new GameError("That bet can't be taken down");
                long back = c.remove(b);
                if (back == 0) throw new GameError("Nothing to take down");
                pay(p, back);
                return "Took down " + back;
            }
            case "roll" -> {
                if (!c.hasActionOnTable()) throw new GameError("Place a bet first");
                return roll(p.level().getServer(), t, ts, p);
            }
            default -> throw new GameError("Unknown action");
        }
    }

    /** One roll of the dice for everyone at the table. */
    private String roll(MinecraftServer server, Table t, TableState ts, ServerPlayer shooter) {
        int d1 = ServerGames.RNG.nextInt(6) + 1, d2 = ServerGames.RNG.nextInt(6) + 1;
        ts.n++;
        ts.d1 = d1;
        ts.d2 = d2;
        ts.shooter = shooter.getName().getString();
        ts.history.add(0, d1 * 10 + d2);
        while (ts.history.size() > 12) ts.history.remove(ts.history.size() - 1);
        Map<UUID, String> messages = new HashMap<>();
        String head = (d1 + d2) + " (" + d1 + "-" + d2 + ")";
        for (Map.Entry<UUID, Seat> e : ts.seats.entrySet()) {
            Seat s = e.getValue();
            Craps.RollResult r = s.bets.roll(d1, d2);
            ServerPlayer o = server.getPlayerList().getPlayer(e.getKey());
            if (o != null) pay(o, r.returned);
            s.lastReturn = r.returned;
            s.lastN = ts.n;
            s.lastMessage = r.message;
            String who = o == shooter ? "" : ts.shooter + " rolls ";
            messages.put(e.getKey(), who + head + " " + r.message + (r.returned > 0 ? " | Paid " + r.returned : ""));
            ts.point = s.bets.point();
        }
        for (ServerPlayer o : ServerGames.atTable(server, type, t))
            messages.putIfAbsent(o.getUUID(), ts.shooter + " rolls " + head);
        ServerGames.push(server, type, t, shooter, messages);
        return messages.get(shooter.getUUID());
    }

    private Craps.Bet parse(String name) {
        try {
            return Craps.Bet.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new GameError("Unknown bet");
        }
    }

    /** A player who leaves the server has their bets settled: take down what can be, roll out the rest. */
    @Override
    public void abandon(ServerPlayer p) {
        for (TableState ts : tables.values()) {
            Seat s = ts.seats.remove(p.getUUID());
            if (s == null) continue;
            Craps c = s.bets;
            long back = c.takeDownAll();
            for (int i = 0; i < 1000 && c.hasContractBets(); i++) back += c.roll(ServerGames.RNG).returned;
            back += c.takeDownAll() + c.remove(Craps.Bet.DONT_PASS);
            pay(p, back);
        }
    }
}
