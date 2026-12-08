package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import java.util.List;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The red toolbox workbench, two blocks long. A car is assembled on the 3 by 5 floor on the side
 * it faces: use a part on the bench to put it in (or swap it for the one there), an empty hand to
 * see what is missing or to take the finished car out, and sneak with an empty hand to take the
 * last part back. Using a car item on an empty holder takes that car apart on it.
 */
public class GarageBenchBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The second half of the bench; only the other one remembers anything. */
    public static final BooleanProperty SIDE = BooleanProperty.create("side");

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public GarageBenchBlock(Properties properties) {
        super(properties);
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
        boolean car = stack.getItem() instanceof CarItem;
        if (!car && !(stack.getItem() instanceof CarPartItem)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        GarageBlockEntity garage = garage(level, pos, state);
        if (!level.isClientSide() && garage != null) {
            if (car) {
                takeApart(stack, level, pos, player, garage);
            } else {
                usePart(stack, ((CarPartItem) stack.getItem()).kind, level, pos, player, garage);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void takeApart(ItemStack stack, Level level, BlockPos pos, Player player,
            GarageBlockEntity garage) {
        if (!garage.assembly().isEmpty()) {
            player.sendOverlayMessage(text("holder_busy"));
            return;
        }
        garage.assembly().takeApart(CarItem.build(stack));
        stack.consume(1, player);
        finishChange(level, pos, garage);
        player.sendOverlayMessage(text("taken_apart"));
    }

    private static void usePart(ItemStack stack, CarPartKind kind, Level level, BlockPos pos, Player player,
            GarageBlockEntity garage) {
        Assembly assembly = garage.assembly();
        Assembly.Problem problem = assembly.check(kind);
        if (problem != Assembly.Problem.NONE) {
            player.sendOverlayMessage(text(problem.name().toLowerCase(java.util.Locale.ROOT)));
            return;
        }
        int needed = assembly.needed(kind);
        if (stack.getCount() < needed && !player.hasInfiniteMaterials()) {
            player.sendOverlayMessage(text("need_wheels", needed));
            return;
        }
        List<CarPartKind> out = assembly.put(kind);
        // One use puts one part in; a change of wheels replaces all of them at once.
        stack.consume(needed, player);
        out.forEach(part -> give(level, player, part));
        finishChange(level, pos, garage);
        tellState(player, assembly);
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

    private static void finishChange(Level level, BlockPos pos, GarageBlockEntity garage) {
        garage.changed();
        level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.3F, 1.6F);
    }

    private static void give(Level level, Player player, CarPartKind part) {
        ItemStack stack = new ItemStack(ModItems.part(part));
        if (!player.getInventory().add(stack)) {
            Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), stack);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        GarageBlockEntity garage = garage(level, pos, state);
        if (level.isClientSide() || garage == null) {
            return InteractionResult.SUCCESS;
        }
        Assembly assembly = garage.assembly();
        if (player.isSecondaryUseActive()) {
            CarPartKind part = assembly.removeLast();
            if (part != null) {
                give(level, player, part);
                garage.changed();
            }
        } else if (!assembly.isEmpty() && assembly.missing().isEmpty()) {
            release(level, garage, player);
        } else {
            tellState(player, assembly);
        }
        return InteractionResult.SUCCESS;
    }

    /** Takes the finished car off the holder and makes it real. */
    private static void release(Level level, GarageBlockEntity garage, Player player) {
        CarEntity car = ModEntities.CAR.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (car == null) {
            return;
        }
        car.setBuild(garage.assembly().build());
        Vec3 at = garage.carPosition();
        car.snapTo(at.x, at.y, at.z, garage.carYaw(), 0);
        if (!CarEntity.boxes(car.getBuild(), at, car.getYRot()).stream()
                .allMatch(box -> level.noCollision(car, box.deflate(1.0E-5)))) {
            player.sendOverlayMessage(text("no_room"));
            return;
        }
        level.addFreshEntity(car);
        garage.assembly().clear();
        garage.changed();
    }

    private static void tellState(Player player, Assembly assembly) {
        if (assembly.isEmpty()) {
            player.sendOverlayMessage(text("frame_first"));
        } else if (assembly.missing().isEmpty()) {
            player.sendOverlayMessage(text("ready"));
        } else {
            MutableComponent list = Component.empty();
            for (CarPartKind.Slot slot : assembly.missing()) {
                if (!list.getSiblings().isEmpty()) {
                    list.append(", ");
                }
                int needed = slot.count - assembly.count(slot);
                MutableComponent name = text("slot." + slot.id());
                list.append(slot.count > 1 ? Component.literal(needed + " ").append(name) : name);
            }
            player.sendOverlayMessage(text("needs", list));
        }
    }

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("garage." + CarsMod.MODID + "." + key, values);
    }
}
