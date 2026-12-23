package io.github._3b5alek.cars_3b5alek.gate;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.road.ColumnBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A road barrier: a yellow box at the roadside, an arm over five blocks of road and a rest for its end. It
 * opens for the car keys it knows, for redstone, and for drivers who pay if its owner asks a toll.
 */
public class BarrierBlock extends ColumnBlock implements EntityBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** The pieces under the arm are 1 to this; the next one is the rest. */
    static final int ARM = 5;

    private static final VoxelShape BOX = Shapes.or(north(3, 0, 3, 13, 18, 13), north(2, 18, 2, 14, 20, 14));
    private static final VoxelShape REST = north(6, 0, 2, 10, 13, 6);
    private static final VoxelShape OVER = north(7, 13, 0, 9, 16, 16);
    private static final Kind PIECES = new Kind(
            new int[][] {{0, 0}, {1, 0}, {2, 0}, {3, 0}, {4, 0}, {5, 0}, {6, 0}}, -1,
            new VoxelShape[] {BOX, OVER, OVER, OVER, OVER, OVER, REST});
    /** Closed, nothing gets under the arm or climbs over it: as high as a fence, down to the road. */
    private static final java.util.Map<Direction, VoxelShape> STOP = Shapes.rotateHorizontal(north(6, 0, 0, 10, 24, 16));
    private static final java.util.Map<Direction, VoxelShape> STOP_END = Shapes.rotateHorizontal(north(6, 0, 0, 10, 24, 6));

    public BarrierBlock(Properties properties) {
        super(properties, PIECES);
        this.registerDefaultState(this.defaultBlockState().setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    private static boolean underArm(BlockState state) {
        return state.getValue(CELL) >= 1 && state.getValue(CELL) <= ARM;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) && underArm(state) ? Shapes.empty() : super.getShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(OPEN) || state.getValue(CELL) == 0) {
            return getShape(state, level, pos, context);
        }
        return (underArm(state) ? STOP : STOP_END).get(state.getValue(FACING));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return underArm(state) && state.getValue(OPEN);
    }

    /** The space between the box and the rest, as high as a car. */
    static AABB opening(BlockPos base, Direction facing) {
        return AABB.encapsulatingFullBlocks(base.relative(facing), base.relative(facing, ARM).above());
    }

    void setOpen(Level level, BlockPos base, BlockState state, boolean open) {
        for (int cell = 0; cell < kind().size(); cell++) {
            BlockPos at = cellPos(base, state.getValue(FACING), cell);
            BlockState there = level.getBlockState(at);
            if (isPiece(there, state, cell) && there.getValue(OPEN) != open) {
                level.setBlock(at, there.setValue(OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (!level.isClientSide() && by instanceof Player player && level.getBlockEntity(pos) instanceof BarrierBlockEntity barrier) {
            barrier.setAccess(GateAccess.of(player));
        }
    }

    private @Nullable BarrierBlockEntity barrier(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(basePos(pos, state)) instanceof BarrierBlockEntity barrier ? barrier : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean key = stack.is(ModItems.CAR_KEY.get());
        if (!key && !stack.is(ModItems.COIN.get())) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        BarrierBlockEntity barrier = barrier(level, pos, state);
        if (!level.isClientSide() && barrier != null) {
            if (key) {
                barrier.setAccess(barrier.access().pair(player, stack));
            } else {
                barrier.useCoins(player, stack);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        BarrierBlockEntity barrier = barrier(level, pos, state);
        if (!level.isClientSide() && barrier != null) {
            barrier.useHand(player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(CELL) == 0 ? new BarrierBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntities.BARRIER.get()) {
            return null;
        }
        return level.isClientSide() ? (world, pos, now, barrier) -> ((BarrierBlockEntity) barrier).swing(now)
                : (world, pos, now, barrier) -> ((BarrierBlockEntity) barrier).tick(world, pos, now);
    }
}
