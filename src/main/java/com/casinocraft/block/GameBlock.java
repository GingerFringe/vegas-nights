package com.casinocraft.block;

import com.casinocraft.GameType;
import com.casinocraft.game.ServerGames;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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

/** A casino game block: right-click opens its game on the server. */
public class GameBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape TABLE = Shapes.or(
            Block.box(0, 11, 0, 16, 15, 16),
            Block.box(5, 2, 5, 11, 11, 11),
            Block.box(2, 0, 2, 14, 2, 14));
    private static final VoxelShape MACHINE = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape COUNTER = Block.box(0, 0, 0, 16, 16, 16);
    private static final VoxelShape[] WHEEL = new VoxelShape[4];

    static {
        // Wheel faces north by default: a disc in the middle plus a base.
        VoxelShape ns = Shapes.or(Block.box(0, 2, 6, 16, 16, 10), Block.box(3, 0, 3, 13, 2, 13));
        VoxelShape ew = Shapes.or(Block.box(6, 2, 0, 10, 16, 16), Block.box(3, 0, 3, 13, 2, 13));
        WHEEL[0] = ns; WHEEL[1] = ew; WHEEL[2] = ns; WHEEL[3] = ew;
    }

    /** Tables in a high-limit room take bigger bets. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty HIGH_LIMIT =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("high_limit");

    private final GameType type;
    private final MapCodec<GameBlock> codec;

    public GameBlock(GameType type, Properties properties) {
        super(properties);
        this.type = type;
        this.codec = simpleCodec(p -> new GameBlock(type, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HIGH_LIMIT, false));
    }

    public GameType gameType() {
        return type;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HIGH_LIMIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (type.shape) {
            case TABLE -> TABLE;
            case MACHINE -> MACHINE;
            case COUNTER -> COUNTER;
            case WHEEL -> WHEEL[state.getValue(FACING).get2DDataValue()];
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ServerGames.open(sp, type, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
