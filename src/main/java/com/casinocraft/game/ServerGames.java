package com.casinocraft.game;

import com.casinocraft.CasinoCraft;
import com.casinocraft.GameType;
import com.casinocraft.block.GameBlock;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Credits;
import com.casinocraft.net.CasinoPayloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import com.casinocraft.perm.Managers;
import net.minecraft.world.level.block.state.BlockState;

import java.security.SecureRandom;
import java.util.EnumMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

/** Routes casino screens and actions to their server-side handlers. */
public final class ServerGames {
    private ServerGames() {}

    public static final String SETTINGS = "settings", SHOP = "shop", HANDBOOK = "handbook";
    public static final RandomGenerator RNG = new SplittableRandom(new SecureRandom().nextLong());

    private static final Map<GameType, GameHandler> HANDLERS = new EnumMap<>(GameType.class);
    private static final SettingsHandler SETTINGS_HANDLER = new SettingsHandler();
    private static final ShopHandler SHOP_HANDLER = new ShopHandler();
    private static final HandbookHandler HANDBOOK_HANDLER = new HandbookHandler();
    /** Screens that are not tables: the scratch-off ticket, the loan shark, the vault door... */
    private static final Map<String, GameHandler> EXTRA = new java.util.HashMap<>();

    /** The block a non-table screen was opened on (the vault door, say), set while its action runs. */
    public static BlockPos actionPos = BlockPos.ZERO;

    public static void register(String screen, GameHandler h) {
        EXTRA.put(screen, h);
    }

    /** Opens a non-table screen registered with {@link #register}. */
    public static void openScreen(ServerPlayer p, String screen, BlockPos pos, String msg) {
        GameHandler h = EXTRA.get(screen);
        if (h == null) return;
        actionPos = pos;
        send(p, screen, pos, true, decorate(p, h.state(p), msg));
    }

    public static void init() {
        add(new SlotsHandler());
        add(new BlackjackHandler());
        add(new RouletteHandler());
        add(new BaccaratHandler());
        add(new ThreeCardPokerHandler());
        add(new CrapsHandler(GameType.CRAPS, false));
        add(new CrapsHandler(GameType.CRAPLESS_CRAPS, true));
        add(new VideoPokerHandler());
        add(new BigSixHandler());
        add(new KenoHandler());
        add(new CashierHandler());
        add(new RacingHandler(GameType.HORSE_RACING, false));
        add(new RacingHandler(GameType.CAR_RACING, true));

        ServerPlayNetworking.registerGlobalReceiver(CasinoPayloads.Action.TYPE, (payload, ctx) -> handle(ctx.player(), payload));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(ServerGames::tick);
    }

    // ---------------------------------------------------------------- shared tables

    /** Who has each shared table's screen open, in the order they sat down. */
    private static final Map<GameType, Map<Table, java.util.LinkedHashSet<java.util.UUID>>> SEATED = new EnumMap<>(GameType.class);

    private static java.util.Set<java.util.UUID> seated(GameType type, Table t) {
        return SEATED.computeIfAbsent(type, k -> new java.util.HashMap<>()).computeIfAbsent(t, k -> new java.util.LinkedHashSet<>());
    }

