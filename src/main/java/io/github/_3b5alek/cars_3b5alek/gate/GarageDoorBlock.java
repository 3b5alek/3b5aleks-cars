package io.github._3b5alek.cars_3b5alek.gate;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * One block of a garage door. Blocks side by side in one plane are one door, up to 7 wide and 5 high, and
 * open together: the door shortens from the bottom until only a lip is left at the top.
 */
public class GarageDoorBlock extends Block implements EntityBlock {
    /** The way the door runs. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** How much of this block the door still covers from its top, in quarters. */
    public static final IntegerProperty COVER = IntegerProperty.create("cover", 0, 4);
    /** The top row has the windows. */
    public static final BooleanProperty TOP = BooleanProperty.create("top");

    public static final int WIDEST = 7;
    public static final int HIGHEST = 5;

    public GarageDoorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(COVER, 4)
                .setValue(TOP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, COVER, TOP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int cover = state.getValue(COVER);
        if (cover == 0) {
            return Shapes.empty();
        }
        int low = 16 - cover * 4;
        return state.getValue(AXIS) == Direction.Axis.X ? Block.box(0, low, 7, 16, 16, 9) : Block.box(7, low, 0, 9, 16, 16);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(COVER) == 0;
    }

    static boolean same(BlockState state, BlockState other) {
        return other.getBlock() == state.getBlock() && other.getValue(AXIS) == state.getValue(AXIS);
    }

    /** Every block of the door this one belongs to, itself included. A little more than fits means "too big". */
    static List<BlockPos> whole(LevelReader level, BlockPos from, BlockState state) {
        Direction side = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS));
        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(seen);
        List<BlockPos> door = new ArrayList<>();
        while (!next.isEmpty() && door.size() <= WIDEST * HIGHEST) {
            BlockPos at = next.poll();
            door.add(at);
            for (Direction way : new Direction[] {side, side.getOpposite(), Direction.UP, Direction.DOWN}) {
                BlockPos other = at.relative(way);
                if (!seen.contains(other) && level.hasChunkAt(other) && same(state, level.getBlockState(other))) {
                    seen.add(other);
                    next.add(other);
                }
            }
        }
        return door;
    }

    private static boolean fits(List<BlockPos> door) {
        var box = net.minecraft.world.level.levelgen.structure.BoundingBox.encapsulatingPositions(door).orElseThrow();
        return Math.max(box.getXSpan(), box.getZSpan()) <= WIDEST && box.getYSpan() <= HIGHEST;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        // Across the way the player looks, or on along a door that is already there.
        Direction.Axis axis = context.getHorizontalDirection().getClockWise().getAxis();
        BlockState clicked = level.getBlockState(pos.relative(context.getClickedFace().getOpposite()));
        if (clicked.is(this) && (context.getClickedFace().getAxis() == Direction.Axis.Y
                || context.getClickedFace().getAxis() == clicked.getValue(AXIS))) {
            axis = clicked.getValue(AXIS);
        }
        BlockState state = this.defaultBlockState().setValue(AXIS, axis);
        if (!fits(whole(level, pos, state))) {
            if (!level.isClientSide() && context.getPlayer() != null) {
                context.getPlayer().sendOverlayMessage(GateAccess.text("door_too_big", WIDEST, HIGHEST));
            }
            return null;
        }
        return state.setValue(TOP, !same(state, level.getBlockState(pos.above())));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return side == Direction.UP ? state.setValue(TOP, !same(state, neighbour)) : state;
    }

    /** A new block learns the keys of the door it joins. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (level.isClientSide()) {
            return;
        }
        List<BlockPos> door = whole(level, pos, state);
        GateAccess access = by instanceof Player player ? GateAccess.of(player) : GateAccess.NOBODY;
        for (BlockPos at : door) {
            if (!at.equals(pos) && level.getBlockEntity(at) instanceof GarageDoorBlockEntity other
                    && other.access().owner().isPresent()) {
                access = other.access();
                break;
            }
        }
        share(level, door, access);
    }

    /** Every block keeps the keys, so none of them can be lost by breaking one. */
    private static void share(Level level, List<BlockPos> door, GateAccess access) {
        for (BlockPos at : door) {
            if (level.getBlockEntity(at) instanceof GarageDoorBlockEntity block) {
                block.setAccess(access);
            }
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.CAR_KEY.get())) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GarageDoorBlockEntity door) {
            GateAccess after = door.access().pair(player, stack);
            if (after != door.access()) {
                share(level, whole(level, pos, state), after);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Tells how many keys open it; the owner forgets them all by sneaking. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GarageDoorBlockEntity door) {
            GateAccess access = door.access();
            if (player.isSecondaryUseActive() && access.isOwner(player)) {
                share(level, whole(level, pos, state), new GateAccess(access.owner(), List.of()));
                player.sendOverlayMessage(GateAccess.text("keys_forgotten"));
            } else {
                player.sendOverlayMessage(access.keys().isEmpty() ? GateAccess.text("door_no_keys")
                        : GateAccess.text("door_keys", access.keys().size()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GarageDoorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() || type != ModBlockEntities.GARAGE_DOOR.get() ? null
                : (world, pos, now, door) -> ((GarageDoorBlockEntity) door).tick(world, pos, now);
    }
}
