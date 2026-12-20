package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.HashSet;
import java.util.Set;

public class BlackjackScreen extends CasinoScreen {
    private String lastPhase = "";
    private long lastRound;
    private boolean lastTurn;

    public BlackjackScreen(BlockPos pos) {
        super("blackjack", pos, Component.literal("Blackjack"));
    }

    @Override
    protected void onState(boolean first) {
        String phase = data.getStringOr("phase", "BETTING");
        long round = data.getLongOr("round", 0);
        if (!first && phase.equals("SETTLED") && !lastPhase.equals("SETTLED")) {
            long r = data.getLongOr("lastReturn", 0);
            if (r > 0) winSound(r);
        }
        boolean myTurn = data.getBooleanOr("myTurn", false);
        if (!myTurn && "Your turn".equals(message)) message = "";
        if (!first && myTurn && !lastTurn) sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f);
        else if (!first && (!phase.equals(lastPhase) || round != lastRound)) sound(SoundEvents.BOOK_PAGE_TURN, 1.3f);
        lastPhase = phase;
        lastRound = round;
        lastTurn = myTurn;
    }

    private Set<String> actions() {
        Set<String> s = new HashSet<>();
        ListTag l = data.getListOrEmpty("actions");
        for (int i = 0; i < l.size(); i++) s.add(l.getStringOr(i, ""));
        return s;
    }

    @Override
    protected void addWidgets() {
        String phase = data.getStringOr("phase", "BETTING");
        int by = top + 186;
        if (phase.equals("WATCHING")) return;
        if (phase.equals("BETTING") || phase.equals("SETTLED")) {
            if (betsLockedIn()) {
                button("Take back", left + 20, by, 60, () -> send("cancel"));
                return;
            }
            addBetControl(left + 20, by + 2, "Bet");
            button("DEAL", left + 120, by, 60, () -> {
                CompoundTag t = new CompoundTag();
                t.putLong("bet", bet());
                send("deal", t);
            });
            long last = data.getLongOr("lastBet", 0);
            if (last > 0) button("Rebet " + fmt(last), left + 186, by, 80, () -> {
                CompoundTag t = new CompoundTag();
                t.putLong("bet", last);
                send("deal", t);
            });
        } else if (phase.equals("INSURANCE")) {
            if (!data.getBooleanOr("myTurn", false)) return;
            button("Insurance", left + 70, by, 80, () -> send("insure"));
            button("No insurance", left + 160, by, 90, () -> send("no_insurance"));
        } else {
            if (!data.getBooleanOr("myTurn", false)) return;
            Set<String> a = actions();
            int x = left + 14;
            String[][] acts = {{"HIT", "Hit", "hit"}, {"STAND", "Stand", "stand"}, {"DOUBLE", "Double", "double"},
                    {"SPLIT", "Split", "split"}, {"SURRENDER", "Surrender", "surrender"}};
            for (String[] s : acts) {
                int w = s[1].length() * 6 + 14;
                button(s[1], x, by, w, () -> send(s[2])).active = a.contains(s[0]);
                x += w + 4;
            }
        }
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        drawFit(g, data.getStringOr("rules", ""), left + W / 2, top + 22, W - 24, 0xFFD8E8D0, true);
        g.drawCenteredString(font, "Dealer", left + W / 2, top + 36, GREY);
        int[] dealer = data.getIntArray("dealer").orElse(new int[0]);
        int dx = left + W / 2 - (dealer.length * 16 + 8) / 2;
        for (int i = 0; i < dealer.length; i++) drawCard(g, dealer[i], dx + i * 16, top + 48);
        int dt = data.getIntOr("dealerTotal", -1);
        if (dt > 0) g.drawCenteredString(font, dt > 21 ? "BUST (" + dt + ")" : Integer.toString(dt), left + W / 2, top + 84, dt > 21 ? RED : WHITE);

        ListTag hands = data.getListOrEmpty("hands");
        int active = data.getIntOr("active", 0);
        boolean playing = data.getStringOr("phase", "").equals("PLAYING");
        int n = hands.size();
        int slot = n <= 1 ? 0 : (W - 40) / n;
        for (int i = 0; i < n; i++) {
            CompoundTag h = hands.getCompoundOrEmpty(i);
            int[] cards = h.getIntArray("cards").orElse(new int[0]);
            int cx = n <= 1 ? left + W / 2 : left + 20 + slot * i + slot / 2;
            int x0 = cx - (cards.length * 14 + 10) / 2;
            int y0 = top + 104;
            if (playing && i == active) box(g, x0 - 3, y0 - 3, x0 + cards.length * 14 + 13, y0 + 35, 0x30FFFFFF, GOLD);
            for (int k = 0; k < cards.length; k++) drawCard(g, cards[k], x0 + k * 14, y0 + (k % 2) * 2);
            int total = h.getIntOr("total", 0);
            String outcome = h.getStringOr("outcome", "NONE");
            String label = total > 21 ? "Bust" : (h.getBooleanOr("soft", false) && total < 21 ? "Soft " : "") + total;
            int col = WHITE;
            switch (outcome) {
                case "WIN" -> { label = "WIN " + total; col = GREEN; }
                case "BLACKJACK" -> { label = "BLACKJACK!"; col = GOLD; }
                case "PUSH" -> { label = "Push " + total; col = GREY; }
                case "LOSE", "BUST" -> col = RED;
                case "SURRENDER" -> { label = "Surrendered"; col = GREY; }
                default -> {}
            }
            g.drawCenteredString(font, label, cx, y0 + 40, col);
            drawStake(g, h.getLongOr("bet", 0), cx, y0 + 58);
        }
        long ins = data.getLongOr("insurance", 0);
        if (ins > 0) g.drawString(font, "Insurance " + fmt(ins), left + 14, top + 150, GREY, false);
        renderSeats(g);
        String phase = data.getStringOr("phase", "BETTING");
        String hint = null;
        if (phase.equals("WATCHING")) hint = "Hand in progress - you're in on the next deal";
        else if (betsLockedIn()) hint = "Bet in - waiting for the other players";
        else if (n == 0) hint = "Place your bet and deal";
        else if ((playing || phase.equals("INSURANCE")) && !data.getBooleanOr("myTurn", false)) hint = "Waiting for the other players";
        if (hint != null) {
            int by = top + 190;
            if (n == 0 && !phase.equals("WATCHING")) g.drawCenteredString(font, hint, left + W / 2, top + 120, GREY);
            else if (betsLockedIn()) drawFit(g, hint, left + 88, by, W - 98, GREY, false);
            else g.drawCenteredString(font, hint, left + W / 2, by, GREY);
        }
        renderBetControl(g);
    }

    /** The other players' hands, in two columns beside the dealer. */
    private void renderSeats(GuiGraphics g) {
        ListTag seats = data.getListOrEmpty("seats");
        for (int i = 0; i < seats.size() && i < 8; i++) {
            CompoundTag c = seats.getCompoundOrEmpty(i);
            boolean right = i % 2 == 1;
            int x = right ? left + W - 104 : left + 10;
            int y = top + 36 + (i / 2) * 18;
            boolean turn = c.getBooleanOr("turn", false);
            if (turn) box(g, x - 2, y - 2, x + 96, y + 16, 0x30FFFFFF, GOLD);
            drawFit(g, c.getStringOr("name", "?"), x, y, 94, turn ? GOLD : 0xFF9CF0A0, false);
            drawFit(g, c.getStringOr("text", ""), x, y + 8, 94, WHITE, false);
        }
    }
}
