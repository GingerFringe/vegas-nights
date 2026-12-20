package com.casinocraft.client.screen;

import java.util.SplittableRandom;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The race book screen: the track with the last race on top, the next race's board below. */
public class RacingScreen extends CasinoScreen {
    private static final int N = 7, LEN = 3 * N + 3, EX_FIRST = 21, EX_SECOND = 22, EX_AMOUNT = 23;
    public static final int[] SILKS = {0xFFE03030, 0xFF3060E0, 0xFFF0F0F0, 0xFFF0D040, 0xFF30A040, 0xFFF08020, 0xFFE070C0};
    private static final int TRACK_Y = 22, LANE = 7, BOARD_Y = 79, ROW = 12;
    private static final int RACE_TICKS = 220;
    /** Race time the picture freezes at: the winner has just crossed (1 = the winner's finish). */
    private static final double END = 1.04;
    private static final String[] COLS = {"Win", "Place", "Show"};

    private final boolean cars;
    private long[] bets = new long[LEN];
    private long shownRace;
    private int raceTicks = -1;
    private boolean waiting;
    private double[] times = new double[0];
    private long seed;

    public RacingScreen(String id, BlockPos pos) {
        super(id, pos, Component.literal(id.equals("car_racing") ? "Race Car Book" : "Horse Racing"));
        this.cars = id.equals("car_racing");
        stepIndex = 4;
        resetEx();
    }

    private void resetEx() {
        bets[EX_FIRST] = -1;
        bets[EX_SECOND] = -1;
        bets[EX_AMOUNT] = 0;
    }

    private ListTag runners() {
        return data.getListOrEmpty("runners");
    }

    private ListTag lastRunners() {
        return data.getListOrEmpty("lastRunners");
    }

    private int field() {
        return runners().size();
    }

