package com.casinocraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Heist gear from the black market: the vault keycard and the thermal drill. */
public class HeistItem extends Item {
    private final String[] lines;

    public HeistItem(Properties p, String... lines) {
        super(p);
        this.lines = lines;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        for (int i = 0; i < lines.length; i++) out.accept(Component.literal(lines[i]).withStyle(i == 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
    }
}
