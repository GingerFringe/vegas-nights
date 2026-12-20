package com.casinocraft.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Standard and crapless craps. Bets go straight onto the server's table. */
public class CrapsScreen extends CasinoScreen {
    private record Area(String bet, String label, String sub, int x1, int y1, int x2, int y2, int colour) {}

    private final boolean crapless;
    private final List<Area> areas = new ArrayList<>();
    private long lastN;
    private int rollTick = -1;
    private int d1 = 3, d2 = 4;
    private final Random rnd = new Random();

    public CrapsScreen(String id, BlockPos pos, boolean crapless) {
        super(id, pos, Component.literal(crapless ? "Crapless Craps" : "Craps"));
        this.crapless = crapless;
        stepIndex = 4;
        int[] nums = crapless ? new int[]{2, 3, 4, 5, 6, 8, 9, 10, 11, 12} : new int[]{4, 5, 6, 8, 9, 10};
        int w = 292 / nums.length;
        for (int i = 0; i < nums.length; i++) {
            int n = nums[i];
            String pays = switch (n) {
                case 4, 10 -> "9:5";
                case 5, 9 -> "7:5";
                case 6, 8 -> "7:6";
                case 2, 12 -> "11:2";
                default -> "11:4";
            };
            areas.add(new Area("PLACE_" + n, n == 6 ? "SIX" : n == 9 ? "NINE" : Integer.toString(n), pays, 14 + i * w, 32, 14 + (i + 1) * w - 2, 66, 0xFF145a2c));
        }
        areas.add(new Area("COME", "COME", "1:1", 14, 70, crapless ? 200 : 140, 92, 0xFF1a6a34));
        if (!crapless) areas.add(new Area("DONT_COME", "DON'T COME", "bar 12", 144, 70, 200, 92, 0xFF303030));
        areas.add(new Area("FIELD", "FIELD 2 3 4 9 10 11 12", null, 14, 96, 200, 118, 0xFF1a6a34));
        if (!crapless) areas.add(new Area("DONT_PASS", "DON'T PASS BAR", "bar 12", 14, 122, 200, 138, 0xFF303030));
        areas.add(new Area("PASS", "PASS LINE", null, 14, crapless ? 122 : 142, 200, 158, 0xFF1a6a34));
        areas.add(new Area("PASS_ODDS", "PASS ODDS", "true odds", 14, 162, crapless ? 200 : 105, 180, 0xFF124a26));
        if (!crapless) areas.add(new Area("DONT_ODDS", "LAY ODDS", "true odds", 109, 162, 200, 180, 0xFF2a2a2a));
        String[][] props = {{"ANY_SEVEN", "ANY 7", "4:1"}, {"ANY_CRAPS", "ANY CRAPS", "7:1"}, {"YO", "YO 11", "15:1"},
                {"HARD_4", "HARD 4", "7:1"}, {"HARD_6", "HARD 6", "9:1"}, {"HARD_8", "HARD 8", "9:1"}, {"HARD_10", "HARD 10", "7:1"}};
        for (int i = 0; i < props.length; i++) {
            int col = i % 2, row = i / 2;
            int x = 206 + col * 51, y = 70 + row * 22;
            areas.add(new Area(props[i][0], props[i][1], props[i][2], x, y, x + 49, y + 20, i < 3 ? 0xFF7a1a1a : 0xFF5a1a5a));
        }
    }

    @Override
    protected void onState(boolean first) {
        long n = data.getLongOr("n", 0);
        if (first || n == lastN) {
            if (rollTick < 0) {
                d1 = data.getIntOr("d1", 3);
                d2 = data.getIntOr("d2", 4);
            }
            lastN = n;
            return;
        }
        lastN = n;
        rollTick = 0;
        sound(SoundEvents.ARMADILLO_SCUTE_DROP, 1.4f);
    }

    @Override
    public void tick() {
        super.tick();
        if (rollTick >= 0) {
            rollTick++;
            if (rollTick < 18) {
                d1 = rnd.nextInt(6) + 1;
                d2 = rnd.nextInt(6) + 1;
            } else {
                d1 = data.getIntOr("d1", 3);
                d2 = data.getIntOr("d2", 4);
                rollTick = -1;
                winSound(data.getLongOr("lastReturn", 0));
            }
        }
    }

