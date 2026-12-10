package io.github._3b5alek.cars_3b5alek.road;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A road sign. On the ground it stands on a pole two blocks tall (the lower block keeps the design,
 * the upper is the top of the pole the face hangs on); against a wall it is one flat block. The face
 * is drawn by RoadSignRenderer and may be wider than the block. Sneak-use with an empty hand to
 * change the design.
 */
public class RoadSignBlock extends Block implements EntityBlock {
    public enum Part implements StringRepresentable {
        LOWER, UPPER, WALL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    private static final VoxelShape POLE = Block.column(2, 0, 16);
    /** In-block boxes against the wall, by the way the face looks (the wall is behind it). */
    private static final Map<Direction, VoxelShape> WALL = Map.of(
            Direction.NORTH, Block.box(1, 1, 14, 15, 15, 16),
            Direction.SOUTH, Block.box(1, 1, 0, 15, 15, 2),
            Direction.WEST, Block.box(14, 1, 1, 16, 15, 15),
            Direction.EAST, Block.box(0, 1, 1, 2, 15, 15));
    /** How far in front of the pole RoadSignRenderer draws a standing face, in blocks. */
    private static final double FACE_OFFSET = 2.4 / 16;
    private static final Map<String, VoxelShape> OUTLINES = new java.util.concurrent.ConcurrentHashMap<>();

    public RoadSignBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ROTATION, 0).setValue(PART, Part.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION, PART);
    }

    /** The way a wall sign's face looks. */
    public static Direction wallFacing(BlockState state) {
        return RotationSegment.convertToDirection(state.getValue(ROTATION)).orElse(Direction.SOUTH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Part part = state.getValue(PART);
        if (part == Part.LOWER) {
            return POLE;
        }
        BlockPos holder = part == Part.UPPER ? pos.below() : pos;
        SignDesign.Shape shape = level.getBlockEntity(holder) instanceof RoadSignBlockEntity sign
                ? sign.design().shape() : SignDesign.Shape.CIRCLE;
        int rotation = state.getValue(ROTATION);
        return OUTLINES.computeIfAbsent(part + "/" + shape + "/" + rotation, key -> outline(part, shape, rotation));
    }

    /**
     * The box you aim at: around the face where RoadSignRenderer draws it, which may be wider than the block,
     * and for a standing sign also the top of the pole.
     */
    private static VoxelShape outline(Part part, SignDesign.Shape shape, int rotation) {
        double width = shape.width;
        double height = shape.height;
        if (part == Part.WALL) {
            Direction facing = RotationSegment.convertToDirection(rotation).orElse(Direction.SOUTH);
            Direction along = facing.getClockWise();
            double y0 = 0.5 - height / 2;
            double a0 = 0.5 - width / 2;
            double a1 = 0.5 + width / 2;
            double back = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : 14 / 16.0;
            double depth = back + 2 / 16.0;
            AABB box = along.getAxis() == Direction.Axis.X
                    ? new AABB(a0, y0, back, a1, y0 + height, depth)
                    : new AABB(back, y0, a0, depth, y0 + height, a1);
            return Shapes.create(box);
        }
        // Standing: the renderer turns by -angle round the block's middle, then draws the face from -w/2 to +w/2
        // at FACE_OFFSET in front, from the bottom of this upper block up.
        double angle = Math.toRadians(-RotationSegment.convertToDegrees(rotation));
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double minX = 1;
        double minZ = 1;
        double maxX = 0;
        double maxZ = 0;
        for (double x : new double[] {-width / 2, width / 2}) {
            for (double z : new double[] {FACE_OFFSET - 0.03, FACE_OFFSET + 0.05}) {
                double turnedX = 0.5 + x * cos + z * sin;
                double turnedZ = 0.5 - x * sin + z * cos;
                minX = Math.min(minX, turnedX);
                maxX = Math.max(maxX, turnedX);
                minZ = Math.min(minZ, turnedZ);
                maxZ = Math.max(maxZ, turnedZ);
            }
        }
        return Shapes.or(POLE, Shapes.create(new AABB(minX, 0, minZ, maxX, height, maxZ)));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return state.getValue(PART) == Part.WALL ? WALL.get(wallFacing(state)) : POLE;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face.getAxis().isHorizontal()) {
            return this.defaultBlockState().setValue(PART, Part.WALL)
                    .setValue(ROTATION, RotationSegment.convertToSegment(face));
        }
        BlockPos above = context.getClickedPos().above();
        if (above.getY() > context.getLevel().getMaxY()
                || !context.getLevel().getBlockState(above).canBeReplaced(context)) {
            return null;
        }
        // Turned to face the player who put it up, in sixteen steps.
        return this.defaultBlockState().setValue(ROTATION,
                RotationSegment.convertToSegment(context.getRotation() + 180.0F));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (state.getValue(PART) == Part.LOWER) {
            level.setBlock(pos.above(), state.setValue(PART, Part.UPPER), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        Part part = state.getValue(PART);
        if (part != Part.WALL && side.getAxis() == Direction.Axis.Y && (part == Part.LOWER) == (side == Direction.UP)) {
            boolean partner = neighbour.is(this) && neighbour.getValue(PART) == (part == Part.LOWER ? Part.UPPER : Part.LOWER);
            return partner ? state : Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    /** In creative, breaking the top must not make the bottom drop the sign. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PART) == Part.UPPER) {
            BlockPos below = pos.below();
            if (level.getBlockState(below).is(this)) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** The block that keeps the design: the lower one of a standing sign. */
    public static BlockPos holder(BlockState state, BlockPos pos) {
        return state.getValue(PART) == Part.UPPER ? pos.below() : pos;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == Part.UPPER ? null : new RoadSignBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos at = holder(state, pos);
        if (!(level.getBlockEntity(at) instanceof RoadSignBlockEntity sign) || !(player instanceof ServerPlayer server)) {
            return InteractionResult.PASS;
        }
        if (!level.mayInteract(player, at)) {
            player.sendOverlayMessage(Component.translatable("sign." + CarsMod.MODID + ".protected"));
            return InteractionResult.FAIL;
        }
        SignDesign design = sign.design();
        server.openMenu(new SimpleMenuProvider((id, inventory, who) -> SignMakerMenu.editor(id, inventory, at, design),
                        Component.translatable("sign." + CarsMod.MODID + ".edit")),
                buf -> SignMakerMenu.writeOpening(buf, at, design));
        return InteractionResult.SUCCESS;
    }
}
