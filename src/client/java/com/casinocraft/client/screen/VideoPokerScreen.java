package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class VideoPokerScreen extends CasinoScreen {
    private int hold;
    private int coins = 5;
    private String lastPhase = "";

    public VideoPokerScreen(BlockPos pos) {
        super("video_poker", pos, Component.literal("Video Poker - Jacks or Better"));
        stepIndex = 0;
    }

    private String phase() {
        return data.getStringOr("phase", "BETTING");
    }

    @Override
    protected void onState(boolean first) {
        String ph = phase();
        if (first) coins = data.getIntOr("maxCoins", 5);
        coins = Math.min(coins, data.getIntOr("maxCoins", 5));
        if (!ph.equals(lastPhase)) {
            if (ph.equals("DRAW")) hold = 0;
            if (!first) sound(SoundEvents.BOOK_PAGE_TURN, 1.5f);
            if (!first && ph.equals("DONE")) winSound(data.getLongOr("lastReturn", 0));
        }
        lastPhase = ph;
    }

    @Override
    protected void addWidgets() {
        int by = top + 190;
        boolean draw = phase().equals("DRAW");
        addBetControl(left + 14, by + 2, "Coin value");
        button("Bet One", left + 110, by, 50, () -> coins = coins % data.getIntOr("maxCoins", 5) + 1).active = !draw;
        button("Bet Max", left + 164, by, 50, () -> {
            coins = data.getIntOr("maxCoins", 5);
            deal();
        }).active = !draw;
        button(draw ? "DRAW" : "DEAL", left + 218, by, 50, () -> {
            if (phase().equals("DRAW")) {
                CompoundTag t = new CompoundTag();
                t.putInt("hold", hold);
                send("draw", t);
            } else {
                deal();
            }
        });
        button("Hint", left + 272, by, 34, () -> hold = data.getIntOr("hint", 0)).active = draw;
    }

    private void deal() {
        CompoundTag t = new CompoundTag();
        t.putLong("coin", bet());
        t.putInt("coins", coins);
        send("deal", t);
    }

    @Override
    protected boolean clicked(double mx, double my, int button) {
        if (!phase().equals("DRAW")) return false;
        for (int i = 0; i < 5; i++) {
            int x = left + 31 + i * 54, y = top + 110;
            if (in(mx, my, x, y, x + 42, y + 56)) {
                hold ^= 1 << i;
                click();
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        ListTag pay = data.getListOrEmpty("paytable");
        int maxCoins = data.getIntOr("maxCoins", 5);
        int px = left + 14, py = top + 20;
        box(g, px, py, left + W - 14, py + 86, 0xFF0A1450, 0xFFFFCC33);
        String result = data.getStringOr("result", "");
        int colW = (W - 28 - 110) / maxCoins;
        for (int c = 0; c < maxCoins; c++) {
            if (c + 1 == coins) g.fill(px + 110 + c * colW, py + 1, px + 110 + (c + 1) * colW, py + 85, 0xFF3040A0);
        }
        for (int i = 0; i < pay.size(); i++) {
            CompoundTag row = pay.getCompoundOrEmpty(i);
            String name = row.getStringOr("name", "");
            int y = py + 4 + i * 9;
            boolean hit = name.equals(result) && !phase().equals("BETTING");
            int col = hit && (ticks / 5) % 2 == 0 ? WHITE : 0xFFFFE070;
            g.drawString(font, name.toUpperCase(), px + 4, y, col, false);
            long[] pays = row.getLongArray("pays").orElse(new long[0]);
            for (int c = 0; c < pays.length && c < maxCoins; c++) {
                String s = fmtPays(pays[c]);
                g.drawString(font, s, px + 110 + (c + 1) * colW - 4 - font.width(s), y, col, false);
            }
        }
        int[] hand = data.getIntArray("hand").orElse(null);
        for (int i = 0; i < 5; i++) {
            int x = left + 31 + i * 54, y = top + 110;
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(x, y);
            pose.scale(1.75f, 1.75f);
            drawCard(g, hand == null ? -1 : hand[i], 0, 0);
            pose.popMatrix();
            if ((hold & (1 << i)) != 0 && phase().equals("DRAW")) {
                g.fill(x + 1, y + 58, x + 41, y + 68, 0xFFFFCC33);
                g.drawString(font, "HELD", x + 21 - font.width("HELD") / 2, y + 59, BLACK, false);
            }
        }
        String status = "";
        int sc = GREY;
        if (phase().equals("DONE")) {
            long r = data.getLongOr("lastReturn", 0);
            status = r > 0 ? result.toUpperCase() + " - WIN " + fmt(r) : "GAME OVER";
            sc = r > 0 ? GOLD : GREY;
        } else if (phase().equals("DRAW")) {
            status = "Click cards to hold";
        }
        g.drawString(font, status, left + W - 14 - font.width(status), top + 180, sc, true);
        g.drawString(font, coins + " coin" + (coins == 1 ? "" : "s") + " = " + fmt(bet() * coins), left + 110, top + 180, WHITE, true);
        renderBetControl(g);
    }
}
