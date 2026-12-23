package io.github._3b5alek.cars_3b5alek.road;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A flag post of a race track. Two of them make a gate to drive through: the start and finish line
 * (black and white flags) or a checkpoint (blue flags). Which posts belong together, and the best laps, are
 * kept by {@link RaceTracks}.
 */
public class RacePostBlock extends ColumnBlock {
    public static final BooleanProperty CHECKPOINT = BooleanProperty.create("checkpoint");

    public static final Kind POST = new Kind(new int[][] {{0, 0}, {0, 1}, {0, 2}}, -1, new VoxelShape[] {
            Shapes.or(north(4, 0, 4, 12, 3, 12), north(6, 0, 6, 10, 16, 10)), north(6, 0, 6, 10, 16, 10),
            north(6, 0, 6, 10, 13, 10)});

    public RacePostBlock(Properties properties) {
        super(properties, POST);
        this.registerDefaultState(this.defaultBlockState().setValue(CHECKPOINT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CHECKPOINT);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level instanceof ServerLevel server) {
            RaceTracks.get(server).addPost(server, pos, by instanceof Player player ? player : null);
        }
    }

    /** Changes the flags of the post standing at {@code base}, if it is still there. */
    void setFlag(ServerLevel level, BlockPos base, boolean checkpoint) {
        if (!level.isLoaded(base)) {
            return;
        }
        for (int cell = 0; cell < kind().size(); cell++) {
            BlockPos at = base.above(cell);
            BlockState there = level.getBlockState(at);
            if (there.is(this) && there.getValue(CELL) == cell) {
                level.setBlock(at, there.setValue(CHECKPOINT, checkpoint), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /** Shows the best laps; sneaking turns a line into a checkpoint or back. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            BlockPos base = basePos(pos, state);
            if (player.isSecondaryUseActive() && player.mayBuild()) {
                RaceTracks.get(server).change(server, base, player);
            } else {
                RaceTracks.get(server).tell(base, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (state.getValue(CELL) == 0 && !level.getBlockState(pos).is(this)) {
            RaceTracks.get(level).removePost(level, pos);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}
