package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class KenoScreen extends CasinoScreen {
    private static final int CW = 20, CH = 15, GX = 14, GY = 24;
    private final List<Integer> picks = new ArrayList<>();
    private int revealed = 20;
    private int revealTicks = -1;
    private boolean waiting;
    private long lastN;
    private final Random rnd = new Random();

    public KenoScreen(BlockPos pos) {
        super("keno", pos, Component.literal("Keno"));
        stepIndex = 3;
    }

    @Override
    protected void onState(boolean first) {
        long n = data.getLongOr("n", 0);
        if (first) {
            lastN = n;
            for (int p : data.getIntArray("picks").orElse(new int[0])) picks.add(p);
            return;
        }
        if (waiting) {
            waiting = false;
            if (n != lastN) {
                lastN = n;
                revealed = 0;
                revealTicks = 0;
            }
        }
    }

    @Override
    protected void addWidgets() {
        boolean busy = waiting || revealTicks >= 0;
        addBetControl(left + 14, top + 192, "Bet");
        button("Quick Pick", left + 110, top + 190, 60, this::quickPick).active = !busy;
        button("Clear", left + 174, top + 190, 40, picks::clear).active = !busy;
        button(busy ? "..." : "PLAY", left + 218, top + 190, 88, this::play).active = !busy;
    }

    private void quickPick() {
        int n = picks.isEmpty() ? 6 : picks.size();
        picks.clear();
        while (picks.size() < n) {
            int k = 1 + rnd.nextInt(80);
            if (!picks.contains(k)) picks.add(k);
        }
        click();
    }

    private void play() {
        if (picks.isEmpty()) {
            message = "Mark 1 to 10 numbers";
            messageTicks = 60;
            return;
        }
        CompoundTag t = new CompoundTag();
        t.putIntArray("picks", picks.stream().mapToInt(Integer::intValue).toArray());
        t.putLong("bet", bet());
        waiting = true;
        send("play", t);
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        if (revealTicks >= 0) {
            revealTicks++;
            if (revealTicks % 3 == 0 && revealed < 20) {
                revealed++;
                int[] drawn = data.getIntArray("drawn").orElse(new int[0]);
                boolean hit = revealed <= drawn.length && picks.contains(drawn[revealed - 1]);
                sound(hit ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HAT.value(), hit ? 1.5f : 1.2f);
            }
            if (revealed >= 20) {
                revealTicks = -1;
                winSound(data.getLongOr("lastReturn", 0));
                rebuildWidgets();
            }
        }
    }

    @Override
    protected boolean clicked(double mx, double my, int button) {
        if (waiting || revealTicks >= 0) return false;
        int gx = (int) Math.floor((mx - left - GX) / CW), gy = (int) Math.floor((my - top - GY) / CH);
        if (gx < 0 || gx >= 10 || gy < 0 || gy >= 8) return false;
        Integer n = gy * 10 + gx + 1;
        if (picks.contains(n)) {
            picks.remove(n);
        } else if (picks.size() < 10) {
            picks.add(n);
        } else {
            message = "At most 10 spots";
            messageTicks = 40;
        }
        click();
        return true;
    }

    private boolean drawnShown(int num) {
        int[] drawn = data.getIntArray("drawn").orElse(new int[0]);
        for (int i = 0; i < Math.min(revealed, drawn.length); i++) if (drawn[i] == num) return true;
        return false;
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        boolean showDraw = !waiting;
        int caught = 0;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 10; x++) {
                int num = y * 10 + x + 1;
                int x1 = left + GX + x * CW, y1 = top + GY + y * CH;
                boolean picked = picks.contains(num);
                boolean drawn = showDraw && drawnShown(num);
                int fill = picked && drawn ? 0xFFE8B730 : picked ? 0xFF2050C0 : drawn ? 0xFFB02020 : (y < 4 ? 0xFFF0EAD8 : 0xFFE0E8F0);
                if (picked && drawn) caught++;
                boolean hover = in(mx, my, x1, y1, x1 + CW, y1 + CH);
                box(g, x1, y1, x1 + CW, y1 + CH, fill, hover ? WHITE : 0xFF404040);
                int tc = picked || drawn ? WHITE : BLACK;
                String ns = Integer.toString(num);
                g.drawString(font, ns, x1 + CW / 2 - font.width(ns) / 2, y1 + 4, tc, tc != BLACK);
            }
        }
        // pay table for the current number of spots
        int px = left + 222, py = top + 24;
        box(g, px, py, left + W - 14, py + 120, 0xC0101830, 0xFFE8B730);
        int spots = picks.size();
        g.drawCenteredString(font, spots == 0 ? "Mark numbers" : spots + " spot" + (spots == 1 ? "" : "s"), px + 42, py + 3, GOLD);
        g.drawString(font, "Catch", px + 4, py + 14, GREY, false);
        g.drawString(font, "Pays", px + 50, py + 14, GREY, false);
        if (spots > 0) {
            CompoundTag pays = data.getCompoundOrEmpty("pays");
            long[] row = pays.getLongArray(Integer.toString(spots)).orElse(new long[0]);
            int line = 0;
            int lastCatch = revealTicks < 0 && !waiting ? data.getIntOr("catches", -1) : -1;
            boolean sameTicket = data.getIntArray("picks").orElse(new int[0]).length == spots;
            for (int c = row.length - 1; c >= 0; c--) {
                if (row[c] <= 0) continue;
                int ly = py + 25 + line * 9;
                boolean hit = sameTicket && c == lastCatch;
                int col = hit ? 0xFF60FF60 : WHITE;
                g.drawString(font, Integer.toString(c), px + 14, ly, col, false);
                g.drawString(font, "x" + fmtPays(row[c]), px + 50, ly, col, false);
                line++;
            }
        }
        g.drawString(font, "Pays x bet", px + 4, py + 108, GREY, false);
        String s;
        int col = WHITE;
        if (waiting) {
            s = "Drawing...";
        } else if (revealTicks >= 0) {
            s = "Ball " + revealed + " of 20   caught " + caught;
        } else if (data.getLongOr("n", 0) > 0) {
            long r = data.getLongOr("lastReturn", 0);
            s = "Caught " + data.getIntOr("catches", 0) + (r > 0 ? " - you win " + fmt(r) : " - no win");
            col = r > 0 ? GOLD : WHITE;
        } else {
            s = "Mark 1 to 10 numbers, then play";
        }
        g.drawString(font, s, left + GX, top + 150, col, true);
        g.drawString(font, "Spots: " + spots + "/10", left + 222, top + 150, GREY, false);
        renderBetControl(g);
    }

    @Override
    protected boolean animating() {
        return revealTicks >= 0;
    }
}
