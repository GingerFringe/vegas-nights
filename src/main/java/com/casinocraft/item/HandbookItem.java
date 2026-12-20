package com.casinocraft.item;

import com.casinocraft.game.ServerGames;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The Casino Manager's Handbook: a guide to the mod, with settings and manager tools for managers. */
public class HandbookItem extends Item {
    public HandbookItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) ServerGames.openHandbook(sp);
        return InteractionResult.SUCCESS;
    }
}
