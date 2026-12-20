package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** The loan shark: borrow credits, see what you owe and when, and pay it back in credits or cash. */
public class LoanScreen extends CasinoScreen {
    public LoanScreen(BlockPos pos) {
        super("loan_shark", pos, Component.literal("The Loan Shark"));
    }

    private long owed() {
        return data.getLongOr("owed", 0);
    }

    @Override
    protected void addWidgets() {
        long[] amounts = data.getLongArray("amounts").orElse(new long[0]);
        int interest = data.getIntOr("interest", 20);
        boolean enabled = data.getBooleanOr("enabled", true);
        int x = left + 16, y = top + 112;
        if (owed() <= 0) {
            for (int i = 0; i < amounts.length && i < 4; i++) {
                final int idx = i;
                long a = amounts[i];
                var b = button("Borrow " + fmt(a) + "  (repay " + fmt(a + a * interest / 100) + ")", x, y + i * 20, W - 32, () -> {
                    CompoundTag t = new CompoundTag();
                    t.putInt("i", idx);
                    click();
                    send("borrow", t);
                });
                b.active = enabled;
            }
            return;
        }
        int half = (W - 40) / 2;
        long cash = data.getLongOr("cash", 0);
        pay("Pay 1,000 in credits", "repay_credits", 1000, x, y, half, credits > 0);
        pay("Pay it all in credits", "repay_credits", owed(), x, y + 20, half, credits > 0);
        pay("Pay $1,000 in cash", "repay_cash", 1000, x + half + 8, y, half, cash > 0);
        pay("Pay it all in cash", "repay_cash", owed(), x + half + 8, y + 20, half, cash > 0);
    }

    private void pay(String label, String action, long amount, int x, int y, int w, boolean active) {
        var b = button(label, x, y, w, () -> {
            CompoundTag t = new CompoundTag();
            t.putLong("amount", amount);
            click();
            send(action, t);
        });
        b.active = active;
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        int x = left + 16, y = top + 28;
        int interest = data.getIntOr("interest", 20), days = data.getIntOr("dueDays", 3), fee = data.getIntOr("lateFee", 10);
        box(g, x - 4, y - 4, left + W - 12, y + 64, 0x80000000, 0xFF8A6A9A);
        if (owed() <= 0) {
            g.drawString(font, "Need a little something to play with?", x, y, 0xFFE0D0F0, false);
            drawFit(g, "I lend credits at " + interest + "%. Pay me back within " + days + " days.", x, y + 14, W - 40, WHITE, false);
            drawFit(g, "Late? " + fee + "% of the loan is added every day,", x, y + 28, W - 40, 0xFFD0D0D0, false);
            drawFit(g, "and my boys come looking for you once a day.", x, y + 40, W - 40, 0xFFD0D0D0, false);
            drawFit(g, "If they catch you, they take it from your casino balance.", x, y + 52, W - 40, 0xFFD0D0D0, false);
            if (!data.getBooleanOr("enabled", true)) g.drawString(font, "He isn't lending right now.", x, top + 100, RED, false);
            else g.drawString(font, "Pick an amount:", x, top + 100, GOLD, false);
            return;
        }
        long dueIn = data.getLongOr("dueIn", 0);
        g.drawString(font, "You owe", x, y, 0xFFE0D0F0, false);
        String o = fmt(owed());
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y + 12);
        pose.scale(2f, 2f);
        g.drawString(font, o, 0, 0, dueIn < 0 ? RED : GOLD, false);
        pose.popMatrix();
        g.drawString(font, "Borrowed " + fmt(data.getLongOr("borrowed", 0)), x, y + 34, 0xFFD0D0D0, false);
        String when;
        int c;
        if (dueIn >= 0) {
            long d = dueIn / 24000, h = (dueIn % 24000) / 1000;
            when = "Due in " + (d > 0 ? d + (d == 1 ? " day " : " days ") : "") + h + (h == 1 ? " hour" : " hours");
            c = dueIn < 24000 ? 0xFFFFC040 : GREEN;
        } else {
            long d = -dueIn / 24000 + 1;
            when = "LATE by " + d + (d == 1 ? " day" : " days") + " - his enforcers are looking for you";
            c = RED;
        }
        drawFit(g, when, x, y + 48, W - 40, c, false);
        g.drawString(font, "Cash on you: $" + fmt(data.getLongOr("cash", 0)), x, top + 98, 0xFFD0D0D0, false);
    }
}
