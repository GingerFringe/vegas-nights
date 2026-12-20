package com.casinocraft.item;

import com.casinocraft.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** A pair of souvenir dice: right-click to roll; everyone nearby sees the result. */
public class LuckyDiceItem extends Item {
    public LuckyDiceItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            int a = 1 + server.random.nextInt(6), b = 1 + server.random.nextInt(6);
            String extra = a + b == 7 ? " - lucky seven!" : a == b ? " - doubles!" : "";
            Component msg = Component.literal("\u2684 " + player.getName().getString() + " rolled " + a + " and " + b + " (" + (a + b) + ")" + extra);
            for (ServerPlayer p : server.players()) if (p.distanceToSqr(player) < 24 * 24) p.sendSystemMessage(msg);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DICE, SoundSource.PLAYERS, 1f, 1f);
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 30);
        }
        return InteractionResult.SUCCESS;
    }
}
