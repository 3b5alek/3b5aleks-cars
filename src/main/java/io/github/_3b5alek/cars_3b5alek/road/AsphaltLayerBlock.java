package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Asphalt that is 1, 2 or 3 quarters of a block high. A fourth layer turns it into full asphalt.
 * The collision height equals the visible height, so nothing sinks into the road.
 */
public class AsphaltLayerBlock extends AsphaltBlock {
    public static final int MAX_LAYERS = 3;
    /** Height of one layer in pixels. Vehicle step-up and highway grading will depend on this. */
    public static final int LAYER_PIXELS = 4;
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, MAX_LAYERS);

    private static final VoxelShape[] SHAPES =
            Block.boxes(MAX_LAYERS, layers -> Block.column(16.0, 0.0, layers * LAYER_PIXELS));

    public AsphaltLayerBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(LAYERS, 1));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LAYERS)];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(this.asItem())) {
            return false;
        }
        return !context.replacingClickedOnBlock() || context.getClickedFace() == Direction.UP;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (!existing.is(this)) {
            return this.defaultBlockState();
        }
        int layers = existing.getValue(LAYERS);
        if (layers < MAX_LAYERS) {
            return existing.setValue(LAYERS, layers + 1);
        }
        return ModBlocks.ASPHALT.get().defaultBlockState()
                .setValue(RoadLine.PROPERTY, existing.getValue(RoadLine.PROPERTY))
                .setValue(RoadShape.PROPERTY, existing.getValue(RoadShape.PROPERTY))
                .setValue(FACING, existing.getValue(FACING));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LAYERS);
    }
}
