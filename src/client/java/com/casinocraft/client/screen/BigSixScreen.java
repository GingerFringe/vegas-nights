package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class BigSixScreen extends CasinoScreen {
    private static final int[] COLORS = {0xFFE8E0C8, 0xFF3070D0, 0xFF40A040, 0xFF9040C0, 0xFFD08020, 0xFFC02828, 0xFF202020};
    private static final int SEG_W = 22;

    private long[] bets = new long[7];
    private double offset;     // in segments, position shown under the pointer
    private double target;
    private double startOffset;
    private int spinTicks = -1;
    private static final int SPIN_LEN = 70;
    private long lastN;
    private boolean waiting;
    private int lastTickSeg = -1;

    public BigSixScreen(BlockPos pos) {
        super("big_six", pos, Component.literal("Big Six Wheel"));
        stepIndex = 3;
    }

    private int[] layout() {
        return data.getIntArray("layout").orElse(new int[54]);
    }

    private String symbol(int i) {
        ListTag l = data.getListOrEmpty("symbols");
        return l.getStringOr(i, "?");
    }

    @Override
    protected void onState(boolean first) {
        long n = data.getLongOr("n", 0);
        int res = data.getIntOr("result", -1);
        int len = layout().length;
        if (first) {
            lastN = n;
            offset = Math.max(0, res);
            long[] lb = data.getLongArray("lastBets").orElse(new long[0]);
            if (lb.length == 7) bets = lb.clone();
            return;
        }
        long[] mine = data.getLongArray("myBets").orElse(null);
        if (betsLockedIn() && mine != null && mine.length == 7) bets = mine.clone();
        waiting = false;
        // Anyone's spin at this table turns our wheel too.
        if (n != lastN && res >= 0 && len > 0) {
            lastN = n;
            startOffset = offset % len;
            double turns = 2 * len;
            double d = ((res - startOffset) % len + len) % len;
            target = startOffset + turns + d;
            spinTicks = 0;
        }
    }

    @Override
    protected void addWidgets() {
        addBetControl(left + 14, top + 192, "Chip");
        boolean busy = spinTicks >= 0 || waiting;
        boolean locked = betsLockedIn();
        button("Clear", left + 110, top + 190, 50, () -> bets = new long[7]).active = !busy && !locked;
        if (locked) button("Take back", left + 166, top + 190, 70, () -> send("cancel")).active = !busy;
        else button(busy ? "..." : "SPIN", left + 166, top + 190, 70, this::spin).active = !busy;
    }

    private void spin() {
        long total = 0;
        for (long b : bets) total += b;
        if (total <= 0) {
            message = "Click a symbol to bet on it";
            messageTicks = 60;
            return;
        }
        CompoundTag t = new CompoundTag();
        t.putLongArray("bets", bets.clone());
        waiting = true;
        send("spin", t);
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        if (spinTicks >= 0) {
            spinTicks++;
            double p = Math.min(1.0, spinTicks / (double) SPIN_LEN);
            double ease = 1 - Math.pow(1 - p, 3);
            offset = startOffset + (target - startOffset) * ease;
            int seg = (int) Math.floor(offset + 0.5);
            if (seg != lastTickSeg) {
                lastTickSeg = seg;
                sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.8f);
            }
            if (spinTicks >= SPIN_LEN) {
                spinTicks = -1;
                offset = target;
                winSound(data.getLongOr("lastReturn", 0));
                rebuildWidgets();
            }
        }
    }

    private int boxX(int i) {
        return left + 14 + i * 42;
    }

    @Override
    protected boolean clicked(double mx, double my, int button) {
        if (spinTicks >= 0 || waiting || betsLockedIn()) return false;
        for (int i = 0; i < 7; i++) {
            int x = boxX(i), y = top + 112;
            if (in(mx, my, x, y, x + 38, y + 54)) {
                if (button == 0) {
                    long total = 0;
                    for (long b : bets) total += b;
                    if (bets[i] + bet() > maxBet) {
                        message = "Table max is " + fmt(maxBet);
                        messageTicks = 60;
                    } else if (total + bet() > credits) {
                        message = "Not enough credits";
                        messageTicks = 60;
                    } else {
                        bets[i] += bet();
                    }
                } else {
                    bets[i] = Math.max(0, bets[i] - bet());
                }
                click();
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        int[] lay = layout();
        int len = lay.length;
        int cx = left + W / 2, sy = top + 34;
        int stripL = left + 14, stripR = left + W - 14;
        box(g, stripL - 2, sy - 2, stripR + 2, sy + 46, 0xFF3A2410, 0xFFE8B730);
        g.enableScissor(stripL, sy, stripR, sy + 44);
        double off = offset;
        int first = (int) Math.floor(off) - 8;
        for (int k = first; k <= first + 17; k++) {
            int seg = ((k % len) + len) % len;
            int x = (int) Math.round(cx + (k - off) * SEG_W - SEG_W / 2.0);
            int sym = len == 0 ? 0 : lay[seg];
            g.fill(x + 1, sy + 2, x + SEG_W - 1, sy + 42, COLORS[sym % COLORS.length]);
            String s = symbol(sym);
            if (s.length() > 2) s = s.substring(0, 1);
            int tc = sym == 0 ? BLACK : WHITE;
            g.drawString(font, s, x + SEG_W / 2 - font.width(s) / 2, sy + 18, tc, sym != 0);
            g.fill(x, sy, x + 1, sy + 44, 0xFFE8B730);
        }
        g.disableScissor();
        // pointer
        for (int i = 0; i < 6; i++) g.fill(cx - 6 + i, sy - 10 + i, cx + 6 - i, sy - 9 + i, 0xFFFFE070);
        g.fill(cx - 1, sy - 4, cx + 1, sy + 46, 0x80FFFFFF);

        if (spinTicks < 0 && !waiting && data.getIntOr("result", -1) >= 0) {
            int res = data.getIntOr("result", 0);
            long r = data.getLongOr("lastReturn", 0);
            String s = "Result: " + symbol(lay.length > res ? lay[res] : 0) + (r > 0 ? "  -  you win " + fmt(r) : "");
            g.drawCenteredString(font, s, cx, top + 90, r > 0 ? GOLD : WHITE);
        }

        long[] pays = data.getLongArray("pays").orElse(new long[7]);
        for (int i = 0; i < 7; i++) {
            int x = boxX(i), y = top + 112;
            boolean hover = in(mx, my, x, y, x + 38, y + 54);
            box(g, x, y, x + 38, y + 54, COLORS[i], hover ? WHITE : 0xFFE8B730);
            int tc = i == 0 ? BLACK : WHITE;
            String name = symbol(i), odds = (i < pays.length ? fmtPays(pays[i]) : "?") + ":1";
            g.drawString(font, name, x + 19 - font.width(name) / 2, y + 4, tc, i != 0);
            g.drawString(font, odds, x + 19 - font.width(odds) / 2, y + 14, tc, i != 0);
            drawStake(g, bets[i], x + 19, y + 34);
            long[] others = data.getLongArray("otherBets").orElse(new long[0]);
            if (i < others.length && others[i] > 0) {
                String o = "+" + fmt(others[i]);
                g.drawString(font, o, x + 36 - font.width(o), y + 45, 0xFF9CF0A0, true);
            }
        }
        long total = 0;
        for (long b : bets) total += b;
        g.drawString(font, "Total bet: " + fmt(total), left + 14, top + 172, WHITE, true);
        g.drawString(font, "L-click: add chip   R-click: remove", left + 130, top + 172, GREY, false);
        renderBetControl(g);
    }

    @Override
    protected boolean animating() {
        return spinTicks >= 0;
    }
}
