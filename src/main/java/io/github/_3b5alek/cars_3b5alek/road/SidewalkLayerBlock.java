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
 * Sidewalk 1, 2 or 3 quarters of a block high, for slopes. A fourth layer makes a full sidewalk, and a curb
 * placed on top moves into the same block space.
 */
public class SidewalkLayerBlock extends Block {
    public static final IntegerProperty LAYERS = AsphaltLayerBlock.LAYERS;

    private static final VoxelShape[] SHAPES = Block.boxes(AsphaltLayerBlock.MAX_LAYERS,
            layers -> Block.column(16.0, 0.0, layers * AsphaltLayerBlock.LAYER_PIXELS));

    public SidewalkLayerBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LAYERS, 1));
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
        boolean onTop = context.getClickedFace() == Direction.UP;
        if (context.getItemInHand().is(ModBlocks.CURB.get().asItem())) {
            return context.replacingClickedOnBlock() && onTop;
        }
        return context.getItemInHand().is(this.asItem()) && (!context.replacingClickedOnBlock() || onTop);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (!existing.is(this)) {
            return this.defaultBlockState();
        }
        int layers = existing.getValue(LAYERS);
        if (layers < AsphaltLayerBlock.MAX_LAYERS) {
            return existing.setValue(LAYERS, layers + 1);
        }
        return ModBlocks.SIDEWALK.get().getStateForPlacement(context);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS);
    }
}
