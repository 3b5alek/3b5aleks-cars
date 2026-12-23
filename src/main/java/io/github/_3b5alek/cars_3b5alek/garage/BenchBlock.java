package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A workbench two blocks long with a 3 by 5 floor for a car on the side it faces. The garage bench
 * and the paint shop are both one of these.
 */
public abstract class BenchBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The second half of the bench; only the other one remembers anything. */
    public static final BooleanProperty SIDE = BooleanProperty.create("side");

    /** From the main half's middle to the middle of the floor, along the car-facing axes. */
    private static final Vec3 FLOOR_MIDDLE = new Vec3(2, 0, -1);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);


    protected BenchBlock(Properties properties) {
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

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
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

    /** In creative, breaking the second half must not drop a spare bench from the first. */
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

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Nothing is drawn from a block model; the bench and its floor are drawn by its block entity renderer. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** The half that has the block entity. */
    protected static BlockPos mainHalf(BlockPos pos, BlockState state) {
        return state.getValue(SIDE) ? pos.relative(toOtherHalf(state)) : pos;
    }

    /** The way a car on the floor points. The floor lies on the side the bench faces. */
    public static float carYaw(BlockState state) {
        return state.getValue(FACING).toYRot() + 90.0F;
    }

    /** The middle of the floor, from the bench's main half. */
    public static Vec3 floorMiddle(BlockPos main, BlockState state) {
        return Vec3.atBottomCenterOf(main).add(FLOOR_MIDDLE.yRot((float) -Math.toRadians(carYaw(state))));
    }

    /** The car standing on the floor, if one is: its middle must be on the floor. Works on both sides. */
    public static @Nullable CarEntity carOnFloor(Level level, BlockPos main, BlockState state) {
        Vec3 middle = floorMiddle(main, state);
        double reach = 3;
        for (CarEntity car : level.getEntitiesOfClass(CarEntity.class,
                new AABB(middle, middle).inflate(reach, 1.5, reach))) {
            // Turn the offset back so that z runs along the floor.
            Vec3 at = car.position().subtract(middle).yRot((float) Math.toRadians(carYaw(state)));
            // Half the floor, and a little past its edge.
            if (!car.isRemoved() && Math.abs(at.x) <= 1.75 && Math.abs(at.z) <= 2.75) {
                return car;
            }
        }
        return null;
    }
}
