package io.github._3b5alek.cars_3b5alek.road;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A traffic light: one light over the lane and one on the pole, seen from both ways along the road.
 *
 * <p>Nothing links the lights of a crossing. Each works out its colour from the world's clock and which way
 * its road runs, so all lights along one road agree and those of the crossing road show red meanwhile. A
 * redstone signal at the base holds it on red.
 */
public class TrafficLightBlock extends ColumnBlock {
    /** The colour showing. Only the four pieces with lamps look different. */
    public enum Light implements StringRepresentable {
        RED("red"), YELLOW("yellow"), GREEN("green");

        private final String name;

        Light(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Light> LIGHT = EnumProperty.create("light", Light.class);

    /** In ticks: how long each road has green, then yellow, then everyone red so the crossing can clear. */
    private static final int GREEN = 200;
    private static final int YELLOW = 50;
    private static final int CLEAR = 30;
    private static final int TURN = GREEN + YELLOW + CLEAR;
    /** Looks at the clock at least this often: a wait stands still while nobody is near, and the clock does not. */
    private static final int LONGEST_WAIT = 20;

    /** The pieces with lamps on them: the pole's light and the one over the lane. */
    public static final int[] LAMPS = {2, 3, 8, 9};

    public static final Kind ARM = new Kind(
            new int[][] {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {0, 4}, {0, 5}, {1, 5}, {2, 5}, {3, 5}, {3, 4}}, -1,
            new VoxelShape[] {
                    Shapes.or(north(4, 0, 4, 12, 3, 12), north(6, 0, 6, 10, 16, 10)),
                    north(6, 0, 6, 10, 16, 10),
                    Shapes.or(north(6, 0, 6, 10, 16, 10), north(3, 7, 4, 13, 16, 12)),
                    Shapes.or(north(6, 0, 6, 10, 16, 10), north(3, 0, 4, 13, 13, 12)),
                    north(6, 0, 6, 10, 16, 10),
                    Shapes.or(north(6, 0, 6, 10, 15, 10), north(7, 10, 10, 9, 13, 16)),
                    north(7, 10, 0, 9, 13, 16), north(7, 10, 0, 9, 13, 16),
                    Shapes.or(north(7, 10, 0, 9, 13, 4), north(5, 0, 4, 11, 13, 12)),
                    north(5, 7, 4, 11, 16, 12)});

    public TrafficLightBlock(Properties properties) {
        super(properties, ARM);
        this.registerDefaultState(this.defaultBlockState().setValue(LIGHT, Light.RED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIGHT);
    }

    /** Where in its cycle a light is whose arm reaches {@code facing}: the road runs across the arm. */
    private static int moment(long time, Direction facing) {
        return (int) Math.floorMod(time + (facing.getAxis() == Direction.Axis.Z ? 0 : TURN), 2L * TURN);
    }

    public static Light light(long time, Direction facing) {
        int moment = moment(time, facing);
        return moment < GREEN ? Light.GREEN : moment < GREEN + YELLOW ? Light.YELLOW : Light.RED;
    }

    private static int untilChange(long time, Direction facing) {
        int moment = moment(time, facing);
        return (moment < GREEN ? GREEN : moment < GREEN + YELLOW ? GREEN + YELLOW : 2 * TURN) - moment;
    }

    /** Shows the right colour now and comes back when it changes. {@code base} is the bottom piece. */
    private void refresh(ServerLevel level, BlockPos base, BlockState state) {
        Direction facing = state.getValue(FACING);
        Light now = level.hasNeighborSignal(base) ? Light.RED : light(level.getGameTime(), facing);
        for (int cell : LAMPS) {
            BlockPos at = cellPos(base, facing, cell);
            BlockState there = level.getBlockState(at);
            if (isPiece(there, state, cell) && there.getValue(LIGHT) != now) {
                level.setBlock(at, there.setValue(LIGHT, now), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (state.getValue(CELL) == 0 && !old.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            @Nullable Orientation orientation, boolean movedByPiston) {
        if (state.getValue(CELL) == 0 && level instanceof ServerLevel server) {
            refresh(server, pos, state);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CELL) == 0) {
            refresh(level, pos, state);
            level.scheduleTick(pos, this, Mth.clamp(untilChange(level.getGameTime(), state.getValue(FACING)), 1, LONGEST_WAIT));
        }
    }
}
