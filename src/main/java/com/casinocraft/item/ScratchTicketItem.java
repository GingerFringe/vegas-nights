package com.casinocraft.item;

import com.casinocraft.lottery.ScratchTickets;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A free scratch-off ticket: use it to scratch the nine panels. Three of a kind wins chips. */
public class ScratchTicketItem extends Item {
    public ScratchTicketItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) ScratchTickets.scratch(sp, player.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.literal("Match three to win up to 100,000 chips").withStyle(ChatFormatting.GOLD));
        out.accept(Component.literal("Right-click to scratch").withStyle(ChatFormatting.GRAY));
    }
}
