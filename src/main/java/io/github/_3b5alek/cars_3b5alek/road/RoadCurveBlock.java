package io.github._3b5alek.cars_3b5alek.road;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Road surface on a curve. The block itself is plain asphalt or sidewalk; its block entity remembers the
 * slices of lines, boundaries and curbs that cross it, and the client draws them on top.
 */
public class RoadCurveBlock extends Block implements EntityBlock {
    /** Height in quarter blocks; 4 is a full block. */
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, 4);

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (int layers = 1; layers <= 4; layers++) {
            SHAPES[layers - 1] = Block.column(16.0, 0.0, layers * 4);
        }
    }

    private final boolean sidewalk;

    public RoadCurveBlock(Properties properties, boolean sidewalk) {
        super(properties);
        this.sidewalk = sidewalk;
        registerDefaultState(this.stateDefinition.any().setValue(LAYERS, 4));
    }

    public boolean isSidewalk() {
        return this.sidewalk;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LAYERS) - 1];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RoadCurveBlockEntity(pos, state);
    }
}
