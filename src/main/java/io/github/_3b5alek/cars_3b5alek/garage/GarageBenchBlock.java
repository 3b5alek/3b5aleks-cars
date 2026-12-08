package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The red toolbox workbench, two blocks long. Using it opens the garage screen, and the car in the
 * screen's slots stands on the 3 by 5 floor on the side the bench faces. Using a broken part on it
 * mends the part; using a car item on an empty holder takes that car apart on it.
 */
public class GarageBenchBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The second half of the bench; only the other one remembers anything. */
    public static final BooleanProperty SIDE = BooleanProperty.create("side");

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    /** The large garage's floor is 5 by 9 blocks, for buses and trucks; the other is 3 by 5. */
    public final boolean large;

    public GarageBenchBlock(Properties properties, boolean large) {
        super(properties);
        this.large = large;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIDE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIDE);
    }

    /** Where the other half is, from this one. */
    private static Direction toOtherHalf(BlockState state) {
        Direction along = state.getValue(FACING).getCounterClockWise();
        return state.getValue(SIDE) ? along.getOpposite() : along;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        BlockPos other = context.getClickedPos().relative(toOtherHalf(state));
        return context.getLevel().getBlockState(other).canBeReplaced(context) ? state : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        level.setBlock(pos.relative(toOtherHalf(state)), state.setValue(SIDE, true), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (directionToNeighbour == toOtherHalf(state)
                && !(neighbourState.is(this) && neighbourState.getValue(SIDE) != state.getValue(SIDE))) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    /** In creative, breaking the second half must not drop a spare bench from the first. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(SIDE)) {
            BlockPos main = pos.relative(toOtherHalf(state));
            if (level.getBlockState(main).is(this)) {
                level.setBlock(main, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Nothing is drawn from a block model; the bench and its floor are drawn by GarageRenderer. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(SIDE) ? null : new GarageBlockEntity(pos, state);
    }

    private static @Nullable GarageBlockEntity garage(Level level, BlockPos pos, BlockState state) {
        BlockPos main = state.getValue(SIDE) ? pos.relative(toOtherHalf(state)) : pos;
        return level.getBlockEntity(main) instanceof GarageBlockEntity found ? found : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof BrokenPartItem broken) {
            if (!level.isClientSide()) {
                repair(stack, broken.kind, level, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
        GarageBlockEntity garage = garage(level, pos, state);
        if (!level.isClientSide() && garage != null && stack.getItem() instanceof CarItem
                && !garage.takes(CarItem.build(stack).body())) {
            player.sendOverlayMessage(text("too_big"));
            return InteractionResult.SUCCESS;
        }
        // A whole car in the hand goes straight onto an empty holder, then the screen shows it.
        if (!level.isClientSide() && garage != null && stack.getItem() instanceof CarItem
                && garage.assembly().isEmpty()) {
            garage.hold(CarItem.build(stack), CarItem.extras(stack));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.3F, 1.6F);
        }
        return open(level, garage, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return open(level, garage(level, pos, state), player);
    }

    private static InteractionResult open(Level level, @Nullable GarageBlockEntity garage, Player player) {
        if (!level.isClientSide() && garage != null) {
            player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new GarageMenu(id, inventory, garage),
                    text("title")), garage.getBlockPos());
        }
        return InteractionResult.SUCCESS;
    }

    /** Mends one broken part in the player's hand, taking the material out of their inventory. */
    private static void repair(ItemStack stack, CarPartKind kind, Level level, BlockPos pos, Player player) {
        RepairCosts.Cost cost = RepairCosts.of(kind);
        if (cost == null) {
            player.sendOverlayMessage(text("cannot_repair"));
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            Inventory inventory = player.getInventory();
            if (inventory.countItem(cost.item()) < cost.count()) {
                player.sendOverlayMessage(text("repair_needs", cost.count(), new ItemStack(cost.item()).getHoverName()));
                return;
            }
            int left = cost.count();
            for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
                ItemStack there = inventory.getItem(slot);
                if (there.is(cost.item())) {
                    left -= there.split(Math.min(left, there.getCount())).getCount();
                }
            }
        }
        stack.consume(1, player);
        give(level, player, kind);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.4F, 1.4F);
        player.sendOverlayMessage(text("repaired"));
    }

    private static void give(Level level, Player player, CarPartKind part) {
        ItemStack stack = new ItemStack(ModItems.part(part));
        if (!player.getInventory().add(stack)) {
            Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), stack);
        }
    }

    /** Takes the finished car off the holder and makes it real. False if something is in the way. */
    static boolean release(Level level, GarageBlockEntity garage) {
        CarEntity car = ModEntities.CAR.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (car == null) {
            return false;
        }
        car.setBuild(garage.assembly().build());
        car.setExtras(garage.extras());
        Vec3 at = garage.carPosition();
        car.snapTo(at.x, at.y, at.z, garage.carYaw(), 0);
        if (!CarEntity.boxes(car.getBuild(), at, car.getYRot()).stream()
                .allMatch(box -> level.noCollision(car, box.deflate(1.0E-5)))) {
            return false;
        }
        level.addFreshEntity(car);
        garage.assembly().clear();
        garage.changed();
        return true;
    }

    /** The car standing on this bench's floor, if one is: its middle must be on the floor. */
    static @Nullable CarEntity carOnFloor(Level level, GarageBlockEntity garage) {
        Vec3 middle = garage.carPosition();
        boolean large = garage.large();
        double reach = large ? 5 : 3;
        for (CarEntity car : level.getEntitiesOfClass(CarEntity.class,
                new AABB(middle, middle).inflate(reach, 1.5, reach))) {
            // Turn the offset back so that z runs along the floor.
            Vec3 at = car.position().subtract(middle).yRot((float) Math.toRadians(garage.carYaw()));
            // Half the floor, and a little past its edge.
            if (!car.isRemoved() && Math.abs(at.x) <= (large ? 2.75 : 1.75) && Math.abs(at.z) <= (large ? 4.75 : 2.75)) {
                return car;
            }
        }
        return null;
    }

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("garage." + CarsMod.MODID + "." + key, values);
    }
}
