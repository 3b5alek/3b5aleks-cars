package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fluid.PipeConnectable;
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

/** Stands over an oil or lava pool and draws it up through a tube; pipes carry it away. */
public class FluidPumpBlock extends MachineBlock implements PipeConnectable {
    public FluidPumpBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPumpBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.FLUID_PUMP.get()) {
            return null;
        }
        return (world, pos, now, pump) -> ((FluidPumpBlockEntity) pump).tick(world, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FluidPumpBlockEntity pump) {
            player.sendOverlayMessage(Component.translatable(
                    pump.hasSource() ? "pump." + CarsMod.MODID + ".working" : "pump." + CarsMod.MODID + ".dry",
                    pump.amount() / 1000.0));
        }
        return InteractionResult.SUCCESS;
    }
}
