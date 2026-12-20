package com.casinocraft.economy;

import com.casinocraft.item.MoneyItem;
import com.casinocraft.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The dollar bills a player carries. Shops take cash only; change comes back as bills. */
public final class Cash {
    private Cash() {}

    public static long value(Player p) {
        long v = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof MoneyItem m) v += m.value * s.getCount();
        }
        return v;
    }

    /** Pays the amount in cash; returns false and changes nothing if the player can't afford it. */
    public static boolean pay(Player p, long amount) {
        if (amount < 0 || value(p) < amount) return false;
        if (amount == 0) return true;
        long due = amount;
        Inventory inv = p.getInventory();
        List<MoneyItem> bills = ModItems.MONEY; // smallest first
        // Spend small bills first so big ones are kept, then break a bigger one if needed.
        for (MoneyItem m : bills) {
            for (int i = 0; i < inv.getContainerSize() && due > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (!s.is(m)) continue;
                while (s.getCount() > 0 && due > 0) {
                    s.shrink(1);
                    due -= m.value;
                }
            }
            if (due <= 0) break;
        }
        inv.setChanged();
        if (due < 0) give(p, -due); // change
        return true;
    }

    /** Gives the amount as the fewest bills (dropping any that don't fit). */
    public static void give(Player p, long amount) {
        List<MoneyItem> bills = ModItems.MONEY;
        for (int k = bills.size() - 1; k >= 0 && amount > 0; k--) {
            MoneyItem m = bills.get(k);
            long n = amount / m.value;
            amount -= n * m.value;
            while (n > 0) {
                int c = (int) Math.min(n, 64);
                ItemStack stack = new ItemStack(m, c);
                if (!p.getInventory().add(stack) || !stack.isEmpty()) p.drop(stack, false);
                n -= c;
            }
        }
    }

    /** Takes every bill the player carries and returns their total. */
    public static long takeAll(Player p) {
        long total = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof MoneyItem m) {
                total += m.value * s.getCount();
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        return total;
    }
}
