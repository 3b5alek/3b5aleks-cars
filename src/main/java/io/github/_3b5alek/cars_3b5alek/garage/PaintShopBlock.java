package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** The blue spray bench. Using it opens the paint shop's screen for the car parked on its floor. */
public class PaintShopBlock extends BenchBlock {
    public PaintShopBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(SIDE) ? null : new PaintShopBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide()) {
            BlockPos main = mainHalf(pos, state);
            player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new PaintShopMenu(id, inventory, main,
                    ContainerLevelAccess.create(level, main)),
                    Component.translatable("block." + CarsMod.MODID + ".paint_shop")), main);
        }
        return InteractionResult.SUCCESS;
    }
}
