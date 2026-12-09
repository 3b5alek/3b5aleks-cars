package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fluid.PipeConnectable;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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

/** A small storage drum: fuel in from any side but the back, out of the back. */
public class FuelDrumBlock extends MachineBlock implements PipeConnectable {
    public FuelDrumBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelDrumBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.FUEL_DRUM.get()) {
            return null;
        }
        return (world, pos, now, drum) -> ((FuelDrumBlockEntity) drum).tick(world, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean full = stack.is(ModItems.FUEL_BUCKET.get());
        if (!full && !stack.is(Items.BUCKET)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelDrumBlockEntity drum) {
            if (full && drum.add(1000) == 1000) {
                player.setItemInHand(hand, player.hasInfiniteMaterials() ? stack : new ItemStack(Items.BUCKET));
            } else if (!full && drum.take(1000) == 1000) {
                stack.consume(1, player);
                give(player, new ItemStack(ModItems.FUEL_BUCKET.get()));
            }
            tell(player, drum);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelDrumBlockEntity drum) {
            tell(player, drum);
        }
        return InteractionResult.SUCCESS;
    }

    private static void tell(Player player, FuelDrumBlockEntity drum) {
        player.sendOverlayMessage(Component.translatable("tank." + CarsMod.MODID + ".holds",
                drum.amount() / 1000.0, FuelDrumBlockEntity.CAPACITY / 1000));
    }
}
