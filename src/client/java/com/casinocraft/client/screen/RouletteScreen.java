package com.casinocraft.client.screen;

import com.casinocraft.math.Roulette;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RouletteScreen extends CasinoScreen {
    private record Spot(String kind, int arg) {
        String key() { return kind + ":" + arg; }
    }

    private final Map<String, long[]> bets = new LinkedHashMap<>();
    private final Map<String, Spot> spots = new LinkedHashMap<>();
    private int[] wheel = Roulette.WHEEL_SINGLE;
    private float wheelPos, wheelFrom, wheelTo;
    private int spinTick = -1;
    private int result = -1;
    private boolean waiting;
    private int zeros = 1;

    private static final int CW = 20, CH = 16;

    public RouletteScreen(BlockPos pos) {
        super("roulette", pos, Component.literal("Roulette"));
        stepIndex = 3;
    }

    private int gx() { return left + 44; }
    private int gy() { return top + 58; }

    @Override
    protected void onState(boolean first) {
        zeros = data.getIntOr("zeros", 1);
        wheel = wheelOrder(zeros);
        int r = data.getIntOr("result", -1);
        long n = data.getLongOr("n", 0);
        // Bets the server is holding for the next shared spin are shown as ours, and locked.
        ListTag mine = data.getListOrEmpty("myBets");
        if (betsLockedIn() && !mine.isEmpty()) loadBets(mine);
        if (first) {
            result = r;
            lastN = n;
            if (r >= 0) wheelPos = indexOf(r);
            return;
        }
        waiting = false;
        // Anyone's spin at this table spins our wheel too.
        if (n != lastN) {
            lastN = n;
            result = -1;
            spinTick = 0;
            wheelFrom = wheelPos;
            int target = indexOf(r);
            float base = wheelPos - (wheelPos % wheel.length);
            wheelTo = base + wheel.length * 3 + target;
            pendingResult = r;
        }
    }

    private void loadBets(ListTag l) {
        bets.clear();
        for (int i = 0; i < l.size(); i++) {
            CompoundTag b = l.getCompoundOrEmpty(i);
            Spot s = new Spot(b.getStringOr("k", ""), b.getIntOr("a", 0));
            spots.put(s.key(), s);
            bets.merge(s.key(), new long[]{b.getLongOr("m", 0)}, (x, y) -> new long[]{x[0] + y[0]});
        }
    }

    private int pendingResult = -1;
    private long lastN;

    private int indexOf(int pocket) {
        for (int i = 0; i < wheel.length; i++) if (wheel[i] == pocket) return i;
        return 0;
    }

    static int[] wheelOrder(int zeros) {
        if (zeros == 1) return Roulette.WHEEL_SINGLE;
        if (zeros == 2) return Roulette.WHEEL_DOUBLE;
        int[] d = Roulette.WHEEL_DOUBLE;
        int[] out = new int[d.length + 1];
        int k = 0;
        for (int v : d) {
            out[k++] = v;
            if (v == 37) out[k++] = 38;
        }
        return out;
    }

    @Override
    public void tick() {
        super.tick();
        if (spinTick >= 0) {
            spinTick++;
            float t = Math.min(1f, spinTick / 50f);
            float ease = 1 - (1 - t) * (1 - t) * (1 - t);
            float prev = wheelPos;
            wheelPos = wheelFrom + (wheelTo - wheelFrom) * ease;
            if ((int) prev != (int) wheelPos) sound(SoundEvents.NOTE_BLOCK_HAT.value(), 2.0f);
            if (t >= 1f) {
                spinTick = -1;
                result = pendingResult;
                wheelPos = wheelTo % wheel.length;
                winSound(data.getLongOr("lastReturn", 0));
                rebuildWidgets();
            }
        }
    }

    @Override
    protected void addWidgets() {
        int by = top + 190;
        addBetControl(left + 14, by + 2, "Chip");
        boolean locked = betsLockedIn();
        boolean busy = spinTick >= 0 || waiting || locked;
        if (locked) button("Take back", left + 112, by, 56, () -> send("cancel")).active = spinTick < 0 && !waiting;
        else button("SPIN", left + 112, by, 56, this::spin).active = !busy;
        button("Clear", left + 172, by, 44, () -> bets.clear()).active = !busy;
        button("Rebet", left + 220, by, 44, this::rebet).active = !busy && !data.getListOrEmpty("lastBets").isEmpty();
        button("x2", left + 268, by, 36, () -> bets.values().forEach(v -> v[0] = Math.min(v[0] * 2, maxBet))).active = !busy && !bets.isEmpty();
    }

    private void rebet() {
        loadBets(data.getListOrEmpty("lastBets"));
    }

    private void spin() {
        if (bets.isEmpty()) {
            message = "Click the layout to place chips";
            return;
        }
        ListTag list = new ListTag();
        for (Map.Entry<String, long[]> e : bets.entrySet()) {
            Spot s = spots.get(e.getKey());
            CompoundTag b = new CompoundTag();
            b.putString("k", s.kind);
            b.putInt("a", s.arg);
            b.putLong("m", e.getValue()[0]);
            list.add(b);
        }
        CompoundTag t = new CompoundTag();
        t.put("bets", list);
        waiting = true;
        send("spin", t);
        sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.0f);
        rebuildWidgets();
    }

    private static int numberAt(int col, int row) {
        return col * 3 + (3 - row);
    }

    /** Finds the bet spot under the mouse, including splits, streets and corners near cell edges. */
    private Spot spotAt(double mx, double my) {
        int gx = gx(), gy = gy();
        if (in(mx, my, gx, gy, gx + 12 * CW, gy + 3 * CH)) {
            int col = (int) ((mx - gx) / CW), row = (int) ((my - gy) / CH);
            double fx = (mx - gx) - col * CW, fy = (my - gy) - row * CH;
            int n = numberAt(col, row);
            boolean right = fx >= CW - 3 && col < 11;
            boolean topEdge = fy <= 2 && row > 0;
            boolean bottomEdge = fy >= CH - 3 && row == 2;
            if (bottomEdge && right) return new Spot("sixline", col + 1);
            if (bottomEdge) return new Spot("street", col + 1);
            if (right && topEdge) return new Spot("corner", n);
            if (right) return new Spot("split", n * 100 + n + 3);
            if (topEdge) return new Spot("split", n * 100 + n + 1);
            return new Spot("straight", n);
        }
        if (in(mx, my, gx - 24, gy, gx, gy + 3 * CH)) {
            int h = 3 * CH / zeros;
            int k = Math.min(zeros - 1, (int) ((my - gy) / h));
            return new Spot("straight", k == 0 ? 0 : 36 + k);
        }
        if (in(mx, my, gx + 12 * CW, gy, gx + 12 * CW + 22, gy + 3 * CH)) {
            int row = (int) ((my - gy) / CH);
            return new Spot("column", 3 - row);
        }
        int dy = gy + 3 * CH;
        if (in(mx, my, gx, dy, gx + 12 * CW, dy + 14)) return new Spot("dozen", (int) ((mx - gx) / (4 * CW)) + 1);
        if (in(mx, my, gx, dy + 14, gx + 12 * CW, dy + 30)) {
            String[] k = {"low", "even", "red", "black", "odd", "high"};
            return new Spot(k[(int) ((mx - gx) / (2 * CW))], 0);
        }
        return null;
    }

    @Override
    protected boolean clicked(double mx, double my, int button) {
        if (spinTick >= 0 || waiting || betsLockedIn()) return false;
        Spot s = spotAt(mx, my);
        if (s == null) return false;
        spots.put(s.key(), s);
        long[] v = bets.computeIfAbsent(s.key(), k -> new long[]{0});
        if (button == 1) {
            v[0] -= bet();
            if (v[0] <= 0) bets.remove(s.key());
        } else {
            v[0] = Math.min(maxBet, v[0] + bet());
        }
        click();
        return true;
    }

    private int pocketColour(int n) {
        if (Roulette.isZero(n)) return 0xFF1E8A3A;
        return Roulette.isRed(n) ? 0xFFC8202A : 0xFF181818;
    }

    /** Where a spot's chip is drawn. */
    private int[] spotCentre(Spot s) {
        int gx = gx(), gy = gy();
        switch (s.kind) {
            case "straight" -> {
                int n = s.arg;
                if (n == 0 || n > 36) {
                    int h = 3 * CH / zeros;
                    int k = n == 0 ? 0 : n - 36;
                    return new int[]{gx - 12, gy + k * h + h / 2};
                }
                int col = (n - 1) / 3, row = 3 - ((n - 1) % 3 + 1);
                return new int[]{gx + col * CW + CW / 2, gy + row * CH + CH / 2};
            }
            case "split" -> {
                int a = s.arg / 100, b = s.arg % 100;
                int[] pa = spotCentre(new Spot("straight", a)), pb = spotCentre(new Spot("straight", b));
                return new int[]{(pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2};
            }
            case "corner" -> {
                int[] pa = spotCentre(new Spot("straight", s.arg)), pb = spotCentre(new Spot("straight", s.arg + 4));
                return new int[]{(pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2};
            }
            case "street" -> { return new int[]{gx + (s.arg - 1) * CW + CW / 2, gy + 3 * CH}; }
            case "sixline" -> { return new int[]{gx + s.arg * CW, gy + 3 * CH}; }
            case "column" -> { return new int[]{gx + 12 * CW + 11, gy + (3 - s.arg) * CH + CH / 2}; }
            case "dozen" -> { return new int[]{gx + (s.arg - 1) * 4 * CW + 2 * CW, gy + 3 * CH + 7}; }
            default -> {
                String[] k = {"low", "even", "red", "black", "odd", "high"};
                int i = 0;
                for (int j = 0; j < k.length; j++) if (k[j].equals(s.kind)) i = j;
                return new int[]{gx + i * 2 * CW + CW, gy + 3 * CH + 22};
            }
        }
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        // Wheel strip
        int sx = left + 30, sw = W - 60, sy = top + 22;
        box(g, sx - 2, sy - 2, sx + sw + 2, sy + 22, 0xFF4A2C16, GOLD);
        g.enableScissor(sx, sy, sx + sw, sy + 20);
        float pos = wheelPos;
        int cell = 22;
        int centre = sx + sw / 2;
        int first = (int) Math.floor(pos) - 8;
        for (int i = first; i <= first + 16; i++) {
            int idx = Math.floorMod(i, wheel.length);
            int x = (int) (centre + (i - pos) * cell) - cell / 2;
            g.fill(x, sy, x + cell - 1, sy + 20, pocketColour(wheel[idx]));
            g.drawCenteredString(font, Roulette.label(wheel[idx]), x + cell / 2, sy + 6, WHITE);
        }
        g.disableScissor();
        g.fill(centre - 1, sy - 4, centre + 1, sy + 24, GOLD);
        if (result >= 0 && spinTick < 0) {
            String s = Roulette.label(result);
            box(g, left + 8, sy - 2, left + 26, sy + 22, pocketColour(result), WHITE);
            g.drawCenteredString(font, s, left + 17, sy + 6, WHITE);
        }

        // Layout
        int gx = gx(), gy = gy();
        int zh = 3 * CH / zeros;
        for (int k = 0; k < zeros; k++) {
            int n = k == 0 ? 0 : 36 + k;
            box(g, gx - 24, gy + k * zh, gx, gy + (k + 1) * zh, 0xFF1E8A3A, WHITE);
            g.drawCenteredString(font, Roulette.label(n), gx - 12, gy + k * zh + zh / 2 - 4, WHITE);
        }
        for (int col = 0; col < 12; col++) {
            for (int row = 0; row < 3; row++) {
                int n = numberAt(col, row);
                int x = gx + col * CW, y = gy + row * CH;
                box(g, x, y, x + CW, y + CH, pocketColour(n), 0xFFE0E0E0);
                g.drawCenteredString(font, Integer.toString(n), x + CW / 2, y + 4, WHITE);
            }
        }
        for (int row = 0; row < 3; row++) {
            box(g, gx + 12 * CW, gy + row * CH, gx + 12 * CW + 22, gy + (row + 1) * CH, 0xFF17602E, WHITE);
            g.drawCenteredString(font, "2:1", gx + 12 * CW + 11, gy + row * CH + 4, WHITE);
        }
        int dy = gy + 3 * CH;
        String[] dz = {"1st 12", "2nd 12", "3rd 12"};
        for (int i = 0; i < 3; i++) {
            box(g, gx + i * 4 * CW, dy, gx + (i + 1) * 4 * CW, dy + 14, 0xFF17602E, WHITE);
            g.drawCenteredString(font, dz[i], gx + i * 4 * CW + 2 * CW, dy + 3, WHITE);
        }
        String[] out = {"1-18", "EVEN", "", "", "ODD", "19-36"};
        for (int i = 0; i < 6; i++) {
            int x = gx + i * 2 * CW;
            box(g, x, dy + 14, x + 2 * CW, dy + 30, 0xFF17602E, WHITE);
            if (i == 2) g.fill(x + 12, dy + 17, x + 28, dy + 27, 0xFFC8202A);
            else if (i == 3) g.fill(x + 12, dy + 17, x + 28, dy + 27, 0xFF181818);
            else g.drawCenteredString(font, out[i], x + CW, dy + 18, WHITE);
        }

        // Hover highlight
        Spot hover = spinTick < 0 ? spotAt(mx, my) : null;
        if (hover != null) {
            int[] c = spotCentre(hover);
            g.renderOutline(c[0] - 5, c[1] - 5, 10, 10, GOLD);
        }
        // Winning number
        if (result >= 1 && result <= 36 && spinTick < 0 && (ticks / 6) % 2 == 0) {
            int[] c = spotCentre(new Spot("straight", result));
            g.renderOutline(c[0] - CW / 2, c[1] - CH / 2, CW, CH, GOLD);
        }
        // The other players' chips, smaller and set off to one side
        ListTag others = data.getListOrEmpty("otherBets");
        for (int i = 0; i < others.size(); i++) {
            CompoundTag b = others.getCompoundOrEmpty(i);
            int[] c = spotCentre(new Spot(b.getStringOr("k", ""), b.getIntOr("a", 0)));
            drawChip(g, chipFor(b.getLongOr("m", 0)), c[0] + 1, c[1] - 7, 7);
        }
        // Chips
        long total = 0;
        for (Map.Entry<String, long[]> e : bets.entrySet()) {
            int[] c = spotCentre(spots.get(e.getKey()));
            drawChip(g, chipFor(e.getValue()[0]), c[0] - 5, c[1] - 5, 10);
            total += e.getValue()[0];
        }
        if (hover != null && bets.containsKey(hover.key())) {
            String s = fmt(bets.get(hover.key())[0]);
            g.fill(mx + 6, my - 6, mx + 10 + font.width(s), my + 6, 0xE0000000);
            g.drawString(font, s, mx + 8, my - 4, WHITE, true);
        }
        g.drawString(font, "Total bet: " + fmt(total), left + 14, top + 166, WHITE, true);
        String rule = (zeros == 1 ? "Single zero" : zeros == 2 ? "Double zero" : "Triple zero") + (data.getBooleanOr("laPartage", false) ? " | La partage" : "");
        g.drawString(font, rule, left + W - 14 - font.width(rule), top + 166, GREY, false);
        g.drawString(font, "L-click: add chip   R-click: remove", left + 110, top + 176, 0xFF90B090, false);

        // History
        int[] hist = data.getIntArray("history").orElse(new int[0]);
        int hy = gy + 3 * CH + 34;
        g.drawString(font, "Last:", gx - 30, hy + 1, GREY, false);
        for (int i = 0; i < hist.length && i < 13; i++) {
            int x = gx + i * 20;
            g.fill(x, hy, x + 18, hy + 10, pocketColour(hist[i]));
            g.drawCenteredString(font, Roulette.label(hist[i]), x + 9, hy + 1, i == 0 ? GOLD : WHITE);
        }
        renderBetControl(g);
    }

    @Override
    protected boolean animating() {
        return spinTick >= 0;
    }
}
