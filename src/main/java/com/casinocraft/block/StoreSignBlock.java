package com.casinocraft.block;

import com.casinocraft.perm.Managers;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A storefront sign panel: a dark, gold-trimmed board whose first block draws the store's name in
 * glowing letters across the row. A manager can rename it with a renamed name tag and recolor it
 * with a dye.
 */
public class StoreSignBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<StoreSignBlock> CODEC = simpleCodec(StoreSignBlock::new);
    private static final java.util.Map<Direction, VoxelShape> SHAPES = new java.util.EnumMap<>(Direction.class);

    static {
        // FACING is the side the text faces; the board sits against the opposite side of the block.
        SHAPES.put(Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 3));
        SHAPES.put(Direction.NORTH, Block.box(0, 0, 13, 16, 16, 16));
        SHAPES.put(Direction.EAST, Block.box(0, 0, 0, 3, 16, 16));
        SHAPES.put(Direction.WEST, Block.box(13, 0, 0, 16, 16, 16));
    }

    public StoreSignBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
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
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPES.get(s.getValue(FACING));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StoreSignBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean tag = stack.is(Items.NAME_TAG) && stack.has(DataComponents.CUSTOM_NAME);
        boolean dye = stack.getItem() instanceof DyeItem;
        if (!tag && !dye) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (!Managers.isManager(sp)) {
            sp.displayClientMessage(Component.literal("Only casino managers can change store signs"), true);
            return InteractionResult.SUCCESS;
        }
        StoreSignBlockEntity sign = anchor(level, pos, state);
        if (sign == null) {
            sp.displayClientMessage(Component.literal("Click the sign's left end"), true);
            return InteractionResult.SUCCESS;
        }
        if (tag) sign.set(stack.getHoverName().getString(), sign.color, sign.span);
        else sign.set(sign.text, ((DyeItem) stack.getItem()).getDyeColor().getTextColor(), sign.span);
        sp.displayClientMessage(Component.literal("Sign updated"), true);
        return InteractionResult.SUCCESS;
    }

    /** The block entity that draws the row this block belongs to: walks toward the viewer's left. */
    static StoreSignBlockEntity anchor(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        Direction left = facing.getClockWise(); // the viewer looks opposite to FACING
        BlockPos p = pos;
        for (int i = 0; i < 16; i++) {
            if (level.getBlockEntity(p) instanceof StoreSignBlockEntity s && (!s.text.isEmpty() || s.span > 1)) return s;
            BlockPos next = p.relative(left);
            BlockState ns = level.getBlockState(next);
            if (!(ns.getBlock() instanceof StoreSignBlock) || ns.getValue(FACING) != facing) break;
            p = next;
        }
        return level.getBlockEntity(pos) instanceof StoreSignBlockEntity s ? s : null;
    }
}
