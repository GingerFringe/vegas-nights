package com.casinocraft.economy;

import com.casinocraft.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Pays out physical chips, largest denominations first. */
public final class Chips {
    private Chips() {}

    public static List<ItemStack> stacks(long amount) {
        List<ItemStack> out = new ArrayList<>();
        long rest = Math.max(0, amount);
        for (int i = ModItems.CHIPS.size() - 1; i >= 0 && rest > 0; i--) {
            var c = ModItems.CHIPS.get(i);
            long n = rest / c.value;
            rest -= n * c.value;
            while (n > 0) {
                int k = (int) Math.min(n, 64);
                out.add(new ItemStack(c, k));
                n -= k;
            }
        }
        return out;
    }

    /** Puts the chips in the player's inventory, dropping what doesn't fit at their feet. */
    public static void give(ServerPlayer p, long amount) {
        for (ItemStack s : stacks(amount)) {
            if (!p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
        }
    }
}
