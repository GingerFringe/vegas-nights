package com.casinocraft.game;

import com.casinocraft.GameType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A game where one spin or deal settles everyone's bets: roulette, baccarat and the Big Six wheel.
 * Alone at the table you play at your own pace. With others there, your bets lock in and the
 * round starts as soon as everyone at the table is in, or when the countdown runs out.
 *
 * @param <B> one player's bets for a round
 * @param <S> the table's own state (wheel history, the shoe, ...)
 */
abstract class RoundTable<B, S extends RoundTable.TableState<B>> extends GameHandler {
    /** Seconds the others get to put their bets in once the first player is ready. */
    static final int COUNTDOWN_SECONDS = 15;

    static class TableState<B> {
        final Map<UUID, Pending<B>> pending = new LinkedHashMap<>();
        int ticksLeft = -1;
        long n;
    }

    record Pending<B>(B bets, long total) {}

    /** What each player got from the last round they played. */
    static final class Last {
        long n = -1;
        long returned;
        long wagered;
    }

    private final Map<Table, S> tables = new HashMap<>();
    protected final Map<UUID, Last> last = new HashMap<>();

    protected RoundTable(GameType type) {
        super(type);
    }

    @Override
    public final boolean shared() {
        return true;
    }

    protected abstract S newTable();

    /** Reads and validates a player's bets from the client. Throw GameError to refuse. */
    protected abstract Pending<B> parse(ServerPlayer p, CompoundTag args);

    /** Like parse, for games whose bets depend on the table (a race's runners). */
    protected Pending<B> parse(ServerPlayer p, Table t, CompoundTag args) {
        return parse(p, args);
    }

    /** Plays the round (spins, deals) and records the outcome on the table. */
    protected abstract void play(S table);

    /** What a player's bets return (stakes included) for the outcome just played. */
    protected abstract long payout(S table, B bets);

    /** The line every player sees after the round, with their own return. */
    protected abstract String result(S table, long returned);

    /** Remembers a player's bets (for Rebet). */
    protected void remember(ServerPlayer p, B bets) {}

    /** "Spins in", "Deals in": shown with the countdown. */
    protected String startsIn() {
        return "Spins in";
    }

    /** The action that submits bets ("spin", "deal"). */
    protected abstract String playAction();

    protected S table(Table t) {
        return tables.computeIfAbsent(t, k -> newTable());
    }

    /** The state fields every round game adds: the countdown, your locked-in bets and your last result. */
    protected CompoundTag base(ServerPlayer p, Table t) {
        S s = table(t);
        CompoundTag tag = new CompoundTag();
        tag.putLong("n", s.n);
        Last l = last.get(p.getUUID());
        boolean mine = l != null && l.n == s.n;
        tag.putLong("lastReturn", mine ? l.returned : 0);
        tag.putLong("lastWagered", mine ? l.wagered : 0);
        tag.putBoolean("played", mine);
        Pending<B> pend = s.pending.get(p.getUUID());
        tag.putBoolean("pending", pend != null);
        tag.putLong("pendingTotal", pend == null ? 0 : pend.total());
        tag.putInt("countdown", s.ticksLeft < 0 ? -1 : (s.ticksLeft + 19) / 20);
        tag.putString("tableStatus", s.ticksLeft < 0 ? "" : startsIn() + " " + (s.ticksLeft + 19) / 20 + "s");
        return tag;
    }

    @Override
    public CompoundTag seatInfo(UUID player, Table t) {
        S s = table(t);
        CompoundTag c = new CompoundTag();
        Pending<B> pend = s.pending.get(player);
        c.putLong("bet", pend == null ? 0 : pend.total());
        c.putBoolean("ready", pend != null);
        Last l = last.get(player);
        c.putLong("won", l != null && l.n == s.n ? l.returned - l.wagered : 0);
        boolean played = l != null && l.n == s.n;
        c.putBoolean("played", played);
        long won = played ? l.returned - l.wagered : 0;
        c.putString("line", pend != null ? fmt(pend.total()) + " bet in" : !played ? "watching"
                : won > 0 ? "won " + won : won == 0 ? "broke even" : "lost " + (-won));
        return c;
    }

    @Override
    public String action(ServerPlayer p, Table t, String action, CompoundTag args) {
        S s = table(t);
        if (action.equals("cancel")) {
            Pending<B> pend = s.pending.remove(p.getUUID());
            if (pend == null) throw new GameError("You have no bets waiting");
            pay(p, pend.total());
            if (s.pending.isEmpty()) s.ticksLeft = -1;
            return "Bets taken back";
        }
        if (!action.equals(playAction())) throw new GameError("Unknown action");
        if (s.pending.containsKey(p.getUUID())) throw new GameError("Your bets are already in");
        Pending<B> bets = parse(p, t, args);
        take(p, bets.total());
        s.pending.put(p.getUUID(), bets);
        remember(p, bets.bets());
        MinecraftServer server = p.level().getServer();
        if (everyoneIn(server, t, s)) return resolve(server, t, s, p);
        if (s.ticksLeft < 0) s.ticksLeft = COUNTDOWN_SECONDS * 20;
        return "Bets in. Waiting for the others (" + (s.ticksLeft + 19) / 20 + "s)";
    }

    private boolean everyoneIn(MinecraftServer server, Table t, S s) {
        for (ServerPlayer o : ServerGames.atTable(server, type, t)) if (!s.pending.containsKey(o.getUUID())) return false;
        return true;
    }

    /** Plays the round for everyone with bets in. Returns the actor's message; the others get theirs pushed. */
    private String resolve(MinecraftServer server, Table t, S s, ServerPlayer actor) {
        play(s);
        s.n++;
        s.ticksLeft = -1;
        Map<UUID, String> messages = new HashMap<>();
        for (Map.Entry<UUID, Pending<B>> e : s.pending.entrySet()) {
            ServerPlayer o = server.getPlayerList().getPlayer(e.getKey());
            long ret = payout(s, e.getValue().bets());
            if (o != null) pay(o, ret);
            Last l = last.computeIfAbsent(e.getKey(), k -> new Last());
            l.n = s.n;
            l.returned = ret;
            l.wagered = e.getValue().total();
            messages.put(e.getKey(), result(s, ret));
        }
        s.pending.clear();
        for (ServerPlayer o : ServerGames.atTable(server, type, t)) messages.putIfAbsent(o.getUUID(), result(s, 0));
        ServerGames.push(server, type, t, actor, messages);
        return actor == null ? null : messages.get(actor.getUUID());
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<Table, S> e : tables.entrySet()) {
            S s = e.getValue();
            if (s.ticksLeft < 0) continue;
            if (s.pending.isEmpty()) {
                s.ticksLeft = -1;
                continue;
            }
            // Everyone else left the table: no need to wait.
            if (everyoneIn(server, e.getKey(), s) || --s.ticksLeft <= 0) {
                resolve(server, e.getKey(), s, null);
            } else if (s.ticksLeft % 20 == 0) {
                ServerGames.push(server, type, e.getKey(), null, null); // tick the countdown on everyone's screen
            }
        }
    }

    /** A player who logs off gets back any bets still waiting for a spin. */
    @Override
    public void abandon(ServerPlayer p) {
        for (S s : tables.values()) {
            Pending<B> pend = s.pending.remove(p.getUUID());
            if (pend != null) pay(p, pend.total());
        }
    }
}
