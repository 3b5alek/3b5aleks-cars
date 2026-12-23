package io.github._3b5alek.cars_3b5alek.road;

import org.jspecify.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A street lamp: the base, the pole, and for the highway lamp an arm and a head out over the road (see
 * ColumnBlock). The head lights up at night, in rain, or when
 * the base gets a redstone signal. Shapes come from tools/make-street-blocks.py's drawings.
 */
public class StreetLampBlock extends ColumnBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** A: 7 blocks tall, the head 2 blocks out over the lane. */
    public static final Kind HIGHWAY = new Kind(
            new int[][] {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {0, 4}, {0, 5}, {0, 6}, {1, 6}, {2, 6}}, 8,
            new VoxelShape[] {
                    Shapes.or(north(4, 0, 4, 12, 3, 12), north(6, 0, 6, 10, 16, 10)),
                    north(6, 0, 6, 10, 16, 10), north(6, 0, 6, 10, 16, 10), north(6, 0, 6, 10, 16, 10),
                    north(6, 0, 6, 10, 16, 10), north(6, 0, 6, 10, 16, 10),
                    Shapes.or(north(5, 0, 5, 11, 14, 11), north(7, 7, 10, 9, 10, 16)),
                    north(7, 7, 0, 9, 10, 16),
                    Shapes.or(north(7, 7, 0, 9, 10, 1), north(4, 4, 0, 12, 10, 15))});

    /** C: 3.5 blocks, a lantern on a black post. */
    public static final Kind LANTERN = new Kind(
            new int[][] {{0, 0}, {0, 1}, {0, 2}, {0, 3}}, 2,
            new VoxelShape[] {
                    Shapes.or(north(4, 0, 4, 12, 4, 12), north(6, 0, 6, 10, 16, 10)),
                    north(6, 0, 6, 10, 16, 10),
                    Shapes.or(north(6, 0, 6, 10, 8, 10), north(4, 8, 4, 12, 16, 12)),
                    north(3, 0, 3, 13, 7, 13)});

    public StreetLampBlock(Properties properties, Kind kind) {
        super(properties, kind);
        this.registerDefaultState(this.defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    /**
     * For world generation, where nothing calls {@link #setPlacedBy} or {@link #onPlace}: builds the whole lamp if
     * every piece has room, and starts the head's light check. The arm reaches toward {@code facing}.
     */
    public boolean generate(LevelAccessor level, BlockPos base, Direction facing, RandomSource random) {
        for (int i = 0; i < kind().size(); i++) {
            BlockState there = level.getBlockState(cellPos(base, facing, i));
            if (!there.canBeReplaced() || !there.getFluidState().isEmpty()) {
                return false;
            }
        }
        placeWhole(level, base, facing, Block.UPDATE_CLIENTS);
        level.scheduleTick(cellPos(base, facing, kind().head()), this, 1 + random.nextInt(40));
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (state.getValue(CELL) == kind().head() && !old.is(this)) {
            level.scheduleTick(pos, this, 1 + level.getRandom().nextInt(40));
        }
    }

    /** A redstone change at the base switches the head at once. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            @Nullable Orientation orientation, boolean movedByPiston) {
        if (state.getValue(CELL) == 0 && level instanceof ServerLevel server) {
            BlockPos head = cellPos(pos, state.getValue(FACING), kind().head());
            BlockState headState = server.getBlockState(head);
            if (isPiece(headState, state, kind().head())) {
                switchHead(server, head, headState);
            }
        }
    }

    private void switchHead(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos base = basePos(pos, state);
        boolean lit = level.isDarkOutside() || level.isRainingAt(pos.above()) || level.hasNeighborSignal(base);
        if (lit != state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
        }
        glow(level, pos, lit);
    }

    /**
     * A tall lamp's head is too high to light the road much on its own (light fades a level a block), so it
     * keeps an invisible light just above the road under it, while lit. Lanterns are low enough not to need one.
     */
    private void glow(ServerLevel level, BlockPos head, boolean on) {
        int down = kind().cells()[kind().head()][1] - 2;
        if (down < 3) {
            return;
        }
        BlockPos at = head.below(down);
        BlockState there = level.getBlockState(at);
        if (on && there.isAir()) {
            level.setBlock(at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, GLOW), Block.UPDATE_ALL);
        } else if (!on && there.is(Blocks.LIGHT) && there.getValue(LightBlock.LEVEL) == GLOW) {
            level.removeBlock(at, false);
        }
    }

    /** The road light's level; also how a lamp tells its own light from one a player placed. */
    private static final int GLOW = 13;

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (state.getValue(CELL) == kind().head() && !level.getBlockState(pos).is(this)) {
            glow(level, pos, false);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    /** Checks the sky every few seconds; lamps check at different times so dusk is not one big update. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CELL) != kind().head()) {
            return;
        }
        switchHead(level, pos, state);
        level.scheduleTick(pos, this, 80 + random.nextInt(40));
    }
}
