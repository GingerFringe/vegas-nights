package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.Random;

public class SlotsScreen extends CasinoScreen {
    private final int[] shown = {6, 6, 6};
    private int[] target = {6, 6, 6};
    private int spinTicks = -1;
    private boolean waiting;
    private long lastWin;
    private final Random rnd = new Random();

    public SlotsScreen(BlockPos pos) {
        super("slots", pos, Component.literal("Slot Machine"));
        stepIndex = 2;
    }

    private long lastN;

    @Override
    protected void onState(boolean first) {
        int[] reels = data.getIntArray("reels").orElse(new int[]{6, 6, 6});
        long n = data.getLongOr("n", 0);
        if (first) {
            lastN = n;
            System.arraycopy(reels, 0, shown, 0, 3);
            lastWin = data.getLongOr("win", 0);
            return;
        }
        if (waiting) {
            if (n != lastN) {
                lastN = n;
                target = reels;
                spinTicks = 0;
            } else {
                waiting = false; // the spin was refused: put the reels back
                System.arraycopy(reels, 0, shown, 0, 3);
            }
        }
    }

    @Override
    protected void addWidgets() {
        addBetControl(left + 20, top + 160, "Bet per spin");
        button(spinTicks >= 0 || waiting ? "..." : "SPIN", left + 120, top + 156, 80, this::spin).active = spinTicks < 0 && !waiting;
    }

    private void spin() {
        CompoundTag t = new CompoundTag();
        t.putLong("bet", bet());
        waiting = true;
        message = "";
        send("spin", t);
        sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f);
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        if (spinTicks >= 0) {
            spinTicks++;
            for (int i = 0; i < 3; i++) {
                if (spinTicks < 14 + i * 8) {
                    shown[i] = rnd.nextInt(8);
                } else if (spinTicks == 14 + i * 8) {
                    shown[i] = target[i];
                    sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.0f);
                }
            }
            if (spinTicks > 14 + 16) {
                spinTicks = -1;
                waiting = false;
                lastWin = data.getLongOr("win", 0);
                winSound(lastWin);
                rebuildWidgets();
            }
        } else if (waiting && ticks % 2 == 0) {
            for (int i = 0; i < 3; i++) shown[i] = rnd.nextInt(8);
        }
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        int rx = left + 22, ry = top + 40;
        box(g, rx - 6, ry - 6, rx + 3 * 46 + 2, ry + 52, 0xFF101010, GOLD);
        for (int i = 0; i < 3; i++) {
            int x = rx + i * 46;
            g.fill(x, ry, x + 42, ry + 46, 0xFFF4F1E8);
            g.fill(x, ry, x + 42, ry + 4, 0xFFCCC8BC);
            g.fill(x, ry + 42, x + 42, ry + 46, 0xFFCCC8BC);
            drawSymbol(g, shown[i], x + 5, ry + 7, 32);
        }
        g.fill(rx - 4, ry + 22, rx + 3 * 46, ry + 23, 0x80FF2020);
        boolean done = spinTicks < 0 && !waiting;
        if (done && lastWin > 0) {
            int c = (ticks / 4) % 2 == 0 ? GOLD : WHITE;
            g.drawCenteredString(font, "WIN " + fmt(lastWin), rx + 68, ry + 60, c);
        } else if (done && data.contains("reels")) {
            g.drawCenteredString(font, "Spin again!", rx + 68, ry + 60, GREY);
        }
        renderBetControl(g);

        // Paytable
        int px = left + 186, py = top + 26;
        box(g, px - 4, py - 4, left + W - 10, py + 124, DARK, GOLD);
        g.drawString(font, "PAYS (x bet)", px, py, GOLD, false);
        ListTag pay = data.getListOrEmpty("paytable");
        for (int i = 0; i < pay.size(); i++) {
            CompoundTag row = pay.getCompoundOrEmpty(i);
            int[] p = row.getIntArray("p").orElse(new int[3]);
            int y = py + 12 + i * 11;
            for (int k = 0; k < 3; k++) {
                int sx = px + k * 12;
                if (p[k] >= 0) drawSymbol(g, p[k], sx, y, 10);
                else if (p[k] == -2) g.drawString(font, "B", sx + 2, y + 1, GREY, false);
                else g.drawString(font, "-", sx + 3, y + 1, GREY, false);
            }
            if (p[0] == -2) g.drawString(font, "any bars", px + 40, y + 1, GREY, false);
            String x = row.getStringOr("x", "");
            g.drawString(font, x, left + W - 16 - font.width(x), y + 1, WHITE, false);
        }
    }

    @Override
    protected boolean animating() {
        return spinTicks >= 0;
    }
}
