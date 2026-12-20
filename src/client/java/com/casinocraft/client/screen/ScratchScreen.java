package com.casinocraft.client.screen;

import com.casinocraft.CasinoCraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** A scratch-off ticket: drag across the nine silver panels to scratch them. Three of a kind wins. */
public class ScratchScreen extends CasinoScreen {
    private static final Identifier SYMBOLS = CasinoCraft.id("textures/gui/scratch_symbols.png");
    private static final String[] NAMES = {"Cherry", "Bell", "Bar", "Star", "Seven", "Diamond", "Crown"};
    private static final int CELL = 6, CELLS = 7, PANEL = CELL * CELLS, GAP = 6;

    private int[] panels;
    private int winner = -1;
    private long prize;
    private long[] prizes = new long[0];
    /** Which cells of each panel's silver coating are scratched off. */
    private final boolean[][] scratched = new boolean[9][CELLS * CELLS];
    private boolean told;
    private int lastSound;

    public ScratchScreen(BlockPos pos) {
        super("scratch", pos, Component.literal("Scratch-Off Ticket"));
    }

    @Override
    protected void onState(boolean first) {
        int[] p = data.getIntArray("panels").orElse(null);
        if (p != null && p.length == 9 && panels == null) {
            panels = p;
            winner = data.getIntOr("winner", -1);
            prize = data.getLongOr("prize", 0);
            prizes = data.getLongArray("prizes").orElse(new long[0]);
        }
    }

    @Override
    protected String headerFunds() {
        return "";
    }

    private int gridX() {
        return left + 18;
    }

    private int gridY() {
        return top + 32;
    }

    @Override
    protected void addWidgets() {
        if (panels != null && !told) button("Reveal all", gridX(), gridY() + 3 * PANEL + 2 * GAP + 8, 3 * PANEL + 2 * GAP, () -> {
            for (boolean[] s : scratched) java.util.Arrays.fill(s, true);
            click();
            check();
        });
        if (told) button("Done", gridX(), gridY() + 3 * PANEL + 2 * GAP + 8, 3 * PANEL + 2 * GAP, this::onClose);
    }

    private boolean revealed(int i) {
        int n = 0;
        for (boolean b : scratched[i]) if (b) n++;
        return n >= CELLS * CELLS * 0.6;
    }

    private void check() {
        if (told || panels == null) return;
        for (int i = 0; i < 9; i++) if (!revealed(i)) return;
        for (boolean[] s : scratched) java.util.Arrays.fill(s, true);
        told = true;
        send("revealed");
        if (prize > 0) sound(SoundEvents.PLAYER_LEVELUP, 1.2f);
        rebuildWidgets();
    }

    private void scratch(double mx, double my) {
        if (panels == null || told) return;
        boolean any = false;
        for (int i = 0; i < 9; i++) {
            int px = gridX() + (i % 3) * (PANEL + GAP), py = gridY() + (i / 3) * (PANEL + GAP);
            for (int c = 0; c < CELLS * CELLS; c++) {
                double cx = px + (c % CELLS) * CELL + CELL / 2.0, cy = py + (c / CELLS) * CELL + CELL / 2.0;
                if (!scratched[i][c] && (cx - mx) * (cx - mx) + (cy - my) * (cy - my) <= 7 * 7) {
                    scratched[i][c] = true;
                    any = true;
                }
            }
        }
        if (any && ticks - lastSound > 2) {
            lastSound = ticks;
            sound(SoundEvents.SAND_HIT, 1.4f + (float) Math.random() * 0.3f);
        }
        if (any) check();
    }

    @Override
    protected boolean clicked(double mx, double my, int button) {
        scratch(mx, my);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        scratch(e.x(), e.y());
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        if (panels == null) {
            g.drawCenteredString(font, "No ticket to scratch.", left + W / 2, top + H / 2, WHITE);
            return;
        }
        int gx = gridX(), gy = gridY();
        g.drawString(font, "Scratch all nine panels", gx, top + 20, 0xFFFFE0A0, false);
        for (int i = 0; i < 9; i++) {
            int px = gx + (i % 3) * (PANEL + GAP), py = gy + (i / 3) * (PANEL + GAP);
            boolean win = told && prize > 0 && panels[i] == winner;
            box(g, px - 1, py - 1, px + PANEL + 1, py + PANEL + 1, win ? 0xFFFFF4C0 : 0xFFF4ECD8, win ? GOLD : 0xFF8A6A3A);
            g.blit(RenderPipelines.GUI_TEXTURED, SYMBOLS, px + 5, py + 5, panels[i] * 32, 0, 32, 32, 224, 32);
            for (int c = 0; c < CELLS * CELLS; c++) {
                if (scratched[i][c]) continue;
                int cx = px + (c % CELLS) * CELL, cy = py + (c / CELLS) * CELL;
                int shade = ((c % CELLS) + (c / CELLS) + i) % 3;
                g.fill(cx, cy, cx + CELL, cy + CELL, shade == 0 ? 0xFFB8BCC4 : shade == 1 ? 0xFFC8CCD4 : 0xFFA8ACB4);
            }
        }
        // The prize table.
        int tx = left + 176, ty = top + 30;
        box(g, tx - 6, ty - 6, left + W - 12, ty + 8 + 7 * 18 + 4, 0x80000000, 0xFF8A6A3A);
        g.drawString(font, "Match 3 to win", tx, ty, GOLD, false);
        for (int i = 0; i < NAMES.length && i < prizes.length; i++) {
            int r = NAMES.length - 1 - i, y = ty + 14 + i * 18;
            boolean hit = told && prize > 0 && winner == r;
            if (hit) g.fill(tx - 4, y - 2, left + W - 14, y + 16, 0x60E8C040);
            g.blit(RenderPipelines.GUI_TEXTURED, SYMBOLS, tx, y, r * 32, 0, 14, 14, 32, 32, 224, 32);
            g.drawString(font, NAMES[r], tx + 18, y + 3, WHITE, false);
            String v = fmt(prizes[r]);
            g.drawString(font, v, left + W - 18 - font.width(v), y + 3, hit ? GOLD : 0xFFD0D0D0, false);
        }
    }
}
