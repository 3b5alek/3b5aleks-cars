package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers nothing: it is only there so the bench and its floor can be drawn from their voxel model. */
public class PaintShopBlockEntity extends BlockEntity {
    public PaintShopBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PAINT_SHOP.get(), pos, state);
    }
}
