package com.casinocraft.item;

import com.casinocraft.effect.Intoxication;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A drink from the bar. strength: 0 none, 1 beer and wine, 2 cocktails, 3 liquor. -1 is an energy drink. */
public class DrinkItem extends Item {
    private final int strength;

    public DrinkItem(Properties p, int strength) {
        super(p);
        this.strength = strength;
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        net.minecraft.world.InteractionResult r = super.use(level, player, hand);
        if (!level.isClientSide() && player.isUsingItem() && strength != 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), com.casinocraft.registry.ModSounds.BOTTLE_OPEN,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 0.9f + player.getRandom().nextFloat() * 0.2f);
        }
        return r;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity e) {
        if (!level.isClientSide()) {
            if (strength < 0) Intoxication.energy(e);
            else Intoxication.drink(e, strength);
            if (strength > 0) {
                // A good burp after the booze (louder and deeper for the strong stuff)
                level.playSound(null, e.getX(), e.getY(), e.getZ(), net.minecraft.sounds.SoundEvents.PLAYER_BURP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.7f + strength * 0.15f, 1.05f - strength * 0.1f + e.getRandom().nextFloat() * 0.1f);
            }
        }
        return super.finishUsingItem(stack, level, e);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        String s = switch (strength) {
            case -1 -> "Energy: speed and haste, sobers you up";
            case 1 -> "Light drink";
            case 2 -> "Cocktail";
            case 3 -> "Strong liquor";
            default -> "Non-alcoholic";
        };
        out.accept(Component.literal(s).withStyle(ChatFormatting.GRAY));
    }
}
