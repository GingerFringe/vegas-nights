package com.casinocraft.game;

import com.casinocraft.GameType;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Credits;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;

/** Exchanges valuable items for credits and back at the configured values. */
public final class CashierHandler extends GameHandler {
    private static final int MAX_WITHDRAW = 64 * 36;

    public CashierHandler() {
        super(GameType.CASHIER);
    }

    static Item item(String id) {
        Identifier rl = Identifier.tryParse(id);
        if (rl == null) return null;
        Item it = BuiltInRegistries.ITEM.getValue(rl);
        return it == Items.AIR ? null : it;
    }

    static int count(Inventory inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    @Override
    public CompoundTag state(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        ListTag items = new ListTag();
        for (Map.Entry<String, Long> e : CasinoConfig.get().currency.entrySet()) {
            Item it = item(e.getKey());
            if (it == null) continue;
            CompoundTag c = new CompoundTag();
            c.putString("id", e.getKey());
            c.putLong("value", e.getValue());
            c.putInt("have", count(p.getInventory(), it));
            items.add(c);
        }
        t.put("items", items);
        ListTag chips = new ListTag();
        for (com.casinocraft.item.ChipItem c : com.casinocraft.registry.ModItems.CHIPS) {
            CompoundTag ct = new CompoundTag();
            ct.putString("id", BuiltInRegistries.ITEM.getKey(c).toString());
            ct.putLong("value", c.value);
            ct.putInt("have", count(p.getInventory(), c));
            chips.add(ct);
        }
        t.put("chips", chips);
        t.putLong("cash", com.casinocraft.economy.Cash.value(p));
        return t;
    }

    @Override
    public String action(ServerPlayer p, String action, CompoundTag args) {
        if (action.equals("buychips") || action.equals("cashchips")) return chips(p, action, args);
        if (action.equals("getcash")) {
            long amount = args.getLongOr("amount", 0);
            if (amount <= 0) throw new GameError("Choose an amount");
            if (amount > 10_000_000L) throw new GameError("The cashier can hand out up to $10,000,000 at once");
            if (!Credits.take(p, amount)) throw new GameError("Not enough credits");
            com.casinocraft.economy.Cash.give(p, amount);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), com.casinocraft.registry.ModSounds.CASH, net.minecraft.sounds.SoundSource.PLAYERS, 0.9f, 1.0f);
            return "Cashed out " + com.casinocraft.item.MoneyItem.dollars(amount);
        }
        if (action.equals("depositcash")) {
            long total = com.casinocraft.economy.Cash.takeAll(p);
            if (total == 0) throw new GameError("You have no cash");
            Credits.add(p, total);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), com.casinocraft.registry.ModSounds.CASH, net.minecraft.sounds.SoundSource.PLAYERS, 0.9f, 1.1f);
            return "Bought " + String.format("%,d", total) + " credits with cash";
        }
        String id = args.getStringOr("item", "");
        Long value = CasinoConfig.get().currency.get(id);
        Item item = item(id);
        if (value == null || item == null) throw new GameError("The cashier doesn't take that");
        int requested = args.getIntOr("count", 1);
        Inventory inv = p.getInventory();
        switch (action) {
            case "deposit" -> {
                int have = count(inv, item);
                int n = requested < 0 ? have : Math.min(requested, have);
                if (n <= 0) throw new GameError("You have none to exchange");
                int left = n;
                for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
                    ItemStack s = inv.getItem(i);
                    if (!s.is(item)) continue;
                    int k = Math.min(left, s.getCount());
                    s.shrink(k);
                    left -= k;
                }
                inv.setChanged();
                long credits = value * n;
                Credits.add(p, credits);
                return "Exchanged " + n + " for " + credits + " credits";
            }
            case "withdraw" -> {
                long bal = Credits.get(p);
                long afford = bal / value;
                long n = requested < 0 ? Math.min(afford, MAX_WITHDRAW) : Math.min(requested, MAX_WITHDRAW);
                if (n <= 0 || n > afford) throw new GameError("Not enough credits");
                Credits.set(p, bal - n * value);
                long left = n;
                int max = new ItemStack(item).getMaxStackSize();
                while (left > 0) {
                    int k = (int) Math.min(left, max);
                    ItemStack stack = new ItemStack(item, k);
                    if (!inv.add(stack) || !stack.isEmpty()) p.drop(stack, false);
                    left -= k;
                }
                return "Cashed out " + n + " for " + n * value + " credits";
            }
            default -> throw new GameError("Unknown action");
        }
    }

    private String chips(ServerPlayer p, String action, CompoundTag args) {
        Inventory inv = p.getInventory();
        if (action.equals("cashchips")) {
            long total = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.getItem() instanceof com.casinocraft.item.ChipItem c) {
                    total += c.value * s.getCount();
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
            if (total == 0) throw new GameError("You have no chips");
            Credits.add(p, total);
            return "Cashed in chips for " + total + " credits";
        }
        long value = args.getLongOr("value", 0);
        com.casinocraft.item.ChipItem chip = null;
        for (com.casinocraft.item.ChipItem c : com.casinocraft.registry.ModItems.CHIPS) if (c.value == value) chip = c;
        if (chip == null) throw new GameError("No such chip");
        int n = Math.max(1, Math.min(args.getIntOr("count", 1), 64));
        if (!Credits.take(p, chip.value * n)) throw new GameError("Not enough credits");
        com.casinocraft.economy.Wallet.giveChips(p, chip, n);
        return "Bought " + n + " x " + chip.value + " chips";
    }
}
