package com.casinocraft.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Right-click another player to propose. What happens in Vegas... */
public class WeddingRingItem extends Item {
    public WeddingRingItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player other)) return InteractionResult.PASS;
        if (player.level() instanceof ServerLevel server) {
            Component msg = Component.literal("\u2764 " + player.getName().getString() + " proposed to " + other.getName().getString() + " with a wedding ring!");
            server.getServer().getPlayerList().broadcastSystemMessage(msg, false);
            server.sendParticles(ParticleTypes.HEART, other.getX(), other.getY() + 2, other.getZ(), 12, 0.6, 0.4, 0.6, 0.1);
            server.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2, player.getZ(), 6, 0.4, 0.3, 0.4, 0.1);
            ItemStack ring = stack.split(1);
            if (!other.getInventory().add(ring)) other.drop(ring, false);
        }
        return InteractionResult.SUCCESS;
    }
}
