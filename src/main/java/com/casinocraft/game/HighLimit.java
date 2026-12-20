package com.casinocraft.game;

import com.casinocraft.economy.Credits;
import com.casinocraft.economy.Wallet;
import net.minecraft.world.entity.player.Player;

/** Who may enter a high-limit room. */
public final class HighLimit {
    private HighLimit() {}

    /** Credits plus the value of the chips the player carries. */
    public static long funds(Player p) {
        return Credits.get(p) + Wallet.chipValue(p);
    }
}
