package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.math.Keno;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class KenoHandler extends GameHandler {
    private static final class Session {
        int[] drawn = new int[0];
        int[] picks = new int[0];
        int catches;
        long lastReturn;
        long n;
    }

    private final Map<UUID, Session> sessions = new HashMap<>();

    public KenoHandler() {
        super(GameType.KENO);
    }

    @Override
    public CompoundTag state(ServerPlayer p) {
        Session s = sessions.computeIfAbsent(p.getUUID(), u -> new Session());
        Keno.Rules r = odds().keno;
        CompoundTag t = new CompoundTag();
        t.putIntArray("drawn", s.drawn);
        t.putIntArray("picks", s.picks);
        t.putInt("catches", s.catches);
        t.putLong("lastReturn", s.lastReturn);
        t.putLong("n", s.n);
        CompoundTag pays = new CompoundTag();
        for (int i = 1; i <= 10; i++) pays.putLongArray(Integer.toString(i), scaled(r.pays[i]));
        t.put("pays", pays);
        return t;
    }

    @Override
    public String action(ServerPlayer p, String action, CompoundTag args) {
        if (!action.equals("play")) throw new GameError("Unknown action");
        int[] picks = args.getIntArray("picks").orElse(new int[0]);
        if (picks.length < 1 || picks.length > 10) throw new GameError("Mark 1 to 10 numbers");
        Set<Integer> seen = new HashSet<>();
        for (int n : picks) {
            if (n < 1 || n > Keno.BALLS || !seen.add(n)) throw new GameError("Invalid numbers");
        }
        long bet = checkBet(args.getLongOr("bet", 0));
        take(p, bet);
        Keno.Rules r = odds().keno;
        int[] drawn = Keno.draw(ServerGames.RNG);
        int c = Keno.catches(picks, drawn);
        long ret = Keno.returnFor(r, picks.length, c, bet);
        pay(p, ret);
        Session s = sessions.computeIfAbsent(p.getUUID(), u -> new Session());
        s.drawn = drawn;
        s.n++;
        s.picks = picks;
        s.catches = c;
        s.lastReturn = ret;
        return "Caught " + c + " of " + picks.length + (ret > 0 ? " - you win " + ret : "");
    }
}
