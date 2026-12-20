package com.casinocraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * An elevator floor plate. Right-click it to ride to the next elevator plate above in the same
 * shaft; sneak and right-click to go down.
 */
public class ElevatorBlock extends Block {
    private static final int RANGE = 64;

    public ElevatorBlock(Properties p) {
        super(p);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        boolean down = sp.isShiftKeyDown();
        BlockPos dest = find(level, pos, down);
        if (dest == null) {
            sp.displayClientMessage(Component.literal(down ? "This is the lowest floor" : "This is the top floor"), true);
            return InteractionResult.SUCCESS;
        }
        sp.connection.teleport(sp.getX() - pos.getX() + dest.getX(), dest.getY() + 1, sp.getZ() - pos.getZ() + dest.getZ(), sp.getYRot(), sp.getXRot());
        sp.fallDistance = 0;
        level.playSound(null, dest, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8f, down ? 0.8f : 1.4f);
        sp.displayClientMessage(Component.literal(floorName(level, dest)), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer sp && level.getGameTime() % 40 == 0) {
            sp.displayClientMessage(Component.literal("Elevator: right-click the floor to go up, sneak + right-click to go down"), true);
        }
    }

    private static BlockPos find(Level level, BlockPos from, boolean down) {
        for (int d = 2; d <= RANGE; d++) {
            BlockPos p = from.above(down ? -d : d);
            if (p.getY() < level.getMinY() || p.getY() > level.getMaxY()) return null;
            if (level.getBlockState(p).getBlock() instanceof ElevatorBlock
                    && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                    && level.getBlockState(p.above(2)).getCollisionShape(level, p.above(2)).isEmpty()) {
                return p;
            }
        }
        return null;
    }

    private static String floorName(Level level, BlockPos at) {
        int n = 1;
        for (int d = 2; d <= RANGE * 2; d++) {
            if (level.getBlockState(at.below(d)).getBlock() instanceof ElevatorBlock) n++;
        }
        return n == 1 ? "Lobby" : "Floor " + n;
    }
}
