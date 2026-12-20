package com.casinocraft.item;

import com.casinocraft.entity.CarColor;
import com.casinocraft.entity.CarEntity;
import com.casinocraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Consumer;

/** A car in your pocket: use it on the ground to park it there. */
public class CarItem extends Item {
    public final CarColor color;

    public CarItem(Properties p, CarColor color) {
        super(p);
        this.color = color;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        CarEntity car = ModEntities.CAR.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (car == null) return InteractionResult.FAIL;
        Player player = ctx.getPlayer();
        float yaw = player == null ? 0 : player.getYRot();
        car.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        car.setYBodyRot(yaw);
        car.setYHeadRot(yaw);
        if (!level.noCollision(car, car.getBoundingBox())) {
            if (player != null) player.displayClientMessage(Component.literal("There's no room to park here"), true);
            return InteractionResult.FAIL;
        }
        car.setColor(color);
        if (player != null) car.setOwner(player.getUUID());
        level.addFreshEntity(car);
        if (player == null || !player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, TooltipDisplay display,
                                Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.literal("Use on the ground to park it").withStyle(net.minecraft.ChatFormatting.GRAY));
        out.accept(Component.literal("W/S drive, A/D steer, Space honks").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        out.accept(Component.literal("Sneak + right-click to pick it up").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
}
