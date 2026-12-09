package io.github._3b5alek.cars_3b5alek.road;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A street lamp made of several blocks in a chain: the base, the pole, and for the highway lamp an
 * arm and a head out over the road. Placing the item builds the whole lamp; removing any piece
 * removes the rest (only the base drops the item). The head lights up at night, in rain, or when
 * the base gets a redstone signal. Shapes come from tools/make-street-blocks.py's drawings.
 */
public class StreetLampBlock extends Block {
    /** The way the arm reaches: the way the player looked while placing it (towards the road). */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Which piece of the chain this block is; 0 is the base. */
    public static final IntegerProperty CELL = IntegerProperty.create("cell", 0, 8);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** One lamp's pieces in chain order, as {blocks forward, blocks up}, and which one shines. */
    public record Kind(int[][] cells, int head, VoxelShape[] northShapes) {
        public int size() {
            return cells.length;
        }
    }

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

    /**
     * A box in the drawings' frame: x across, y up, f forward along the arm (0 to 16 in the block).
     * Forward is north here, so it is flipped into the game's z.
     */
    private static VoxelShape north(double x0, double y0, double f0, double x1, double y1, double f1) {
        return Block.box(x0, y0, 16 - f1, x1, y1, 16 - f0);
    }

    private final Kind kind;
    private final Map<Direction, VoxelShape>[] shapes;

    @SuppressWarnings("unchecked")
    public StreetLampBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        this.shapes = new Map[kind.size()];
        for (int i = 0; i < kind.size(); i++) {
            this.shapes[i] = Shapes.rotateHorizontal(kind.northShapes()[i]);
        }
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CELL, 0)
                .setValue(LIT, false));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[Math.min(state.getValue(CELL), kind.size() - 1)].get(state.getValue(FACING));
    }

    private BlockPos cellPos(BlockPos base, Direction facing, int cell) {
        int[] at = kind.cells()[cell];
        return base.relative(facing, at[0]).above(at[1]);
    }

    private BlockPos basePos(BlockPos pos, BlockState state) {
        int[] at = kind.cells()[Math.min(state.getValue(CELL), kind.size() - 1)];
        return pos.relative(state.getValue(FACING), -at[0]).below(at[1]);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos();
        for (int i = 1; i < kind.size(); i++) {
            BlockPos at = cellPos(base, facing, i);
            if (at.getY() > level.getMaxY() || !level.getBlockState(at).canBeReplaced(context)) {
                return null;
            }
        }
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        placeWhole(level, pos, state.getValue(FACING), Block.UPDATE_ALL);
    }

    /**
     * Puts every piece of the lamp in place, the base at {@code base}. Also for world generation and
     * tests: placing only the base block with a command leaves a stub that falls apart.
     */
    public void placeWhole(LevelAccessor level, BlockPos base, Direction facing, int flags) {
        BlockState state = this.defaultBlockState().setValue(FACING, facing);
        // Base last, so no piece sees a missing neighbour while the chain is being built.
        for (int i = kind.size() - 1; i >= 0; i--) {
            level.setBlock(cellPos(base, facing, i), state.setValue(CELL, i), flags);
        }
    }

    /**
     * For world generation, where nothing calls {@link #setPlacedBy} or {@link #onPlace}: builds the whole lamp if
     * every piece has room, and starts the head's light check. The arm reaches toward {@code facing}.
     */
    public boolean generate(LevelAccessor level, BlockPos base, Direction facing, RandomSource random) {
        for (int i = 0; i < kind.size(); i++) {
            BlockState there = level.getBlockState(cellPos(base, facing, i));
            if (!there.canBeReplaced() || !there.getFluidState().isEmpty()) {
                return false;
            }
        }
        placeWhole(level, base, facing, Block.UPDATE_CLIENTS);
        level.scheduleTick(cellPos(base, facing, kind.head()), this, 1 + random.nextInt(40));
        return true;
    }

    /** Whether {@code neighbour} is the piece {@code cell} of the same lamp. */
    private boolean isPiece(BlockState neighbour, BlockState state, int cell) {
        return neighbour.is(this) && neighbour.getValue(CELL) == cell
                && neighbour.getValue(FACING) == state.getValue(FACING);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        int cell = state.getValue(CELL);
        if (cell >= kind.size()) {
            return Blocks.AIR.defaultBlockState();
        }
        BlockPos base = basePos(pos, state);
        Direction facing = state.getValue(FACING);
        for (int other : new int[] {cell - 1, cell + 1}) {
            if (other >= 0 && other < kind.size() && cellPos(base, facing, other).equals(neighbourPos)
                    && !isPiece(neighbour, state, other)) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return state;
    }

    /** In creative, nothing drops however the lamp comes down. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.preventsBlockDrops()) {
            BlockPos base = basePos(pos, state);
            Direction facing = state.getValue(FACING);
            for (int i = 0; i < kind.size(); i++) {
                BlockPos at = cellPos(base, facing, i);
                if (!at.equals(pos) && isPiece(level.getBlockState(at), state, i)) {
                    level.setBlock(at, Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (state.getValue(CELL) == kind.head() && !old.is(this)) {
            level.scheduleTick(pos, this, 1 + level.getRandom().nextInt(40));
        }
    }

    /** A redstone change at the base switches the head at once. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            @Nullable Orientation orientation, boolean movedByPiston) {
        if (state.getValue(CELL) == 0 && level instanceof ServerLevel server) {
            BlockPos head = cellPos(pos, state.getValue(FACING), kind.head());
            BlockState headState = server.getBlockState(head);
            if (isPiece(headState, state, kind.head())) {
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
        int down = kind.cells()[kind.head()][1] - 2;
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
        if (state.getValue(CELL) == kind.head() && !level.getBlockState(pos).is(this)) {
            glow(level, pos, false);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    /** Checks the sky every few seconds; lamps check at different times so dusk is not one big update. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CELL) != kind.head()) {
            return;
        }
        switchHead(level, pos, state);
        level.scheduleTick(pos, this, 80 + random.nextInt(40));
    }
}
