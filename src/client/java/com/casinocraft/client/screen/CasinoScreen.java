package com.casinocraft.client.screen;

import com.casinocraft.CasinoCraft;
import com.casinocraft.math.Card;
import com.casinocraft.net.CasinoPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * Base for every casino screen: the felt panel, credit display, message line, a bet/chip
 * control, card and chip drawing, and sending actions to the server. Screens only show
 * state; every outcome is decided on the server.
 */
public abstract class CasinoScreen extends Screen {
    public static final int W = 320, H = 220;
    public static final Identifier CARDS = CasinoCraft.id("textures/gui/cards.png");
    public static final Identifier CHIPS = CasinoCraft.id("textures/gui/chips.png");
    public static final Identifier DICE = CasinoCraft.id("textures/gui/dice.png");
    public static final Identifier SYMBOLS = CasinoCraft.id("textures/gui/slot_symbols.png");
    public static final long[] STEPS = {1, 2, 5, 10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000, 25000, 50000, 100000, 250000};

    public static final int WHITE = 0xFFFFFFFF, GOLD = 0xFFE8B730, RED = 0xFFE03030, GREEN = 0xFF40D060,
            GREY = 0xFFB0B0B0, BLACK = 0xFF000000, DARK = 0xC0000000, SHADE = 0x60000000;

    protected final String screenId;
    protected final BlockPos pos;
    protected final Identifier background;
    protected CompoundTag data = new CompoundTag();
    protected int left, top;
    protected long credits, minBet = 1, maxBet = 10000;
    protected boolean admin;
    protected String message = "";
    protected int messageTicks;
    protected int stepIndex = 4;
    protected int ticks;
    private boolean laidOut;
    private final List<Runnable> afterInit = new ArrayList<>();

    protected CasinoScreen(String screenId, BlockPos pos, Component title) {
        super(title);
        this.screenId = screenId;
        this.pos = pos;
        this.background = CasinoCraft.id("textures/gui/" + screenId + ".png");
    }

    /** Called by the network handler with fresh state from the server. */
    public void update(CompoundTag tag) {
        boolean first = data.isEmpty();
        this.data = tag;
        credits = tag.getLongOr("credits", credits);
        minBet = tag.getLongOr("minBet", minBet);
        maxBet = tag.getLongOr("maxBet", maxBet);
        admin = tag.getBooleanOr("admin", false);
        String msg = tag.getStringOr("msg", "");
        if (!msg.isEmpty()) {
            message = msg;
            messageTicks = 120;
        }
        if (first) clampStep();
        onState(first);
        if (first || !animating()) shownCredits = credits;
        if (laidOut) rebuildWidgets();
    }

    /** The game's name, marked at high-limit tables. */
    @Override
    public Component getTitle() {
        Component t = super.getTitle();
        return data.getBooleanOr("highLimit", false) ? t.copy().append(Component.literal(" \u00b7 High Limit").withColor(0xFFE8B730)) : t;
    }

    public String screenId() {
        return screenId;
    }

    /** React to a new server state (start animations etc.). */
    protected void onState(boolean first) {}

    /** True while a spin, roll or draw is playing out; results and the new balance wait until it ends. */
    protected boolean animating() {
        return false;
    }

    protected long shownCredits;

    @Override
    protected void init() {
        laidOut = true;
        betLabel = null;
        left = (width - W) / 2;
        top = (height - H) / 2;
        addWidgets();
    }

    /** Add buttons; called on init and after every state update. */
    protected abstract void addWidgets();

    /** The balance shown at the top right. */
    protected String headerFunds() {
        return "Credits: " + fmt(shownCredits);
    }

    /** Draw the game itself, between the panel and the widgets. */
    protected abstract void renderGame(GuiGraphics g, int mx, int my, float pt);

