package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class BaccaratScreen extends ChipLayoutScreen {
    private long lastN;
    private boolean waiting;
    private int reveal = 99;

    public BaccaratScreen(BlockPos pos) {
        super("baccarat", pos, Component.literal("Baccarat"));
        stepIndex = 4;
    }

    @Override
    protected void onState(boolean first) {
        String tie = data.getStringOr("tiePays", "8"), pair = data.getStringOr("pairPays", "11");
        areas.clear();
        area("ppair", "P PAIR", 14, 112, 62, 150, 0xFF203a80, pair + ":1");
        area("player", "PLAYER", 66, 112, 136, 150, 0xFF2050b0, "1:1");
        area("tie", "TIE", 140, 112, 180, 150, 0xFF207a40, tie + ":1");
        area("banker", "BANKER", 184, 112, 254, 150, 0xFFa02028, "1:1 -comm");
        area("bpair", "B PAIR", 258, 112, 306, 150, 0xFF801820, pair + ":1");
        sharedStakes(new String[]{"player", "banker", "tie", "ppair", "bpair"});
        long n = data.getLongOr("n", 0);
        if (first) {
            lastN = n;
            return;
        }
        waiting = false;
        // Anyone's deal at this table is dealt on our screen too.
        if (n != lastN) {
            lastN = n;
            reveal = 0;
        }
    }

    @Override
    protected boolean canBet() {
        return !waiting && reveal >= 6 * 8 && !betsLockedIn();
    }

    @Override
    public void tick() {
        super.tick();
        if (reveal < 6 * 8) {
            reveal++;
            if (reveal % 8 == 0) sound(SoundEvents.BOOK_PAGE_TURN, 1.4f);
            if (reveal == 6 * 8) {
                winSound(data.getLongOr("lastReturn", 0));
                rebuildWidgets();
            }
        }
    }

    @Override
    protected void addWidgets() {
        int by = top + 190;
        addBetControl(left + 14, by + 2, "Chip");
        if (betsLockedIn()) button("Take back", left + 112, by, 60, () -> send("cancel")).active = !waiting && reveal >= 6 * 8;
        else button("DEAL", left + 112, by, 60, this::deal).active = canBet();
        button("Clear", left + 176, by, 44, stakes::clear).active = canBet();
        button("Rebet", left + 224, by, 44, this::restoreStakes).active = canBet() && !lastStakes.isEmpty();
    }

    private void deal() {
        if (stakes.isEmpty()) {
            message = "Click Player, Banker or Tie to bet";
            return;
        }
        CompoundTag t = new CompoundTag();
        stakes.forEach(t::putLong);
        rememberStakes();
        waiting = true;
        send("deal", t);
        rebuildWidgets();
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        drawFit(g, data.getStringOr("rules", ""), left + W / 2, top + 22, W - 24, 0xFFE8D0C0, true);
        int[] p = data.getIntArray("player").orElse(new int[0]);
        int[] b = data.getIntArray("banker").orElse(new int[0]);
        // Deal order: P1, B1, P2, B2, P3, B3
        int shownP = 0, shownB = 0;
        int steps = reveal >= 48 ? 99 : reveal / 8 + 1;
        int order = 0;
        for (int i = 0; i < 3; i++) {
            if (i < p.length && order++ < steps) shownP++;
            if (i < b.length && order++ < steps) shownB++;
        }
        g.drawCenteredString(font, "PLAYER", left + 80, top + 36, 0xFF80A8FF);
        g.drawCenteredString(font, "BANKER", left + 240, top + 36, 0xFFFF8080);
        for (int i = 0; i < shownP; i++) drawCard(g, p[i], left + 46 + i * 24, top + 48);
        for (int i = 0; i < shownB; i++) drawCard(g, b[i], left + 206 + i * 24, top + 48);
        if (reveal >= 48 && p.length > 0) {
            int pt2 = data.getIntOr("playerTotal", 0), bt = data.getIntOr("bankerTotal", 0);
            g.drawCenteredString(font, Integer.toString(pt2), left + 80, top + 86, pt2 > bt ? GOLD : WHITE);
            g.drawCenteredString(font, Integer.toString(bt), left + 240, top + 86, bt > pt2 ? GOLD : WHITE);
            String res = pt2 > bt ? "PLAYER WINS" : bt > pt2 ? "BANKER WINS" : "TIE";
            g.drawCenteredString(font, res, left + W / 2, top + 64, GOLD);
        }
        renderAreas(g, mx, my);

        // Bead road
        String road = data.getStringOr("road", "");
        int rx = left + 14, ry = top + 156;
        g.drawString(font, "Road", rx, ry + 2, GREY, false);
        for (int i = 0; i < road.length(); i++) {
            int x = rx + 28 + (i % 24) * 11, y = ry + (i / 24) * 11;
            char c = road.charAt(i);
            int col = c == 'P' ? 0xFF2050D0 : c == 'B' ? 0xFFC02028 : 0xFF20A040;
            g.fill(x, y, x + 9, y + 9, col);
            g.drawCenteredString(font, String.valueOf(c), x + 5, y + 1, WHITE);
        }
        g.drawString(font, "Total bet: " + fmt(totalStake()), left + 210, top + 178, WHITE, true);
        renderBetControl(g);
    }

    @Override
    protected boolean animating() {
        return reveal < 6 * 8;
    }
}
