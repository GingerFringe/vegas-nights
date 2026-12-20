package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/** A screen with named betting areas where chips are placed locally before the round starts. */
public abstract class ChipLayoutScreen extends CasinoScreen {
    protected record Area(String key, String label, int x1, int y1, int x2, int y2, int colour, String sub) {}

    protected final Map<String, Area> areas = new LinkedHashMap<>();
    protected final Map<String, Long> stakes = new LinkedHashMap<>();
    protected Map<String, Long> lastStakes = new LinkedHashMap<>();
    /** What the other players at a shared table have bet on each area. */
    protected final Map<String, Long> otherStakes = new LinkedHashMap<>();

    protected ChipLayoutScreen(String id, BlockPos pos, Component title) {
        super(id, pos, title);
    }

    protected void area(String key, String label, int x1, int y1, int x2, int y2, int colour, String sub) {
        areas.put(key, new Area(key, label, x1, y1, x2, y2, colour, sub));
    }

    /** Whether chips can be moved right now. */
    protected abstract boolean canBet();

    @Override
    protected boolean clicked(double mx, double my, int button) {
        if (!canBet()) return false;
        for (Area a : areas.values()) {
            if (in(mx, my, left + a.x1(), top + a.y1(), left + a.x2(), top + a.y2())) {
                long v = stakes.getOrDefault(a.key(), 0L);
                v = button == 1 ? Math.max(0, v - bet()) : Math.min(maxBet, v + bet());
                if (v == 0) stakes.remove(a.key());
                else stakes.put(a.key(), v);
                click();
                return true;
            }
        }
        return false;
    }

    protected long totalStake() {
        long t = 0;
        for (long v : stakes.values()) t += v;
        return t;
    }

    protected void renderAreas(GuiGraphics g, int mx, int my) {
        for (Area a : areas.values()) {
            int x1 = left + a.x1(), y1 = top + a.y1(), x2 = left + a.x2(), y2 = top + a.y2();
            boolean hover = canBet() && in(mx, my, x1, y1, x2, y2);
            box(g, x1, y1, x2, y2, a.colour(), hover ? GOLD : 0xFFE0E0E0);
            g.drawCenteredString(font, a.label(), (x1 + x2) / 2, y1 + 3, WHITE);
            if (a.sub() != null) g.drawCenteredString(font, a.sub(), (x1 + x2) / 2, y1 + 13, 0xFFD0D0D0);
            Long v = stakes.get(a.key());
            if (v != null) drawStake(g, v, (x1 + x2) / 2, y2 - 14);
            Long o = otherStakes.get(a.key());
            if (o != null && o > 0) {
                String t = "+" + fmt(o);
                g.drawString(font, t, x2 - 2 - font.width(t), y2 - 9, 0xFF9CF0A0, true);
            }
        }
    }

    /** Fills otherStakes and, while our bets are locked in on the server, stakes from a state array in area order. */
    protected void sharedStakes(String[] keys) {
        otherStakes.clear();
        long[] others = data.getLongArray("otherBets").orElse(new long[0]);
        for (int i = 0; i < keys.length && i < others.length; i++) if (others[i] > 0) otherStakes.put(keys[i], others[i]);
        long[] mine = data.getLongArray("myBets").orElse(null);
        if (betsLockedIn() && mine != null) {
            stakes.clear();
            for (int i = 0; i < keys.length && i < mine.length; i++) if (mine[i] > 0) stakes.put(keys[i], mine[i]);
        }
    }

    protected void rememberStakes() {
        lastStakes = new LinkedHashMap<>(stakes);
    }

    protected void restoreStakes() {
        stakes.clear();
        stakes.putAll(lastStakes);
    }
}
