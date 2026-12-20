package com.casinocraft.client.screen;

import com.casinocraft.game.ServerGames;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

public class CashierScreen extends CasinoScreen {
    private static final int ROWS = 6, ROW_H = 24, LIST_Y = 36;
    private int scroll;
    private boolean chipMode, cashMode;
    private static final long[] CASH_AMOUNTS = {100, 1_000, 10_000, 100_000, 1_000_000};
    private final Map<String, ItemStack> stacks = new HashMap<>();

    public CashierScreen(BlockPos pos) {
        super("cashier", pos, Component.literal("Cashier"));
    }

    private ListTag items() {
        return data.getListOrEmpty(chipMode ? "chips" : "items");
    }

    private ItemStack stack(String id) {
        return stacks.computeIfAbsent(id, k -> {
            Identifier rl = Identifier.tryParse(k);
            var item = rl == null ? Items.BARRIER : BuiltInRegistries.ITEM.getValue(rl);
            return new ItemStack(item);
        });
    }

    @Override
    protected void onState(boolean first) {
        if (!first && !message.isEmpty()) sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f);
        scroll = Math.max(0, Math.min(scroll, items().size() - ROWS));
    }

    @Override
    protected void addWidgets() {
        ListTag items = items();
        if (cashMode) {
            for (int r = 0; r < CASH_AMOUNTS.length; r++) {
                long amt = CASH_AMOUNTS[r];
                int y = top + LIST_Y + r * ROW_H + 4;
                button("Withdraw", left + 230, y, 70, () -> cash(amt)).active = credits >= amt;
            }
            int y = top + LIST_Y + CASH_AMOUNTS.length * ROW_H + 4;
            button("All credits", left + 230, y, 70, () -> cash(credits)).active = credits > 0;
            button("Deposit all cash", left + 14, top + 190, 100, () -> send("depositcash")).active = data.getLongOr("cash", 0) > 0;
            button("Items", left + 118, top + 190, 44, () -> mode(false, false));
            button("Chips", left + 164, top + 190, 44, () -> mode(true, false));
            return;
        }
        if (chipMode) {
            boolean any = false;
            for (int r = 0; r < ROWS && r < items.size(); r++) {
                CompoundTag c = items.getCompoundOrEmpty(r);
                long value = c.getLongOr("value", 1);
                any |= c.getIntOr("have", 0) > 0;
                int y = top + LIST_Y + r * ROW_H + 4;
                button("Buy 1", left + 176, y, 38, () -> chips(value, 1)).active = credits >= value;
                button("10", left + 216, y, 28, () -> chips(value, 10)).active = credits >= value * 10;
                button("64", left + 246, y, 28, () -> chips(value, 64)).active = credits >= value * 64;
            }
            button("Cash in all chips", left + 14, top + 190, 100, () -> send("cashchips")).active = any;
            button("Items", left + 118, top + 190, 44, () -> mode(false, false));
            button("Cash", left + 164, top + 190, 44, () -> mode(false, true));
            if (admin) button("Settings", left + W - 74, top + 190, 60, () ->
                    net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                            new com.casinocraft.net.CasinoPayloads.Action(ServerGames.SETTINGS, pos, "load", new CompoundTag())));
            return;
        }
        for (int r = 0; r < ROWS && r + scroll < items.size(); r++) {
            CompoundTag c = items.getCompoundOrEmpty(r + scroll);
            String id = c.getStringOr("id", "");
            int have = c.getIntOr("have", 0);
            long value = c.getLongOr("value", 1);
            int y = top + LIST_Y + r * ROW_H + 4;
            button("+1", left + 170, y, 22, () -> tx("deposit", id, 1)).active = have > 0;
            button("All", left + 194, y, 26, () -> tx("deposit", id, -1)).active = have > 0;
            button("1", left + 232, y, 20, () -> tx("withdraw", id, 1)).active = credits >= value;
            button("10", left + 254, y, 22, () -> tx("withdraw", id, 10)).active = credits >= value * 10;
            button("Max", left + 278, y, 28, () -> tx("withdraw", id, -1)).active = credits >= value;
        }
        if (items.size() > ROWS) {
            button("▲", left + 14, top + 190, 20, () -> scroll(-1)).active = scroll > 0;
            button("▼", left + 36, top + 190, 20, () -> scroll(1)).active = scroll + ROWS < items.size();
        }
        button("Chips", left + 118, top + 190, 44, () -> mode(true, false));
        button("Cash", left + 164, top + 190, 44, () -> mode(false, true));
        if (admin) button("Settings", left + W - 74, top + 190, 60, () -> {
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                    new com.casinocraft.net.CasinoPayloads.Action(ServerGames.SETTINGS, pos, "load", new CompoundTag()));
        });
    }

    private void mode(boolean chips, boolean cash) {
        chipMode = chips;
        cashMode = cash;
        scroll = 0;
        rebuildWidgets();
    }

    private void cash(long amount) {
        CompoundTag t = new CompoundTag();
        t.putLong("amount", amount);
        send("getcash", t);
    }

    private void chips(long value, int count) {
        CompoundTag t = new CompoundTag();
        t.putLong("value", value);
        t.putInt("count", count);
        send("buychips", t);
    }

    private void scroll(int d) {
        int max = Math.max(0, items().size() - ROWS);
        int ns = Math.max(0, Math.min(max, scroll + d));
        if (ns != scroll) {
            scroll = ns;
            rebuildWidgets();
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy != 0) scroll(dy > 0 ? -1 : 1);
        return true;
    }

    private void tx(String action, String id, int count) {
        CompoundTag t = new CompoundTag();
        t.putString("item", id);
        t.putInt("count", count);
        send(action, t);
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        if (cashMode) {
            drawFit(g, "Trade credits for cash, 1 credit = $1. Shops take cash only.", left + 14, top + 24, W - 28, GREY, false);
            for (int r = 0; r <= CASH_AMOUNTS.length; r++) {
                int y = top + LIST_Y + r * ROW_H;
                g.fill(left + 12, y, left + W - 12, y + ROW_H - 2, r % 2 == 0 ? 0x60000000 : 0x30000000);
                long amt = r < CASH_AMOUNTS.length ? CASH_AMOUNTS[r] : credits;
                ItemStack st = stack(amt >= 10_000 ? "casinocraft:cash_10000" : amt >= 1000 ? "casinocraft:cash_1000" : "casinocraft:cash_100");
                g.renderItem(st, left + 16, y + 3);
                String label = r < CASH_AMOUNTS.length ? "$" + fmt(amt) : "Everything ($" + fmt(credits) + ")";
                g.drawString(font, label, left + 36, y + 8, 0xFF7CE07C, false);
                g.drawString(font, fmt(amt) + " credits", left + 150, y + 8, GOLD, false);
            }
            g.drawString(font, "Cash on you: $" + fmt(data.getLongOr("cash", 0)), left + 214, top + 194, 0xFF7CE07C, false);
            return;
        }
        g.drawString(font, chipMode ? "Chip" : "Item", left + 36, top + 24, GREY, false);
        g.drawString(font, "Credits", left + 120, top + 24, GREY, false);
        if (chipMode) {
            g.drawString(font, "Buy chips with credits", left + 180, top + 24, GREY, false);
        } else {
            g.drawString(font, "Cash in", left + 176, top + 24, GREY, false);
            g.drawString(font, "Cash out", left + 246, top + 24, GREY, false);
        }
        ListTag items = items();
        for (int r = 0; r < ROWS && r + scroll < items.size(); r++) {
            CompoundTag c = items.getCompoundOrEmpty(r + scroll);
            String id = c.getStringOr("id", "");
            int y = top + LIST_Y + r * ROW_H;
            g.fill(left + 12, y, left + W - 12, y + ROW_H - 2, r % 2 == 0 ? 0x60000000 : 0x30000000);
            ItemStack st = stack(id);
            g.renderItem(st, left + 16, y + 3);
            String name = st.getHoverName().getString();
            if (font.width(name) > 82) name = font.plainSubstrByWidth(name, 78) + "..";
            g.drawString(font, name, left + 36, y + 4, WHITE, false);
            g.drawString(font, "You have " + c.getIntOr("have", 0), left + 36, y + 13, GREY, false);
            g.drawString(font, fmt(c.getLongOr("value", 0)), left + 120, y + 8, GOLD, false);
        }
        if (chipMode) return;
        if (items.isEmpty()) g.drawCenteredString(font, "The cashier is closed (no currencies configured).", left + W / 2, top + 90, GREY);
        else g.drawString(font, (scroll + 1) + "-" + Math.min(items.size(), scroll + ROWS) + " of " + items.size(), left + 62, top + 194, GREY, false);
    }
}
