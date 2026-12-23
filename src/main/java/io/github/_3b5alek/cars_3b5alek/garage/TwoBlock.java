package io.github._3b5alek.cars_3b5alek.garage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/** A piece of furniture two blocks long, placed and broken as one. */
public abstract class TwoBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The second half; only the other one drops the item and remembers anything. */
    public static final BooleanProperty SIDE = BooleanProperty.create("side");

    protected TwoBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIDE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE);
    }

    /** Where the other half is, from this one. */
    private static Direction toOtherHalf(BlockState state) {
        Direction along = state.getValue(FACING).getCounterClockWise();
        return state.getValue(SIDE) ? along.getOpposite() : along;
    }

    /** Which way it faces when placed by someone looking this way. */
    protected Direction facingFor(Direction looking) {
        return looking;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(FACING, facingFor(context.getHorizontalDirection()));
        BlockPos other = context.getClickedPos().relative(toOtherHalf(state));
        return context.getLevel().getBlockState(other).canBeReplaced(context) ? state : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        level.setBlock(pos.relative(toOtherHalf(state)), state.setValue(SIDE, true), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (directionToNeighbour == toOtherHalf(state)
                && !(neighbourState.is(this) && neighbourState.getValue(SIDE) != state.getValue(SIDE))) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    /** In creative, breaking the second half must not drop a spare one from the first. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(SIDE)) {
            BlockPos main = pos.relative(toOtherHalf(state));
            if (level.getBlockState(main).is(this)) {
                level.setBlock(main, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** The half that has the block entity. */
    protected static BlockPos mainHalf(BlockPos pos, BlockState state) {
        return state.getValue(SIDE) ? pos.relative(toOtherHalf(state)) : pos;
    }
}
