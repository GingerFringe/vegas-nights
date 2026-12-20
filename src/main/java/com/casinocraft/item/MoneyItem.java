package com.casinocraft.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Cash: dollar bills and bundles. Spent at shops; traded 1:1 for credits at a cashier or the bank. Cannot be crafted. */
public class MoneyItem extends Item {
    public final long value;

    public MoneyItem(Properties p, long value) {
        super(p);
        this.value = value;
    }

    public static String dollars(long v) {
        return "$" + String.format("%,d", v);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.literal("Cash: " + dollars(value)).withStyle(ChatFormatting.GREEN));
        if (stack.getCount() > 1) out.accept(Component.literal("Stack: " + dollars(value * stack.getCount())).withStyle(ChatFormatting.GRAY));
        out.accept(Component.literal("Spend at shops; swap for credits at a cashier").withStyle(ChatFormatting.DARK_GRAY));
    }
}
