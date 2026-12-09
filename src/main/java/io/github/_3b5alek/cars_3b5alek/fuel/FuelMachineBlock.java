package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * The one machine: set it on or beside an oil deposit and it pumps and refines in one go. Fuel
 * goes down pipes to tanks and stations; an empty can fills straight from it, and bamboo
 * turns into fuel by hand.
 */
public class FuelMachineBlock extends MachineBlock {
    public FuelMachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelMachineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.FUEL_MACHINE.get()) {
            return null;
        }
        return (world, pos, now, machine) -> ((FuelMachineBlockEntity) machine).tick(world, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean can = stack.is(ModItems.EMPTY_CAN.get());
        if (!can && !stack.is(Items.BAMBOO)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelMachineBlockEntity machine) {
            int moved;
            if (can) {
                moved = machine.take(FuelStatsLoader.current().canSize());
                if (moved > 0) {
                    stack.consume(1, player);
                    give(player, FuelCanItem.filled(moved));
                }
            } else {
                // The whole hand of bamboo that fits.
                int each = FuelStatsLoader.current().bambooYield();
                int bamboo = Math.min(stack.getCount(), machine.room() / each);
                moved = machine.add(bamboo * each);
                stack.consume(bamboo, player);
            }
            if (moved > 0) {
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.7F, 1.0F);
            }
            tell(player, machine);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelMachineBlockEntity machine) {
            tell(player, machine);
        }
        return InteractionResult.SUCCESS;
    }

    private static void tell(Player player, FuelMachineBlockEntity machine) {
        String key = machine.hasOil() ? "machine." + CarsMod.MODID + ".holds" : "machine." + CarsMod.MODID + ".no_oil";
        player.sendOverlayMessage(Component.translatable(key, machine.minutes()));
    }
}
