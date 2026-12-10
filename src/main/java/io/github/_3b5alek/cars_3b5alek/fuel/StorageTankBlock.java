package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * One block of a fuel tank. Like Create's tanks, blocks placed together merge into one tank when
 * they fill a box with a square floor (up to 5 wide, 16 tall); every block adds 8 buckets. Only
 * {@link TankValveBlock}s let pipes in or out.
 */
public class StorageTankBlock extends Block implements EntityBlock {
    public StorageTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StorageTankBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.STORAGE_TANK.get()) {
            return null;
        }
        return (world, pos, now, tank) -> ((StorageTankBlockEntity) tank).tick(world, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server && !old.is(this)) {
            StorageTankBlockEntity.refresh(server, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        StorageTankBlockEntity.refreshAround(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof StorageTankBlockEntity tank) {
            player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, who) -> new StorageTankMenu(id, inventory, tank, tank.screenData()),
                    Component.translatable("gui." + CarsMod.MODID + ".storage_tank")));
        }
        return InteractionResult.SUCCESS;
    }

    /** A fuel or oil bucket pours in; an empty bucket takes one out. */
    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        boolean empty = stack.is(net.minecraft.world.item.Items.BUCKET);
        boolean oil = stack.is(io.github._3b5alek.cars_3b5alek.registry.ModItems.OIL_BUCKET.get());
        boolean fuel = stack.is(io.github._3b5alek.cars_3b5alek.registry.ModItems.FUEL_BUCKET.get());
        if (!empty && !oil && !fuel) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof StorageTankBlockEntity tank)) {
            return InteractionResult.SUCCESS;
        }
        if (!tank.isComplete()) {
            tell(player, tank, state);
            return InteractionResult.SUCCESS;
        }
        if (empty) {
            net.minecraft.world.level.material.Fluid fluid = tank.takeBucket();
            if (fluid != null) {
                net.minecraft.world.item.ItemStack full = new net.minecraft.world.item.ItemStack(
                        fluid.isSame(io.github._3b5alek.cars_3b5alek.fluid.ModFluids.OIL.get())
                                ? io.github._3b5alek.cars_3b5alek.registry.ModItems.OIL_BUCKET.get()
                                : io.github._3b5alek.cars_3b5alek.registry.ModItems.FUEL_BUCKET.get());
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(stack, player, full));
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_FILL,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.0F);
            }
        } else if (tank.pourBucket(oil ? io.github._3b5alek.cars_3b5alek.fluid.ModFluids.OIL.get()
                : io.github._3b5alek.cars_3b5alek.fluid.ModFluids.FUEL.get())) {
            if (!player.hasInfiniteMaterials()) {
                player.setItemInHand(hand, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET));
            }
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        tell(player, tank, state);
        return InteractionResult.SUCCESS;
    }

    static void tell(Player player, StorageTankBlockEntity tank, BlockState state) {
        if (!tank.isComplete()) {
            player.sendOverlayMessage(Component.translatable("tank." + CarsMod.MODID + ".incomplete"));
        } else {
            player.sendOverlayMessage(Component.translatable("tank." + CarsMod.MODID + ".holds",
                    tank.groupAmount() / 1000, tank.groupCapacity() / 1000));
        }
    }
}
