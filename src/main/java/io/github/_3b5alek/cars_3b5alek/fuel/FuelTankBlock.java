package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A big tank: it takes fuel from pipes and passes it on to stations. Use it empty-handed to see how full it is. */
public class FuelTankBlock extends MachineBlock {
    public FuelTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelTankBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.FUEL_TANK.get()) {
            return null;
        }
        return (world, pos, now, tank) -> ((FuelTankBlockEntity) tank).tick(world, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelTankBlockEntity tank) {
            player.sendOverlayMessage(Component.translatable("tank." + CarsMod.MODID + ".holds", tank.minutes(),
                    tank.percent()));
        }
        return InteractionResult.SUCCESS;
    }
}
