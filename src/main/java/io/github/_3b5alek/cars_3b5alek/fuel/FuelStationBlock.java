package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A filling pump two blocks tall (the lower half holds everything, the upper half is the canopy).
 * Right-click for its screen: fuel level, buckets and cans, and a button to fuel the nearest car.
 * Fuel cans can be poured into it by hand.
 */
public class FuelStationBlock extends MachineBlock {
    /** How full the tank is, in quarters: the screen shows it. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 4);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final double HOSE = 5;

    public FuelStationBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(LEVEL, 0).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LEVEL, HALF);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (!context.getLevel().getBlockState(above).canBeReplaced(context)
                || above.getY() >= context.getLevel().getMaxY()) {
            return null;
        }
        return super.getStateForPlacement(context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER).setValue(LEVEL, 0), 3);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;
        if (side.getAxis() == Direction.Axis.Y && lower == (side == Direction.UP)) {
            boolean partner = neighbour.is(this) && neighbour.getValue(HALF) != state.getValue(HALF);
            return partner ? state : Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new FuelStationBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.FUEL_STATION.get()) {
            return null;
        }
        return (world, pos, now, station) -> ((FuelStationBlockEntity) station).tick(world, pos);
    }

    /** Both halves answer for the lower one. */
    private static BlockPos lowerPos(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.is(ModItems.FUEL_NOZZLE.get())) {
            // Hang the nozzle back up.
            if (!level.isClientSide()) {
                player.setItemInHand(hand, ItemStack.EMPTY);
                level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.is(ModItems.FUEL_BUCKET.get()) && !stack.is(ModItems.FUEL_CAN.get())) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(lowerPos(state, pos)) instanceof FuelStationBlockEntity station) {
            if (stack.is(ModItems.FUEL_BUCKET.get())) {
                if (station.addMilli(1000) == 1000) {
                    player.setItemInHand(hand, player.hasInfiniteMaterials() ? stack : new ItemStack(Items.BUCKET));
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.1F);
                }
            } else {
                int moved = station.add(FuelCanItem.amount(stack));
                if (moved > 0 && !player.hasInfiniteMaterials()) {
                    player.setItemInHand(hand, FuelCanItem.after(stack, moved));
                }
                if (moved > 0) {
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.1F);
                }
            }
            tell(player, station);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(lowerPos(state, pos)) instanceof FuelStationBlockEntity station) {
            if (player.isSecondaryUseActive()) {
                // Sneak: take the nozzle off its hook, hose and all.
                if (player.getMainHandItem().isEmpty()) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, FuelNozzleItem.forStation(lowerPos(state, pos)));
                    level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 0.9F);
                    player.sendOverlayMessage(Component.translatable("station." + CarsMod.MODID + ".nozzle_taken"));
                }
            } else {
                player.openMenu(station);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Fills {@code car} from the station a nozzle came from. Returns how much went in. */
    public static int fuelFromNozzle(Level level, BlockPos station, Fueled car, Player player) {
        if (!(level.getBlockEntity(station) instanceof FuelStationBlockEntity tank)) {
            return 0;
        }
        int used = car.addFuel(tank.stored());
        tank.take(used);
        level.playSound(null, player.blockPosition(), used > 0 ? SoundEvents.BUCKET_EMPTY : SoundEvents.DISPENSER_FAIL,
                SoundSource.PLAYERS, 0.7F, 1.1F);
        player.sendOverlayMessage(used > 0 || tank.stored() > 0
                ? Component.translatable("station." + CarsMod.MODID + ".filled", car.getFuelPercent(), tank.minutes())
                : Component.translatable("station." + CarsMod.MODID + ".empty"));
        return used;
    }

    /** Fuels the nearest car; used by the screen's button. Returns the car's new percent, or -1 if none. */
    static int fuelNearest(Level level, BlockPos pos, FuelStationBlockEntity station) {
        Fueled car = nearest(level, Vec3.atCenterOf(pos));
        if (car == null) {
            return -1;
        }
        int used = car.addFuel(station.stored());
        station.take(used);
        if (used > 0) {
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.1F);
        }
        return car.getFuelPercent();
    }

    /** The closest vehicle the hose reaches. */
    static @Nullable Fueled nearest(Level level, Vec3 from) {
        Fueled best = null;
        double closest = HOSE;
        // Looks well past the hose, as a long vehicle's middle can be far from its side.
        for (Entity entity : level.getEntities((Entity) null, new AABB(from, from).inflate(HOSE + 6),
                found -> found instanceof Fueled vehicle && vehicle.usesFuel())) {
            double distance = ((Fueled) entity).distanceFromHose(from);
            if (distance <= closest) {
                closest = distance;
                best = (Fueled) entity;
            }
        }
        return best;
    }

    private static void tell(Player player, FuelStationBlockEntity station) {
        player.sendOverlayMessage(Component.translatable("station." + CarsMod.MODID + ".holds", station.minutes()));
    }
}
