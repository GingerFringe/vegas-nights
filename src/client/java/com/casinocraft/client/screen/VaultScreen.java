package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** The bank vault door: what a heist needs, and the button to start one. */
public class VaultScreen extends CasinoScreen {
    public VaultScreen(BlockPos pos) {
        super("vault", pos, Component.literal("First Casino Bank - Vault"));
    }

    @Override
    protected String headerFunds() {
        return "";
    }

    @Override
    protected void addWidgets() {
        if (data.getBooleanOr("running", false)) {
            button("Back to it", left + W / 2 - 50, top + H - 40, 100, this::onClose);
            return;
        }
        var b = button("Start the heist", left + W / 2 - 70, top + H - 40, 140, () -> {
            click();
            send("start");
        });
        b.active = data.getBooleanOr("ready", false);
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        int x = left + 18, y = top + 26;
        if (data.getBooleanOr("running", false)) {
            boolean escape = "ESCAPE".equals(data.getStringOr("phase", ""));
            g.drawCenteredString(font, escape ? "The vault is open!" : "Heist in progress", left + W / 2, y + 20, escape ? GOLD : RED);
            String s = escape ? "Grab the loot and deal with the Head of Security."
                    : "Drill: " + data.getIntOr("pct", 0) + "% - stay within 10 blocks of the door or it stalls.";
            drawFit(g, s, left + W / 2, y + 40, W - 30, WHITE, true);
            g.drawCenteredString(font, "Crew: " + data.getIntOr("crew", 1), left + W / 2, y + 56, 0xFFD0D0D0);
            return;
        }
        drawFit(g, "Crack the vault: drill for " + data.getIntOr("drill", 90) + "s while guards pour in.", x, y, W - 36, 0xFFFFD0D0, false);
        drawFit(g, "Payout: $" + fmt(data.getLongOr("reward", 0)) + " in cash, plus gold, diamonds and emeralds.", x, y + 11, W - 36, 0xFFD0D0D0, false);
        g.drawString(font, "Requirements", x, y + 28, GOLD, false);
        var checks = data.getListOrEmpty("checks");
        for (int i = 0; i < checks.size(); i++) {
            CompoundTag c = checks.getCompoundOrEmpty(i);
            boolean ok = c.getBooleanOr("ok", false);
            int ry = y + 42 + i * 15;
            box(g, x, ry - 1, x + 10, ry + 9, ok ? 0xFF1E5A2A : 0xFF5A1E1E, ok ? GREEN : RED);
            g.drawCenteredString(font, ok ? "\u2714" : "\u2718", x + 5, ry, ok ? GREEN : RED);
            g.drawString(font, c.getStringOr("label", ""), x + 16, ry, ok ? WHITE : 0xFFB0B0B0, false);
            String d = c.getStringOr("detail", "");
            if (!ok && !d.isEmpty()) {
                int w = font.width(d);
                g.drawString(font, d, left + W - 18 - w, ry, 0xFFFF9090, false);
            }
        }
    }
}
