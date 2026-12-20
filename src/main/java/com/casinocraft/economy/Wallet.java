package com.casinocraft.economy;

import com.casinocraft.item.ChipItem;
import com.casinocraft.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Credits plus the casino chips a player carries. Shops take credits first, then chips (change goes back as credits). */
public final class Wallet {
    private Wallet() {}

    public static long chipValue(Player p) {
        long v = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof ChipItem c) v += c.value * s.getCount();
        }
        return v;
    }

    /** Pays the amount; returns false and changes nothing if the player can't afford it. */
    public static boolean pay(Player p, long amount) {
        if (amount < 0) return false;
        long credits = Credits.get(p);
        if (credits >= amount) {
            Credits.set(p, credits - amount);
            return true;
        }
        if (credits + chipValue(p) < amount) return false;
        long due = amount - credits;
        Credits.set(p, 0);
        Inventory inv = p.getInventory();
        // Spend small chips first so big ones are kept, then break a bigger chip if needed.
        List<ChipItem> chips = ModItems.CHIPS;
        for (ChipItem c : chips) {
            for (int i = 0; i < inv.getContainerSize() && due > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (!s.is(c)) continue;
                while (s.getCount() > 0 && due > 0) {
                    s.shrink(1);
                    due -= c.value;
                }
            }
            if (due <= 0) break;
        }
        inv.setChanged();
        if (due < 0) Credits.add(p, -due); // change
        return true;
    }

    /** Gives `count` chips of one value (dropping any that don't fit) and returns their total value. */
    public static long giveChips(Player p, ChipItem chip, int count) {
        ItemStack stack = new ItemStack(chip, count);
        if (!p.getInventory().add(stack) || !stack.isEmpty()) p.drop(stack, false);
        return chip.value * count;
    }
}