    @Override
    protected void addWidgets() {
        int by = top + 190;
        addBetControl(left + 14, by + 2, "Chip");
        button("ROLL", left + 112, by, 60, () -> send("roll")).active = rollTick < 0;
        button("Take down", left + 176, by, 62, () -> {
            for (Area a : areas) {
                if (a.bet.startsWith("PLACE_") || a.bet.startsWith("HARD_") || a.bet.endsWith("_ODDS")) {
                    if (bets().getLongOr(a.bet, 0) > 0) remove(a.bet);
                }
            }
        });
    }

    private CompoundTag bets() {
        return data.getCompoundOrEmpty("bets");
    }

    private void remove(String bet) {
        CompoundTag t = new CompoundTag();
        t.putString("bet", bet);
        send("remove", t);
    }

    @Override
    protected boolean clicked(double mx, double my, int button) {
        for (Area a : areas) {
            if (in(mx, my, left + a.x1, top + a.y1, left + a.x2, top + a.y2)) {
                if (button == 1) {
                    remove(a.bet);
                } else {
                    CompoundTag t = new CompoundTag();
                    t.putString("bet", a.bet);
                    t.putLong("amount", bet());
                    send("bet", t);
                }
                click();
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        drawFit(g, data.getStringOr("rules", ""), left + 14, top + 20, 268, 0xFFD0E8D0, false);
        int point = data.getIntOr("point", 0);
        CompoundTag bets = bets();
        long[] come = data.getLongArray("come").orElse(new long[13]);
        long[] dcome = data.getLongArray("dontCome").orElse(new long[13]);
        for (Area a : areas) {
            int x1 = left + a.x1, y1 = top + a.y1, x2 = left + a.x2, y2 = top + a.y2;
            boolean hover = in(mx, my, x1, y1, x2, y2);
            box(g, x1, y1, x2, y2, a.colour, hover ? GOLD : 0xFFE0E0E0);
            g.drawCenteredString(font, a.label, (x1 + x2) / 2, y1 + 3, WHITE);
            if (a.sub != null && y2 - y1 >= 20) g.drawCenteredString(font, a.sub, (x1 + x2) / 2, y1 + 12, 0xFFC0C0C0);
            long v = bets.getLongOr(a.bet, 0);
            if (a.bet.startsWith("PLACE_")) {
                int n = Integer.parseInt(a.bet.substring(6));
                if (point == n) {
                    g.fill(x1 + 2, y1 + 2, x1 + 12, y1 + 12, WHITE);
                    g.drawString(font, "ON", x1 + 2, y1 + 3, BLACK, false);
                }
                int yy = y1 + 21;
                if (v > 0) g.drawCenteredString(font, fmt(v), (x1 + x2) / 2, yy, GOLD);
                String cp = "";
                if (come[n] > 0) cp += "C" + fmt(come[n]);
                if (dcome[n] > 0) cp += (cp.isEmpty() ? "" : " ") + "D" + fmt(dcome[n]);
                if (!cp.isEmpty()) g.drawCenteredString(font, cp, (x1 + x2) / 2, yy + 9 > y2 - 1 ? yy : yy + 0, 0xFFA0E0FF);
            } else if (v > 0) {
                drawChip(g, chipFor(v), x2 - 26, y1 + (y2 - y1) / 2 - 5, 10);
                g.drawString(font, fmt(v), x2 - 14 - font.width(fmt(v)) / 2 + 2, y1 + (y2 - y1) / 2 - 4, WHITE, true);
            }
        }
        if (point == 0) {
            g.fill(left + 288, top + 20, left + 306, top + 30, BLACK);
            g.drawString(font, "OFF", left + 289, top + 21, WHITE, false);
        }

        // Dice
        int dx = left + 214, dy = top + 158;
        box(g, dx - 4, dy - 4, left + 306, dy + 24, 0x80000000, 0xFF806040);
        drawDie(g, d1, dx, dy);
        drawDie(g, d2, dx + 20, dy);
        if (rollTick < 0) g.drawString(font, "= " + (d1 + d2), dx + 42, dy + 4, GOLD, true);
        int[] hist = data.getIntArray("history").orElse(new int[0]);
        StringBuilder h = new StringBuilder();
        for (int i = 0; i < hist.length && i < 6; i++) h.append(hist[i] / 10 + hist[i] % 10).append(' ');
        if (!h.isEmpty()) {
            g.drawString(font, "Last", left + 244, top + 190, GREY, false);
            drawFit(g, h.toString().trim(), left + 244, top + 199, W - 254, WHITE, false);
        }
        renderBetControl(g);
    }

    @Override
    protected boolean animating() {
        return rollTick >= 0;
    }
}
