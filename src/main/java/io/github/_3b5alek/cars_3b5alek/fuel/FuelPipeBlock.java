package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.fluid.FluidNet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pipe: it joins to pipes and fuel blocks beside it, which the shape shows. While fluid goes through it, a
 * window along it shows the fluid moving (FLOW: 0 nothing, 1 fuel, 2 oil, 3 lava or anything else).
 */
public class FuelPipeBlock extends Block {
    public static final IntegerProperty FLOW = IntegerProperty.create("flow", 0, 3);
    /** How long after the last fluid went through the window stays lit. */
    private static final int SHOWN = 30;
    /** When fluid last went through each pipe: on this server only, not saved (it would be stale anyway). */
    private static final java.util.Map<Level, it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap> LAST =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    public static void showFlow(Level level, BlockPos pos, net.minecraft.world.level.material.Fluid fluid) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof FuelPipeBlock pipe)) {
            return;
        }
        LAST.computeIfAbsent(level, l -> new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap())
                .put(pos.asLong(), level.getGameTime());
        int shown = fluid.isSame(io.github._3b5alek.cars_3b5alek.fluid.ModFluids.FUEL.get()) ? 1
                : fluid.isSame(io.github._3b5alek.cars_3b5alek.fluid.ModFluids.OIL.get()) ? 2 : 3;
        if (state.getValue(FLOW) != shown) {
            level.setBlock(pos, state.setValue(FLOW, shown), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, pipe, SHOWN);
        }
    }

    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
            RandomSource random) {
        if (state.getValue(FLOW) == 0) {
            return;
        }
        var times = LAST.get(level);
        long since = level.getGameTime() - (times == null ? 0 : times.getOrDefault(pos.asLong(), 0L));
        if (since < SHOWN) {
            level.scheduleTick(pos, this, (int) (SHOWN - since) + 1);
        } else {
            level.setBlock(pos, state.setValue(FLOW, 0), Block.UPDATE_CLIENTS);
            if (times != null) {
                times.remove(pos.asLong());
            }
        }
    }
    public static final Map<Direction, BooleanProperty> ARMS = Map.of(
            Direction.NORTH, BooleanProperty.create("north"), Direction.EAST, BooleanProperty.create("east"),
            Direction.SOUTH, BooleanProperty.create("south"), Direction.WEST, BooleanProperty.create("west"),
            Direction.UP, BooleanProperty.create("up"), Direction.DOWN, BooleanProperty.create("down"));
    private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);

    public FuelPipeBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(FLOW, 0);
        for (BooleanProperty arm : ARMS.values()) {
            state = state.setValue(arm, false);
        }
        this.registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        ARMS.values().forEach(builder::add);
        builder.add(FLOW);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connected(this.defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    /** Beside a pipe the arm is certain; beside nothing it goes; machines are decided in neighborChanged. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (neighbour.getBlock() instanceof FuelPipeBlock) {
            return state.setValue(ARMS.get(side), true);
        }
        return neighbour.isAir() ? state.setValue(ARMS.get(side), false) : state;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation from,
            boolean moved) {
        BlockState now = connected(state, level, pos);
        if (now != state) {
            level.setBlock(pos, now, 2);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        BlockState now = connected(state, level, pos);
        if (now != state) {
            level.setBlock(pos, now, 2);
        }
    }

    /** An arm toward a pipe, or toward any block with a fluid handler on the face that touches this pipe. */
    private BlockState connected(BlockState state, Level level, BlockPos pos) {
        for (Map.Entry<Direction, BooleanProperty> arm : ARMS.entrySet()) {
            BlockPos next = pos.relative(arm.getKey());
            boolean joins = level.getBlockState(next).getBlock() instanceof FuelPipeBlock
                    || FluidNet.handlerAt(level, next, arm.getKey().getOpposite()) != null;
            state = state.setValue(arm.getValue(), joins);
        }
        return state;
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
