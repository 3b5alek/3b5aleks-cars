package io.github._3b5alek.cars_3b5alek.fuel;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A pipe: it joins to pipes and fuel blocks beside it, which the shape shows. */
public class FuelPipeBlock extends Block {
    public static final Map<Direction, BooleanProperty> ARMS = Map.of(
            Direction.NORTH, BooleanProperty.create("north"), Direction.EAST, BooleanProperty.create("east"),
            Direction.SOUTH, BooleanProperty.create("south"), Direction.WEST, BooleanProperty.create("west"),
            Direction.UP, BooleanProperty.create("up"), Direction.DOWN, BooleanProperty.create("down"));
    private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);

    public FuelPipeBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any();
        for (BooleanProperty arm : ARMS.values()) {
            state = state.setValue(arm, false);
        }
        this.registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        ARMS.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connected(this.defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return state.setValue(ARMS.get(side), joins(neighbour));
    }

    private BlockState connected(BlockState state, LevelAccessor level, BlockPos pos) {
        for (Map.Entry<Direction, BooleanProperty> arm : ARMS.entrySet()) {
            state = state.setValue(arm.getValue(), joins(level.getBlockState(pos.relative(arm.getKey()))));
        }
        return state;
    }

    private static boolean joins(BlockState other) {
        Block block = other.getBlock();
        return block instanceof FuelPipeBlock || block instanceof FuelMachineBlock || block instanceof FuelTankBlock
                || block instanceof FuelStationBlock;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        for (Map.Entry<Direction, BooleanProperty> arm : ARMS.entrySet()) {
            if (state.getValue(arm.getValue())) {
                Direction d = arm.getKey();
                double x = d.getStepX(), y = d.getStepY(), z = d.getStepZ();
                shape = Shapes.or(shape, Block.box(x < 0 ? 0 : 5, y < 0 ? 0 : 5, z < 0 ? 0 : 5,
                        x > 0 ? 16 : 11, y > 0 ? 16 : 11, z > 0 ? 16 : 11));
            }
        }
        return shape;
    }
}
