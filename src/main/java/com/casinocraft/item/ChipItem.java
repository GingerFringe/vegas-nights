package com.casinocraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** A physical casino chip. Trade it at the cashier, hand it to a friend, or spend it at a shop. */
public class ChipItem extends Item {
    public final long value;

    public ChipItem(Properties p, long value) {
        super(p);
        this.value = value;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.literal("Worth " + value + " credits").withStyle(ChatFormatting.GOLD));
        if (stack.getCount() > 1) out.accept(Component.literal("Stack: " + value * stack.getCount() + " credits").withStyle(ChatFormatting.GRAY));
    }
}