    @Override
    public void tick() {
        ticks++;
        if (!animating()) {
            if (messageTicks > 0) messageTicks--;
            shownCredits = credits;
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.blit(RenderPipelines.GUI_TEXTURED, background, left, top, 0, 0, W, H, W, H);
        g.drawString(font, getTitle(), left + 10, top + 8, GOLD, true);
        String c = headerFunds();
        g.drawString(font, c, left + W - 10 - font.width(c), top + 8, WHITE, true);
        renderGame(g, mx, my, pt);
        renderTableBar(g, mx, my);
        if (!message.isEmpty() && !animating()) {
            int mw = font.width(message);
            int a = messageTicks > 20 || messageTicks == 0 ? 0xFF : messageTicks * 12;
            int alpha = messageTicks == 0 ? 0xA0 : a;
            g.fill(left + W / 2 - mw / 2 - 4, top + H - 13, left + W / 2 + mw / 2 + 4, top + H - 3, (Math.min(alpha, 0xC0) << 24));
            g.drawCenteredString(font, message, left + W / 2, top + H - 12, (alpha << 24) | 0xFFFFFF);
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (super.mouseClicked(e, doubleClick)) return true;
        return clicked(e.x(), e.y(), e.button());
    }

    /** Clicks on the game area that did not hit a button. button 0 = left, 1 = right. */
    protected boolean clicked(double mx, double my, int button) {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    // ---------------------------------------------------------------- networking

    /** Tells the server we got up from the table, so the others stop waiting for us. */
    @Override
    public void removed() {
        super.removed();
        if (Minecraft.getInstance().getConnection() != null) send("close");
    }

    // ---------------------------------------------------------------- shared tables

    /** True when the server is holding our bets for the next shared round. */
    protected boolean betsLockedIn() {
        return data.getBooleanOr("pending", false);
    }

    /** At a shared table: how many are playing and the countdown, with the others' bets on hover. */
    protected void renderTableBar(GuiGraphics g, int mx, int my) {
        if (!data.getBooleanOr("shared", false)) return;
        net.minecraft.nbt.ListTag others = data.getListOrEmpty("others");
        String status = data.getStringOr("tableStatus", "");
        if (others.isEmpty() && status.isEmpty()) return;
        String s = others.isEmpty() ? status : (others.size() + 1) + " players" + (status.isEmpty() ? "" : " \u00b7 " + status);
        // Fit between the title and the credits, shrinking the text if it's long.
        int from = left + 10 + font.width(getTitle()) + 8;
        int to = left + W - 10 - font.width(headerFunds()) - 8;
        int w = Math.min(font.width(s), to - from), x = (from + to) / 2 - w / 2, y = top + 8;
        drawFit(g, s, (from + to) / 2, y, to - from, 0xFF9CF0A0, true);
        if (mx >= x - 2 && mx <= x + w + 2 && my >= y - 2 && my <= y + 10 && !others.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("At this table").withStyle(net.minecraft.ChatFormatting.GOLD));
            for (int i = 0; i < others.size(); i++) {
                CompoundTag o = others.getCompoundOrEmpty(i);
                String line = o.getStringOr("line", "");
                lines.add(Component.literal(o.getStringOr("name", "?") + (line.isEmpty() ? "" : " - " + line)));
            }
            g.setComponentTooltipForNextFrame(font, lines, mx, my);
        }
    }

    protected void send(String action, CompoundTag args) {
        ClientPlayNetworking.send(new CasinoPayloads.Action(screenId, pos, action, args));
    }

    protected void send(String action) {
        send(action, new CompoundTag());
    }

    // ---------------------------------------------------------------- bet control

    protected long bet() {
        return STEPS[stepIndex];
    }

    protected void clampStep() {
        while (stepIndex > 0 && STEPS[stepIndex] > maxBet) stepIndex--;
        while (stepIndex < STEPS.length - 1 && STEPS[stepIndex] < minBet) stepIndex++;
    }

    /** Adds "label: value [-][+]" at x,y; returns the width used. */
    protected void addBetControl(int x, int y, String label) {
        addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            if (stepIndex > 0 && STEPS[stepIndex - 1] >= minBet) stepIndex--;
        }).bounds(x, y, 14, 14).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            if (stepIndex < STEPS.length - 1 && STEPS[stepIndex + 1] <= maxBet) stepIndex++;
        }).bounds(x + 74, y, 14, 14).build());
        betLabel = label;
        betX = x;
        betY = y;
    }

    private String betLabel;
    private int betX, betY;

    protected void renderBetControl(GuiGraphics g) {
        if (betLabel == null) return;
        drawChip(g, stepIndex, betX + 16, betY - 1, 16);
        g.drawString(font, fmt(bet()), betX + 34, betY + 3, WHITE, true);
        g.drawString(font, betLabel, betX + 16, betY - 10, GREY, false);
    }

    // ---------------------------------------------------------------- drawing helpers

    public static String fmt(long v) {
        if (v >= 1_000_000 && v % 100_000 == 0) return (v / 1_000_000) + (v % 1_000_000 == 0 ? "" : "." + (v % 1_000_000) / 100_000) + "M";
        if (v >= 10_000 && v % 1000 == 0) return (v / 1000) + "K";
        return String.format("%,d", v);
    }

    public static String fmtPays(long scaled) {
        if (scaled % 100 == 0) return Long.toString(scaled / 100);
        return String.format("%.2f", scaled / 100.0).replaceAll("0+$", "");
    }

    protected void drawChip(GuiGraphics g, int index, int x, int y, int size) {
        int i = Math.max(0, index) % 8;
        g.blit(RenderPipelines.GUI_TEXTURED, CHIPS, x, y, i * 16, 0, size, size, 16, 16, 128, 16);
    }

    /** Chip colour index for an amount, for drawing stacks. */
    protected static int chipFor(long amount) {
        int idx = 0;
        for (int i = 0; i < STEPS.length; i++) if (STEPS[i] <= amount) idx = i;
        return idx;
    }

    /** Draws a chip with an amount label, centred on cx, cy. */
    protected void drawStake(GuiGraphics g, long amount, int cx, int cy) {
        if (amount <= 0) return;
        drawChip(g, chipFor(amount), cx - 6, cy - 6, 12);
        String s = fmt(amount);
        g.drawString(font, s, cx - font.width(s) / 2, cy + 6, WHITE, true);
    }

    protected void drawCard(GuiGraphics g, int card, int x, int y) {
        if (card < 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, CARDS, x, y, 24, 0, 24, 32, 128, 64);
            return;
        }
        g.blit(RenderPipelines.GUI_TEXTURED, CARDS, x, y, 0, 0, 24, 32, 128, 64);
        int r = Card.rank(card), s = Card.suit(card);
        String rank = switch (r) {
            case 14 -> "A";
            case 13 -> "K";
            case 12 -> "Q";
            case 11 -> "J";
            default -> Integer.toString(r);
        };
        int col = Card.isRed(card) ? 0xFFD01C28 : 0xFF141414;
        g.drawString(font, rank, x + 2, y + 2, col, false);
        g.blit(RenderPipelines.GUI_TEXTURED, CARDS, x + 2, y + 11, s * 8, 40, 7, 7, 128, 64);
        g.blit(RenderPipelines.GUI_TEXTURED, CARDS, x + 8, y + 15, 64 + s * 15, 40, 14, 14, 128, 64);
    }

    protected void drawDie(GuiGraphics g, int value, int x, int y) {
        int v = Math.max(1, Math.min(6, value));
        g.blit(RenderPipelines.GUI_TEXTURED, DICE, x, y, (v - 1) * 16, 0, 16, 16, 96, 16);
    }

    protected void drawSymbol(GuiGraphics g, int sym, int x, int y, int size) {
        g.blit(RenderPipelines.GUI_TEXTURED, SYMBOLS, x, y, sym * 32, 0, size, size, 32, 32, 256, 32);
    }

    /** Draws text shrunk to fit maxW; centred on x when centred is true. */
    protected void drawFit(GuiGraphics g, String text, int x, int y, int maxW, int color, boolean centred) {
        int w = font.width(text);
        float s = w > maxW ? maxW / (float) w : 1f;
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(centred ? x - w * s / 2f : x, y + (1 - s) * 4f);
        pose.scale(s, s);
        g.drawString(font, text, 0, 0, color, false);
        pose.popMatrix();
    }

    protected void box(GuiGraphics g, int x1, int y1, int x2, int y2, int fill, int border) {
        g.fill(x1, y1, x2, y2, fill);
        g.renderOutline(x1, y1, x2 - x1, y2 - y1, border);
    }

    protected boolean in(double mx, double my, int x1, int y1, int x2, int y2) {
        return mx >= x1 && mx < x2 && my >= y1 && my < y2;
    }

    protected void sound(SoundEvent e, float pitch) {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(e, pitch));
    }

    protected void click() {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    protected void winSound(long amount) {
        if (amount > 0) sound(SoundEvents.PLAYER_LEVELUP, 1.2f);
    }

    protected Button button(String label, int x, int y, int w, Runnable r) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> r.run()).bounds(x, y, w, 16).build());
    }
}