    /** The players at a table right now (screen open, online), in seating order. */
    public static java.util.List<ServerPlayer> atTable(net.minecraft.server.MinecraftServer server, GameType type, Table t) {
        java.util.List<ServerPlayer> out = new java.util.ArrayList<>();
        var map = SEATED.get(type);
        var ids = map == null ? null : map.get(t);
        if (ids == null) return out;
        for (java.util.UUID id : ids) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) out.add(sp);
        }
        return out;
    }

    /** How many other players are at the table with p. */
    public static int othersAt(ServerPlayer p, GameType type, Table t) {
        int n = 0;
        for (ServerPlayer o : atTable(p.level().getServer(), type, t)) if (o != p) n++;
        return n;
    }

    /**
     * Sends fresh state to everyone at a table except `except` (who already got a reply), with an
     * optional message for each player.
     */
    public static void push(net.minecraft.server.MinecraftServer server, GameType type, Table t, ServerPlayer except,
                            Map<java.util.UUID, String> messages) {
        GameHandler h = HANDLERS.get(type);
        if (h == null) return;
        boolean was = GameHandler.highLimit;
        GameHandler.highLimit = highLimit(server.getLevel(t.dim()), t.pos());
        try {
            for (ServerPlayer o : atTable(server, type, t)) {
                if (o == except) continue;
                String msg = messages == null ? null : messages.get(o.getUUID());
                send(o, type.id(), t.pos(), false, decorate(o, h.state(o, t), msg, h, t));
            }
        } finally {
            GameHandler.highLimit = was;
        }
    }

    /** True for a game block in a high-limit room. */
    public static boolean highLimit(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        if (level == null || !level.isLoaded(pos)) return false;
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof GameBlock && s.getValue(GameBlock.HIGH_LIMIT);
    }

    private static void leave(ServerPlayer p, GameType type, Table t) {
        var map = SEATED.get(type);
        if (map == null) return;
        var ids = map.get(t);
        if (ids == null || !ids.remove(p.getUUID())) return;
        if (ids.isEmpty()) map.remove(t);
        else push(p.level().getServer(), type, t, p, null);
    }

    private static int tickCount;

    private static void tick(net.minecraft.server.MinecraftServer server) {
        if (++tickCount % 20 == 0) {
            // Players who walked away, changed dimension or logged off leave the table.
            for (var e : SEATED.entrySet()) {
                for (var te : new java.util.ArrayList<>(e.getValue().entrySet())) {
                    Table t = te.getKey();
                    for (java.util.UUID id : new java.util.ArrayList<>(te.getValue())) {
                        ServerPlayer sp = server.getPlayerList().getPlayer(id);
                        boolean gone = sp == null || sp.level().dimension() != t.dim()
                                || sp.distanceToSqr(t.pos().getX() + 0.5, t.pos().getY() + 0.5, t.pos().getZ() + 0.5) > 10 * 10;
                        if (!gone) continue;
                        te.getValue().remove(id);
                        if (sp != null) push(server, e.getKey(), t, sp, null);
                    }
                    if (te.getValue().isEmpty()) e.getValue().remove(t);
                }
            }
        }
        for (GameHandler h : HANDLERS.values()) {
            try {
                h.tick(server);
            } catch (RuntimeException ex) {
                CasinoCraft.LOGGER.warn("Casino table tick for {} failed", h.type, ex);
            }
        }
    }

    private static void add(GameHandler h) {
        HANDLERS.put(h.type, h);
    }

    /** May change the settings: the host, ops, and managers if the permissions allow it. */
    public static boolean isAdmin(ServerPlayer p) {
        return Managers.canChangeSettings(p);
    }

    /** Players can be kept out of the games or the cashier in the permissions. */
    private static String refusal(ServerPlayer p, GameType type) {
        if (Managers.isManager(p)) return null;
        var perm = CasinoConfig.get().permissions;
        if (type == GameType.CASHIER && !perm.playersCanUseCashier) return "The cashier is closed to players on this world";
        if (type != GameType.CASHIER && !perm.playersCanGamble) return "Gambling is closed to players on this world";
        return null;
    }

    public static void open(ServerPlayer p, GameType type, BlockPos pos) {
        GameHandler h = HANDLERS.get(type);
        if (h == null) return;
        String no = refusal(p, type);
        if (no != null) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal(no), true);
            return;
        }
        Table t = Table.of(p, pos);
        if (highLimit(p.level(), pos) && !Managers.isManager(p) && HighLimit.funds(p) < CasinoConfig.get().odds.highLimitEntry) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("High limit tables need "
                    + String.format("%,d", CasinoConfig.get().odds.highLimitEntry) + " credits to play"), true);
            return;
        }
        if (h.shared()) {
            boolean added = seated(type, t).add(p.getUUID());
            if (added) push(p.level().getServer(), type, t, p, null);
        }
        GameHandler.highLimit = highLimit(p.level(), pos);
        try {
            send(p, type.id(), pos, true, decorate(p, h.state(p, t), null, h, t));
        } finally {
            GameHandler.highLimit = false;
        }
    }

    public static void openShop(ServerPlayer p, com.casinocraft.entity.CasinoNpc npc) {
        SHOP_HANDLER.talk(p, npc);
        send(p, SHOP, npc.blockPosition(), true, decorate(p, SHOP_HANDLER.state(p), null));
    }

    public static void openHandbook(ServerPlayer p) {
        send(p, HANDBOOK, p.blockPosition(), true, decorate(p, HANDBOOK_HANDLER.state(p), null));
    }

    public static void openSettings(ServerPlayer p) {
        if (!isAdmin(p)) {
            p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Only admins can change Vegas Nights settings."));
            return;
        }
        send(p, SETTINGS, p.blockPosition(), true, decorate(p, SETTINGS_HANDLER.state(p), null));
    }

    private static CompoundTag decorate(ServerPlayer p, CompoundTag tag, String msg, GameHandler h, Table t) {
        if (h != null && h.shared() && t != null) {
            net.minecraft.nbt.ListTag others = new net.minecraft.nbt.ListTag();
            for (ServerPlayer o : atTable(p.level().getServer(), h.type, t)) {
                if (o == p) continue;
                CompoundTag c = h.seatInfo(o.getUUID(), t);
                c.putString("name", o.getName().getString());
                others.add(c);
            }
            tag.put("others", others);
            tag.putBoolean("shared", true);
        }
        return decorate(p, tag, msg);
    }

    private static CompoundTag decorate(ServerPlayer p, CompoundTag tag, String msg) {
        tag.putLong("credits", Credits.get(p));
        tag.putLong("minBet", GameHandler.minBet());
        tag.putLong("maxBet", GameHandler.maxBet());
        tag.putBoolean("highLimit", GameHandler.highLimit);
        tag.putBoolean("admin", isAdmin(p));
        tag.putBoolean("manager", Managers.isManager(p));
        if (msg != null) tag.putString("msg", msg);
        return tag;
    }

    private static void send(ServerPlayer p, String screen, BlockPos pos, boolean open, CompoundTag data) {
        ServerPlayNetworking.send(p, new CasinoPayloads.State(screen, pos, open, data));
    }

    private static void handle(ServerPlayer p, CasinoPayloads.Action a) {
        String msg;
        GameHandler h;
        Table t = null;
        if (SETTINGS.equals(a.screen())) {
            h = SETTINGS_HANDLER;
        } else if (SHOP.equals(a.screen())) {
            h = SHOP_HANDLER;
        } else if (HANDBOOK.equals(a.screen())) {
            h = HANDBOOK_HANDLER;
        } else if (EXTRA.containsKey(a.screen())) {
            h = EXTRA.get(a.screen());
            actionPos = a.pos();
        } else {
            GameType type = GameType.byId(a.screen());
            h = type == null ? null : HANDLERS.get(type);
            if (h == null) return;
            t = Table.of(p, a.pos());
            if ("close".equals(a.action())) {
                leave(p, type, t);
                return;
            }
            String no = refusal(p, type);
            if (no != null) {
                send(p, a.screen(), a.pos(), false, decorate(p, h.state(p, t), no, h, t));
                return;
            }
            if (!inReach(p, type, a.pos())) {
                send(p, a.screen(), a.pos(), false, decorate(p, h.state(p, t), "You walked away from the table.", h, t));
                return;
            }
            if (h.shared()) seated(type, t).add(p.getUUID());
        }
        if ("close".equals(a.action())) return;
        GameHandler.highLimit = t != null && highLimit(p.level(), a.pos());
        try {
            try {
                msg = t != null ? h.action(p, t, a.action(), a.args()) : h.action(p, a.action(), a.args());
            } catch (GameError e) {
                msg = e.getMessage();
            } catch (RuntimeException e) {
                CasinoCraft.LOGGER.warn("Casino action {} {} failed", a.screen(), a.action(), e);
                msg = "That action is not allowed right now.";
            }
            boolean open = h == SETTINGS_HANDLER && "load".equals(a.action()) && isAdmin(p);
            CompoundTag st = t != null ? h.state(p, t) : h.state(p);
            send(p, a.screen(), a.pos(), open, decorate(p, st, msg, h, t));
        } finally {
            GameHandler.highLimit = false;
        }
        if (t != null && h.shared()) push(p.level().getServer(), h.type, t, p, null);
    }

    private static boolean inReach(ServerPlayer p, GameType type, BlockPos pos) {
        if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 8 * 8) return false;
        if (!p.level().isLoaded(pos)) return false;
        BlockState s = p.level().getBlockState(pos);
        return s.getBlock() instanceof GameBlock g && g.gameType() == type;
    }

    /** Settles any unfinished rounds when a player leaves. */
    public static void abandonAll(ServerPlayer p) {
        for (var map : SEATED.values()) map.values().forEach(ids -> ids.remove(p.getUUID()));
        for (GameHandler h : HANDLERS.values()) {
            try {
                h.abandon(p);
            } catch (RuntimeException e) {
                CasinoCraft.LOGGER.warn("Could not settle {} for {}", h.type, p.getName().getString(), e);
            }
        }
    }
}
