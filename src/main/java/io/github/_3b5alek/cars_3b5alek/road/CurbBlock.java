package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A raised strip, 4 pixels wide and high, that turns itself towards the road.
 * With base 0 it sits on the full block below. With base 1 to 3 the same block space also holds that many
 * quarters of sidewalk under the strip, so curbs can follow a slope.
 */
public class CurbBlock extends Block {
    /** The side the strip runs along, or the first of the two sides at a corner. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty CORNER = BooleanProperty.create("corner");
    public static final IntegerProperty BASE = IntegerProperty.create("base", 0, AsphaltLayerBlock.MAX_LAYERS);

    private static final int SIZE = 4;
    // Boxes as x0, z0, x1, z1 facing north. tools/make-resources.ps1 draws the models from the same numbers.
    private static final int[][] STRAIGHT = {{0, 0, 16, SIZE}};
    private static final int[][] CUT_CORNER = {
        {0, 0, 2, 4}, {2, 2, 4, 6}, {4, 4, 6, 8}, {6, 6, 8, 10}, {8, 8, 10, 12}, {10, 10, 12, 14}, {12, 12, 16, 16}};

    public CurbBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CORNER, false)
                .setValue(BASE, 0));
    }

    /** Turns towards the road if one is found, otherwise towards the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState existing = level.getBlockState(pos);
        int base = existing.is(ModBlocks.SIDEWALK_LAYER.get()) ? existing.getValue(SidewalkLayerBlock.LAYERS) : 0;
        BlockState state = this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(BASE, base);
        return base == 0 ? followBelow(state, level.getBlockState(pos.below())) : followBeside(state, level, pos);
    }

    /** On a full block, copy what the sidewalk underneath knows about the road. */
    private static BlockState followBelow(BlockState state, BlockState below) {
        if (!(below.getBlock() instanceof SidewalkBlock)) {
            return state.setValue(CORNER, false);
        }
        RoadSide road = below.getValue(RoadSide.PROPERTY);
        return road.facing() == null
                ? state.setValue(CORNER, false)
                : state.setValue(FACING, road.facing()).setValue(CORNER, road.isCorner());
    }

    /** On a slope the road is level with this block. Corners exist only on full-height sidewalk. */
    private static BlockState followBeside(BlockState state, BlockGetter level, BlockPos pos) {
        RoadSide road = RoadSide.around(level, pos);
        return road.facing() == null || road.isCorner() ? state : state.setValue(FACING, road.facing());
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(CORNER) ? 1 : 0][state.getValue(BASE)][quarterTurns(state.getValue(FACING))];
    }

    /**
     * A curb never hides the faces of the blocks around it: it is only a thin strip. (Without this, the plain box
     * of a corner curb made the game skip drawing the sidewalk's top under it, leaving a hole.)
     */
    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }

    /**
     * The outline and the box you aim at. A slanted corner made of upright boxes would show a staircase of lines,
     * so a corner shows one plain box around it instead; what you bump into stays the stepped shape above.
     */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape exact = getCollisionShape(state, level, pos, context);
        return state.getValue(CORNER) && !exact.isEmpty() ? Shapes.create(exact.bounds()) : exact;
    }

    private static final VoxelShape[][][] SHAPES = buildShapes();

    private static VoxelShape[][][] buildShapes() {
        VoxelShape[][][] shapes = new VoxelShape[2][AsphaltLayerBlock.MAX_LAYERS + 1][4];
        for (int corner = 0; corner < 2; corner++) {
            for (int base = 0; base <= AsphaltLayerBlock.MAX_LAYERS; base++) {
                int height = base * AsphaltLayerBlock.LAYER_PIXELS;
                for (int turns = 0; turns < 4; turns++) {
                    VoxelShape shape = base == 0 ? Shapes.empty() : Block.box(0, 0, 0, 16, height, 16);
                    for (int[] box : corner == 0 ? STRAIGHT : CUT_CORNER) {
                        int x0 = box[0];
                        int z0 = box[1];
                        int x1 = box[2];
                        int z1 = box[3];
                        for (int i = 0; i < turns; i++) { // a quarter turn clockwise
                            int[] turned = {16 - z1, x0, 16 - z0, x1};
                            x0 = turned[0];
                            z0 = turned[1];
                            x1 = turned[2];
                            z1 = turned[3];
                        }
                        shape = Shapes.or(shape, Block.box(x0, height, z0, x1, height + SIZE, z1));
                    }
                    shapes[corner][base][turns] = shape;
                }
            }
        }
        return shapes;
    }

    private static int quarterTurns(Direction facing) {
        return switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    /** A curb on its own needs a solid top face under it. One with a sidewalk base stands like a layer. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return state.getValue(BASE) > 0 || level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** Called when a neighbouring block changes: break without support, otherwise follow the road. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.getValue(BASE) == 0 && directionToNeighbour == Direction.DOWN) {
            return followBelow(state, neighbourState);
        }
        if (state.getValue(BASE) > 0 && directionToNeighbour.getAxis().isHorizontal()) {
            return followBeside(state, level, pos);
        }
        return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction facing = state.getValue(FACING);
        // Mirroring a corner swaps which of its two sides comes first.
        Direction first = state.getValue(CORNER) && mirror != Mirror.NONE ? facing.getClockWise() : facing;
        return state.setValue(FACING, mirror.mirror(first));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CORNER, BASE);
    }
}
