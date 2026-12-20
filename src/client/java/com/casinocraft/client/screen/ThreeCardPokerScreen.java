package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class ThreeCardPokerScreen extends ChipLayoutScreen {
    private String lastPhase = "BETTING";

    public ThreeCardPokerScreen(BlockPos pos) {
        super("three_card_poker", pos, Component.literal("Three Card Poker"));
        stepIndex = 4;
        area("pairPlus", "PAIR PLUS", 40, 142, 110, 176, 0xFF6a2a90, null);
        area("ante", "ANTE", 125, 142, 195, 176, 0xFF1e3a8a, null);
    }

    private String phase() {
        return data.getStringOr("phase", "BETTING");
    }

    @Override
    protected void onState(boolean first) {
        String ph = phase();
        if (!first && !ph.equals(lastPhase)) {
            sound(SoundEvents.BOOK_PAGE_TURN, 1.3f);
            if (ph.equals("DONE")) winSound(data.getLongOr("lastReturn", 0));
        }
        lastPhase = ph;
    }

    @Override
    protected boolean canBet() {
        return !phase().equals("DECIDE");
    }

    @Override
    protected void addWidgets() {
        int by = top + 190;
        if (phase().equals("DECIDE")) {
            button("PLAY (" + fmt(data.getLongOr("ante", 0)) + ")", left + 90, by, 80, () -> send("play"));
            button("FOLD", left + 176, by, 60, () -> send("fold"));
        } else {
            addBetControl(left + 14, by + 2, "Chip");
            button("DEAL", left + 112, by, 60, this::deal);
            button("Clear", left + 176, by, 44, stakes::clear);
            button("Rebet", left + 224, by, 44, this::restoreStakes).active = !lastStakes.isEmpty();
        }
    }

    private void deal() {
        if (stakes.isEmpty()) {
            message = "Bet the Ante and/or Pair Plus";
            return;
        }
        CompoundTag t = new CompoundTag();
        t.putLong("ante", stakes.getOrDefault("ante", 0L));
        t.putLong("pairPlus", stakes.getOrDefault("pairPlus", 0L));
        rememberStakes();
        send("deal", t);
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        drawFit(g, data.getStringOr("anteTable", ""), left + W / 2, top + 20, W - 24, 0xFFD0D8F0, true);
        drawFit(g, data.getStringOr("ppTable", ""), left + W / 2, top + 30, W - 24, 0xFFD0D8F0, true);
        String ph = phase();
        g.drawCenteredString(font, "Dealer", left + W / 2, top + 42, GREY);
        int[] dealer = data.getIntArray("dealer").orElse(null);
        for (int i = 0; i < 3; i++) {
            int c = dealer != null ? dealer[i] : -1;
            if (!ph.equals("BETTING")) drawCard(g, c, left + W / 2 - 40 + i * 28, top + 52);
        }
        if (dealer != null) g.drawCenteredString(font, data.getStringOr("dealerHand", ""), left + W / 2, top + 88, WHITE);
        int[] player = data.getIntArray("player").orElse(null);
        if (player != null) {
            for (int i = 0; i < 3; i++) drawCard(g, player[i], left + W / 2 - 40 + i * 28, top + 96);
            g.drawString(font, data.getStringOr("playerHand", ""), left + W / 2 + 48, top + 108, GOLD, true);
        }
        if (ph.equals("DONE")) g.drawCenteredString(font, data.getStringOr("result", ""), left + W / 2, top + 131, WHITE);
        if (ph.equals("DECIDE") && stakes.isEmpty()) {
            // Show the committed bets from the server
            drawStake(g, data.getLongOr("ante", 0), left + 160, top + 162);
            drawStake(g, data.getLongOr("pairPlus", 0), left + 75, top + 162);
        }
        renderAreas(g, mx, my);
        long play = data.getLongOr("play", 0);
        box(g, left + 210, top + 142, left + 280, top + 176, 0xFF102050, 0xFF808080);
        g.drawCenteredString(font, "PLAY", left + 245, top + 145, play > 0 ? WHITE : GREY);
        if (play <= 0) g.drawCenteredString(font, "1:1", left + 245, top + 155, 0xFF8090B0);
        drawStake(g, play, left + 245, top + 162);
        renderBetControl(g);
    }
}
