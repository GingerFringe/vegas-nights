package com.casinocraft.block;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.game.HighLimit;
import com.casinocraft.perm.Managers;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The velvet rope across a high-limit room's entrance. FACING points into the room. Right-click to
 * be let through: going in needs enough credits, coming out is always allowed.
 */
public class VelvetRopeBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<VelvetRopeBlock> CODEC = simpleCodec(VelvetRopeBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);
    private static final VoxelShape COLLIDE = Shapes.or(Block.box(0, 0, 0, 16, 24, 16));

    public VelvetRopeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return COLLIDE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        Direction in = state.getValue(FACING);
        // Which side is the player on? Positive means already inside.
        double side = (sp.getX() - (pos.getX() + 0.5)) * in.getStepX() + (sp.getZ() - (pos.getZ() + 0.5)) * in.getStepZ();
        boolean entering = side < 0;
        long need = CasinoConfig.get().odds.highLimitEntry;
        if (entering && !Managers.isManager(sp) && HighLimit.funds(sp) < need) {
            sp.displayClientMessage(Component.literal("High Limit Room: you need " + String.format("%,d", need)
                    + " credits to enter (you have " + String.format("%,d", HighLimit.funds(sp)) + ")"), true);
            level.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.8f, 0.9f);
            return InteractionResult.SUCCESS;
        }
        Direction to = entering ? in : in.getOpposite();
        BlockPos dest = pos.relative(to);
        if (!level.getBlockState(dest).getCollisionShape(level, dest).isEmpty()
                || !level.getBlockState(dest.above()).getCollisionShape(level, dest.above()).isEmpty()) {
            sp.displayClientMessage(Component.literal("Something is blocking the way"), true);
            return InteractionResult.SUCCESS;
        }
        sp.connection.teleport(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5, to.toYRot(), sp.getXRot());
        level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
        if (entering) sp.displayClientMessage(Component.literal("Welcome to the High Limit Room"), true);
        return InteractionResult.SUCCESS;
    }
}
