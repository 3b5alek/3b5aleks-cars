package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A filling pump with a tank under it. Use fuel cans on it to fill it, and an empty hand to fill
 * the nearest car; an empty can takes fuel back out.
 */
public class FuelStationBlock extends MachineBlock {
    private static final double HOSE = 5;

    public FuelStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelStationBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean full = stack.is(ModItems.FUEL_CAN.get());
        if (!full && !stack.is(ModItems.EMPTY_CAN.get())) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelStationBlockEntity station) {
            int moved = 0;
            if (full) {
                moved = station.add(FuelCanItem.amount(stack));
                if (moved > 0 && !player.hasInfiniteMaterials()) {
                    player.setItemInHand(hand, FuelCanItem.after(stack, moved));
                }
            } else if (station.stored() > 0) {
                moved = station.take(FuelStatsLoader.current().canSize());
                stack.consume(1, player);
                give(player, FuelCanItem.filled(moved));
            }
            if (moved > 0) {
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.1F);
            }
            tell(player, station);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelStationBlockEntity station) {
            CarEntity car = nearest(level, Vec3.atCenterOf(pos));
            if (car == null) {
                tell(player, station);
            } else {
                int used = car.addFuel(station.stored());
                station.take(used);
                if (used > 0) {
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.1F);
                }
                player.sendOverlayMessage(Component.translatable("station." + CarsMod.MODID + ".filled",
                        car.getFuelPercent(), station.minutes()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** The closest car whose middle the hose reaches. */
    private static @Nullable CarEntity nearest(Level level, Vec3 from) {
        CarEntity best = null;
        for (CarEntity car : level.getEntitiesOfClass(CarEntity.class, new AABB(from, from).inflate(HOSE))) {
            if (car.position().distanceTo(from) <= HOSE
                    && (best == null || car.distanceToSqr(from) < best.distanceToSqr(from))) {
                best = car;
            }
        }
        return best;
    }

    private static void tell(Player player, FuelStationBlockEntity station) {
        player.sendOverlayMessage(Component.translatable("station." + CarsMod.MODID + ".holds", station.minutes()));
    }
}
