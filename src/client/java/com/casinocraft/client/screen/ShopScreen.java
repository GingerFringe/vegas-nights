package com.casinocraft.client.screen;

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

/** A shopkeeper's counter: buy items with cash (dollar bills). */
public class ShopScreen extends CasinoScreen {
    private static final int ROWS = 7, ROW_H = 21, LIST_Y = 26;
    private int scroll;
    private final Map<String, ItemStack> stacks = new HashMap<>();

    public ShopScreen(BlockPos pos) {
        super("shop", pos, Component.literal("Shop"));
    }

    private ListTag offers() {
        return data.getListOrEmpty("offers");
    }

    private ItemStack stack(String id, int count) {
        ItemStack base = stacks.computeIfAbsent(id, k -> {
            Identifier rl = Identifier.tryParse(k);
            var item = rl == null ? Items.BARRIER : BuiltInRegistries.ITEM.getValue(rl);
            return new ItemStack(item);
        });
        return base.copyWithCount(Math.max(1, Math.min(count, base.getMaxStackSize())));
    }

    @Override
    public Component getTitle() {
        return Component.literal(data.getStringOr("title", "Shop"));
    }

    @Override
    protected String headerFunds() {
        return "Cash: $" + fmt(funds());
    }

    private long funds() {
        return data.getLongOr("cash", 0);
    }

    @Override
    protected void onState(boolean first) {
        if (!first && message.startsWith("Bought")) sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.3f);
        scroll = Math.max(0, Math.min(scroll, offers().size() - ROWS));
    }

    @Override
    protected void addWidgets() {
        if (data.getBooleanOr("closed", false)) {
            button("Close", left + W / 2 - 30, top + 190, 60, this::onClose);
            return;
        }
        ListTag offers = offers();
        for (int r = 0; r < ROWS && r + scroll < offers.size(); r++) {
            CompoundTag c = offers.getCompoundOrEmpty(r + scroll);
            String id = c.getStringOr("id", "");
            long price = c.getLongOr("price", 0);
            int y = top + LIST_Y + r * ROW_H + 2;
            button("Buy", left + 236, y, 32, () -> buy(id, 1)).active = funds() >= price;
            button("x5", left + 272, y, 32, () -> buy(id, 5)).active = funds() >= price * 5;
        }
        if (offers.size() > ROWS) {
            button("▲", left + 14, top + 190, 20, () -> scroll(-1)).active = scroll > 0;
            button("▼", left + 36, top + 190, 20, () -> scroll(1)).active = scroll + ROWS < offers.size();
        }
        button("Close", left + W - 60, top + 190, 46, this::onClose);
    }

    private void buy(String id, int times) {
        CompoundTag t = new CompoundTag();
        t.putString("item", id);
        t.putInt("times", times);
        send("buy", t);
    }

    private void scroll(int d) {
        int max = Math.max(0, offers().size() - ROWS);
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

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        if (data.getBooleanOr("closed", false)) {
            g.drawCenteredString(font, "Sorry, we're closed.", left + W / 2, top + 80, WHITE);
            g.drawCenteredString(font, "This shop is turned off in the Vegas Nights settings.", left + W / 2, top + 96, GREY);
            return;
        }
        ListTag offers = offers();
        ItemStack hovered = null;
        for (int r = 0; r < ROWS && r + scroll < offers.size(); r++) {
            CompoundTag c = offers.getCompoundOrEmpty(r + scroll);
            int count = c.getIntOr("count", 1);
            long price = c.getLongOr("price", 0);
            int y = top + LIST_Y + r * ROW_H;
            g.fill(left + 12, y, left + W - 12, y + ROW_H - 2, r % 2 == 0 ? 0x60000000 : 0x30000000);
            ItemStack st = stack(c.getStringOr("id", ""), count);
            g.renderItem(st, left + 16, y + 1);
            g.renderItemDecorations(font, st, left + 16, y + 1);
            String name = st.getHoverName().getString() + (count > 1 ? " x" + count : "");
            drawFit(g, name, left + 38, y + 6, 140, WHITE, false);
            String p = "$" + fmt(price);
            g.drawString(font, p, left + 228 - font.width(p), y + 6, funds() >= price ? GOLD : RED, false);
            if (in(mx, my, left + 12, y, left + 228, y + ROW_H - 2)) hovered = st;
        }
        g.drawString(font, "Price", left + 200, top + 16, GREY, false);
        if (hovered != null && minecraft != null)
            g.setTooltipForNextFrame(font, hovered, mx, my);
    }
}
