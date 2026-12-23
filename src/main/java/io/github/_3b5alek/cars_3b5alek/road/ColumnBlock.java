package io.github._3b5alek.cars_3b5alek.road;

import java.util.Map;
import org.jspecify.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Something tall made of several blocks in a chain, such as a lamp: a base, a pole and perhaps an arm out
 * over the road. Placing the item builds all of it; removing any piece removes the rest (only the base
 * drops the item). Shapes come from the drawings in tools/make-street-blocks.py.
 */
public abstract class ColumnBlock extends Block {
    /** The way the arm reaches: the way the player looked while placing it (towards the road). */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Which piece of the chain this block is; 0 is the base. */
    public static final IntegerProperty CELL = IntegerProperty.create("cell", 0, 9);

    /** One column's pieces in chain order, as {blocks forward, blocks up}, and which one shines (-1 for none). */
    public record Kind(int[][] cells, int head, VoxelShape[] northShapes) {
        public int size() {
            return cells.length;
        }
    }

    /**
     * A box in the drawings' frame: x across, y up, f forward along the arm (0 to 16 in the block).
     * Forward is north here, so it is flipped into the game's z.
     */
    protected static VoxelShape north(double x0, double y0, double f0, double x1, double y1, double f1) {
        return Block.box(x0, y0, 16 - f1, x1, y1, 16 - f0);
    }

    private final Kind kind;
    private final Map<Direction, VoxelShape>[] shapes;

    @SuppressWarnings("unchecked")
    protected ColumnBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        this.shapes = new Map[kind.size()];
        for (int i = 0; i < kind.size(); i++) {
            this.shapes[i] = Shapes.rotateHorizontal(kind.northShapes()[i]);
        }
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CELL, 0));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[Math.min(state.getValue(CELL), kind.size() - 1)].get(state.getValue(FACING));
    }

    protected BlockPos cellPos(BlockPos base, Direction facing, int cell) {
        int[] at = kind.cells()[cell];
        return base.relative(facing, at[0]).above(at[1]);
    }

    protected BlockPos basePos(BlockPos pos, BlockState state) {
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
     * Puts every piece of it in place, the base at {@code base}. Also for world generation and
     * tests: placing only the base block with a command leaves a stub that falls apart.
     */
    public void placeWhole(LevelAccessor level, BlockPos base, Direction facing, int flags) {
        BlockState state = this.defaultBlockState().setValue(FACING, facing);
        // Base last, so no piece sees a missing neighbour while the chain is being built.
        for (int i = kind.size() - 1; i >= 0; i--) {
            level.setBlock(cellPos(base, facing, i), state.setValue(CELL, i), flags);
        }
    }

    /** Whether {@code neighbour} is the piece {@code cell} of the same column. */
    protected boolean isPiece(BlockState neighbour, BlockState state, int cell) {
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

    /** In creative, nothing drops however it comes down. */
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
}
