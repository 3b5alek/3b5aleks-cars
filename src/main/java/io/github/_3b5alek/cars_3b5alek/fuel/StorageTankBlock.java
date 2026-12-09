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
            tell(player, tank, state);
        }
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