    @Override
    protected void onState(boolean first) {
        long race = data.getLongOr("race", 1);
        long[] t = data.getLongArray("times").orElse(new long[0]);
        if (first) {
            shownRace = race;
            loadTimes(t);
            long[] lb = data.getLongArray("lastBets").orElse(new long[0]);
            if (lb.length == LEN) {
                bets = lb.clone();
                trimToField();
            }
            return;
        }
        long[] mine = data.getLongArray("myBets").orElse(null);
        if (betsLockedIn() && mine != null && mine.length == LEN) bets = mine.clone();
        waiting = false;
        if (race != shownRace && t.length > 0) {
            shownRace = race;
            loadTimes(t);
            raceTicks = 0;
            sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f);
            // the next race has a new field, so last race's stakes don't carry over
            if (!betsLockedIn()) {
                bets = new long[LEN];
                resetEx();
            }
        }
    }

    private void loadTimes(long[] t) {
        times = new double[t.length];
        for (int i = 0; i < t.length; i++) times[i] = t[i] / 10000.0;
        seed = data.getLongOr("seed", 0);
    }

    private void trimToField() {
        int n = field();
        for (int k = 0; k < 3; k++) for (int i = n; i < N; i++) bets[k * N + i] = 0;
        if (bets[EX_FIRST] >= n || bets[EX_SECOND] >= n) resetEx();
    }

    @Override
    protected void addWidgets() {
        addBetControl(left + 14, top + 191, "Stake");
        boolean busy = raceTicks >= 0 || waiting;
        boolean locked = betsLockedIn();
        button("Clear", left + 108, top + 189, 40, () -> {
            bets = new long[LEN];
            resetEx();
        }).active = !busy && !locked;
        if (locked) button("Take back", left + 152, top + 189, 70, () -> send("cancel")).active = !busy;
        else button(busy ? "..." : cars ? "GREEN FLAG" : "RACE", left + 152, top + 189, 70, this::race).active = !busy;
    }

    private long total() {
        long t = 0;
        for (int i = 0; i < 3 * N; i++) t += bets[i];
        return t + bets[EX_AMOUNT];
    }

    private void race() {
        if (total() <= 0) {
            message = "Click a Win, Place or Show box to bet";
            messageTicks = 60;
            return;
        }
        long[] send = bets.clone();
        if (send[EX_AMOUNT] == 0) {
            send[EX_FIRST] = -1;
            send[EX_SECOND] = -1;
        }
        CompoundTag t = new CompoundTag();
        t.putLongArray("bets", send);
        waiting = true;
        send("race", t);
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        if (raceTicks >= 0) {
            raceTicks++;
            if (raceTicks % (cars ? 3 : 4) == 0) {
                if (cars) sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.5f + 0.4f * Math.min(1, raceTicks / 60f));
                else sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.6f + 0.2f * (raceTicks / 4 % 2));
            }
            // Stop just after the winner crosses, so the margins stay on screen
            if (raceTicks >= RACE_TICKS * END + 12) {
                raceTicks = -1;
                winSound(data.getLongOr("lastReturn", 0));
                rebuildWidgets();
            }
        }
    }

    @Override
    protected boolean animating() {
        return raceTicks >= 0;
    }

    // ---------------------------------------------------------------- board

    private int cellX(int col) {
        return left + 128 + col * 40;
    }

    private int rowY(int i) {
        return top + BOARD_Y + 10 + i * ROW;
    }

    private String price(int i, int col) {
        CompoundTag r = runners().getCompoundOrEmpty(i);
        return r.getStringOr(col == 0 ? "win" : col == 1 ? "place" : "show", "-");
    }

    private String exPrice(int a, int b) {
        long[] ex = data.getLongArray("exacta").orElse(new long[0]);
        if (a < 0 || b < 0 || a * N + b >= ex.length || ex[a * N + b] <= 0) return "-";
        return com.casinocraft.math.Racing.odds(ex[a * N + b] / 100.0);
    }

    @Override
    protected boolean clicked(double mx, double my, int button) {
        if (raceTicks >= 0 || waiting || betsLockedIn()) return false;
        int n = field();
        for (int i = 0; i < n; i++) {
            int y = rowY(i);
            for (int col = 0; col < 3; col++) {
                int x = cellX(col);
                if (!in(mx, my, x, y, x + 38, y + ROW - 1)) continue;
                if (price(i, col).equals("-")) {
                    message = "The book isn't taking that bet";
                    messageTicks = 60;
                    return true;
                }
                int k = col * N + i;
                if (button == 0) add(k);
                else bets[k] = Math.max(0, bets[k] - bet());
                click();
                return true;
            }
            int ex = left + 250;
            if (in(mx, my, ex, y, ex + 56, y + ROW - 1)) {
                if (button != 0) {
                    resetEx();
                } else if (bets[EX_FIRST] < 0 || bets[EX_FIRST] == i && bets[EX_SECOND] < 0) {
                    bets[EX_FIRST] = i;
                } else if (bets[EX_SECOND] < 0 || bets[EX_SECOND] == i) {
                    bets[EX_SECOND] = i;
                    add(EX_AMOUNT);
                } else {
                    // a new pair: start over with this runner first
                    resetEx();
                    bets[EX_FIRST] = i;
                }
                click();
                return true;
            }
        }
        return false;
    }

    private void add(int k) {
        if (bets[k] + bet() > maxBet) {
            message = "Max bet here is " + fmt(maxBet);
            messageTicks = 60;
        } else if (total() + bet() > credits) {
            message = "Not enough credits";
            messageTicks = 60;
        } else {
            bets[k] += bet();
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        renderTrack(g, pt);
        renderBoard(g, mx, my);
        renderBetControl(g);
    }

    /** Where runner i is along the track, 0 = start, 1 = finish, at race time u (1 = the winner's finish). */
    private double progress(int i, double u) {
        if (i >= times.length) return 0;
        SplittableRandom r = new SplittableRandom(seed + i * 7919L);
        double a = 0.03 + r.nextDouble() * 0.05, f = 1 + r.nextDouble() * 2, ph = r.nextDouble() * 6.283;
        double base = u / times[i];
        double wob = a * Math.sin(u * f * 6.283 + ph) * Math.max(0, u) * Math.max(0, 1 - u) * 4;
        return Math.max(0, Math.min(1, base + wob));
    }

    private void renderTrack(GuiGraphics g, float pt) {
        int x0 = left + 12, x1 = left + W - 12, y0 = top + TRACK_Y;
        ListTag shown = lastRunners().isEmpty() ? runners() : lastRunners();
        // As many lanes as runners, sharing the track's height
        int lanes = Math.max(5, Math.min(N, shown.size()));
        int lane = (N * LANE) / lanes;
        int y1 = y0 + N * LANE;
        g.fill(x0, y0, x1, y1, cars ? 0xFF46464E : 0xFF7A5A34);
        for (int i = 0; i <= lanes; i++) {
            int ly = i == lanes ? y1 - 1 : y0 + i * lane;
            g.fill(x0, ly, x1, ly + 1, cars ? 0x60FFFFFF : 0x40FFFFFF);
        }
        int start = x0 + 24, finish = x1 - 14; // room for the lane badges before the start line
        g.fill(start, y0, start + 1, y1, 0xC0FFFFFF);
        for (int y = y0; y < y1; y += 2) {
            g.fill(finish, y, finish + 2, y + 1, (y / 2) % 2 == 0 ? 0xFFFFFFFF : 0xFF202020);
            g.fill(finish + 2, y, finish + 4, y + 1, (y / 2) % 2 == 0 ? 0xFF202020 : 0xFFFFFFFF);
        }
        g.renderOutline(x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, GOLD);

        boolean ran = !lastRunners().isEmpty();
        double u = raceTicks < 0 ? (ran ? END : 0) : Math.min(END, (raceTicks + pt) / RACE_TICKS);
        for (int i = 0; i < shown.size() && i < N; i++) {
            int ly = y0 + i * lane + (lane - 7) / 2 + 1;
            g.fill(x0 + 2, ly - 1, x0 + 9, ly + 6, SILKS[i]);
            g.pose().pushMatrix();
            g.pose().translate(x0 + 4, ly);
            g.pose().scale(0.75f, 0.75f);
            g.drawString(font, Integer.toString(i + 1), 0, 0, i == 2 || i == 3 ? BLACK : WHITE, false);
            g.pose().popMatrix();
            double p = ran ? progress(i, u) : 0;
            int x = (int) Math.round(start - 14 + p * (finish - start + 2));
            if (cars) drawCar(g, x, ly + 1, SILKS[i]);
            else drawHorse(g, x, ly, SILKS[i], raceTicks >= 0 && p < 1);
        }
        if (raceTicks < 0 && ran) {
            int[] order = data.getIntArray("order").orElse(new int[0]);
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < Math.min(3, order.length); k++) {
                if (k > 0) sb.append("   ");
                sb.append(k == 0 ? "1st " : k == 1 ? "2nd " : "3rd ");
                if (!cars) sb.append(order[k] + 1).append(' '); // cars already carry their number in the name
                sb.append(shown.getCompoundOrEmpty(order[k]).getStringOr("name", "?"));
            }
            int w = Math.min(font.width(sb.toString()), W - 48);
            g.fill(left + W / 2 - w / 2 - 4, y0 + 22, left + W / 2 + w / 2 + 4, y0 + 34, 0xC0000000);
            drawFit(g, sb.toString(), left + W / 2, y0 + 24, W - 48, GOLD, true);
        } else if (raceTicks >= 0 && raceTicks < 30) {
            String s = cars ? "Green flag!" : "And they're off!";
            g.drawCenteredString(font, s, left + W / 2, y0 + 24, WHITE);
        }
    }

    private void drawHorse(GuiGraphics g, int x, int y, int silk, boolean running) {
        int body = 0xFF6A3A1A, dark = 0xFF3A1E0C;
        int leg = running && (ticks / 2) % 2 == 0 ? 1 : 0;
        g.fill(x + 1, y + 2, x + 10, y + 5, body);       // body
        g.fill(x + 9, y, x + 12, y + 3, body);           // neck and head
        g.fill(x + 11, y + 1, x + 13, y + 3, dark);      // muzzle
        g.fill(x, y + 2, x + 1, y + 5, dark);            // tail
        g.fill(x + 2 + leg, y + 5, x + 3 + leg, y + 7, dark);
        g.fill(x + 8 - leg, y + 5, x + 9 - leg, y + 7, dark);
        g.fill(x + 4, y - 1, x + 8, y + 2, silk);        // jockey silks
        g.fill(x + 6, y - 2, x + 8, y - 1, 0xFFE0B48C);  // jockey head
    }

    private void drawCar(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y + 1, x + 13, y + 5, color);
        g.fill(x + 4, y, x + 9, y + 2, 0xFF1A1A2A);   // cockpit
        g.fill(x + 12, y + 2, x + 14, y + 4, color);  // nose
        g.fill(x - 1, y, x + 1, y + 6, 0xFF202020);   // rear wing
        g.fill(x + 2, y + 5, x + 4, y + 7, 0xFF101010);
        g.fill(x + 9, y + 5, x + 11, y + 7, 0xFF101010);
        g.fill(x + 2, y - 1, x + 4, y + 1, 0xFF101010);
        g.fill(x + 9, y - 1, x + 11, y + 1, 0xFF101010);
    }

    private void renderBoard(GuiGraphics g, int mx, int my) {
        int y = top + BOARD_Y;
        g.drawString(font, "Race " + data.getLongOr("race", 1) + (cars ? " - the grid" : " - the field"), left + 14, y, GOLD, false);
        for (int c = 0; c < 3; c++) g.drawString(font, COLS[c], cellX(c) + 19 - font.width(COLS[c]) / 2, y, GREY, false);
        g.drawString(font, "Exacta", left + 278 - font.width("Exacta") / 2, y, GREY, false);
        ListTag rs = runners();
        String tip = null;
        for (int i = 0; i < rs.size() && i < N; i++) {
            int ry = rowY(i);
            CompoundTag r = rs.getCompoundOrEmpty(i);
            g.fill(left + 12, ry, left + W - 12, ry + ROW - 1, i % 2 == 0 ? 0x60000000 : 0x30000000);
            g.fill(left + 14, ry + 2, left + 21, ry + 9, SILKS[i]);
            g.drawString(font, Integer.toString(i + 1), left + 16, ry + 2, i == 2 || i == 3 ? BLACK : WHITE, false);
            drawFit(g, r.getStringOr("name", "?"), left + 24, ry + 2, 100, WHITE, false);
            for (int c = 0; c < 3; c++) {
                int x = cellX(c);
                long stake = bets[c * N + i];
                boolean hover = in(mx, my, x, ry, x + 38, ry + ROW - 1);
                String pr = price(i, c);
                g.fill(x, ry + 1, x + 38, ry + ROW - 2, stake > 0 ? 0xC0306A30 : hover ? 0x60FFFFFF : 0x30FFFFFF);
                if (stake > 0) drawFit(g, fmt(stake), x + 19, ry + 2, 36, GOLD, true);
                else drawFit(g, pr, x + 19, ry + 2, 36, pr.equals("-") ? GREY : WHITE, true);
                if (hover) tip = pr.equals("-") ? COLS[c] + " on " + r.getStringOr("name", "?") + " is closed: too short a price"
                        : COLS[c] + " on " + r.getStringOr("name", "?") + " pays " + pr + (stake > 0 ? " - stake " + fmt(stake) : "");
            }
            int ex = left + 250;
            boolean exHover = in(mx, my, ex, ry, ex + 56, ry + ROW - 1);
            String mark = bets[EX_FIRST] == i ? "1st" : bets[EX_SECOND] == i ? "2nd" : "";
            g.fill(ex, ry + 1, ex + 56, ry + ROW - 2, !mark.isEmpty() ? 0xC0705020 : exHover ? 0x60FFFFFF : 0x30FFFFFF);
            if (!mark.isEmpty()) g.drawCenteredString(font, mark, ex + 28, ry + 2, GOLD);
            if (exHover) tip = bets[EX_FIRST] < 0 || bets[EX_SECOND] >= 0 ? "Exacta: pick the winner first" : "Exacta: now pick who finishes second";
        }
        // exacta and total summary
        String exLine;
        if (bets[EX_FIRST] >= 0 && bets[EX_SECOND] >= 0)
            exLine = "Exacta " + (bets[EX_FIRST] + 1) + "-" + (bets[EX_SECOND] + 1) + " pays " + exPrice((int) bets[EX_FIRST], (int) bets[EX_SECOND])
                    + (bets[EX_AMOUNT] > 0 ? ", stake " + fmt(bets[EX_AMOUNT]) : "");
        else if (bets[EX_FIRST] >= 0) exLine = "Exacta: " + (bets[EX_FIRST] + 1) + " first - now pick second";
        else exLine = "Total bet: " + fmt(total());
        // The hover hint takes the summary line's place rather than covering the header
        if (tip != null) drawFit(g, tip, left + 228, top + 177, 180, 0xFF9CF0A0, true);
        else drawFit(g, exLine, left + 228, top + 177, 180, GREY, true);
    }
}
