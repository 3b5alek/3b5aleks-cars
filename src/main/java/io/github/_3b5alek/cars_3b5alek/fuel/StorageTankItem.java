package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A whole tank in one item: placing it builds the finished tank, {@code wide} blocks across and
 * {@code high} tall, with an inlet valve on its west wall and an outlet valve on its east wall.
 */
public class StorageTankItem extends Item {
    private final int wide;
    private final int high;

    public StorageTankItem(Properties properties, int wide, int high) {
        super(properties);
        this.wide = wide;
        this.high = high;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos at = new BlockPlaceContext(context).getClickedPos();
        int minX = at.getX() - (wide - 1) / 2;
        int minZ = at.getZ() - (wide - 1) / 2;
        int minY = at.getY();
        Player player = context.getPlayer();
        for (int x = 0; x < wide; x++) {
            for (int y = 0; y < high; y++) {
                for (int z = 0; z < wide; z++) {
                    BlockPos p = new BlockPos(minX + x, minY + y, minZ + z);
                    if (!level.isInWorldBounds(p) || !level.getBlockState(p).canBeReplaced()) {
                        if (player != null && !level.isClientSide()) {
                            player.sendOverlayMessage(Component.translatable("tank." + CarsMod.MODID + ".no_room",
                                    wide, wide, high));
                        }
                        return InteractionResult.FAIL;
                    }
                }
            }
        }
        if (!level.isClientSide()) {
            BlockState plain = ModBlocks.STORAGE_TANK.get().defaultBlockState();
            int mid = minZ + (wide - 1) / 2;
            for (int x = 0; x < wide; x++) {
                for (int y = 0; y < high; y++) {
                    for (int z = 0; z < wide; z++) {
                        BlockPos p = new BlockPos(minX + x, minY + y, minZ + z);
                        BlockState state = plain;
                        if (y == 0 && p.getZ() == mid && x == 0) {
                            state = valve(Direction.WEST, false);
                        } else if (y == 0 && p.getZ() == mid && x == wide - 1) {
                            state = valve(Direction.EAST, true);
                        }
                        level.setBlock(p, state, 3);
                    }
                }
            }
            level.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
            if (player == null || !player.hasInfiniteMaterials()) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static BlockState valve(Direction facing, boolean output) {
        return ModBlocks.TANK_VALVE.get().defaultBlockState().setValue(TankValveBlock.FACING, facing)
                .setValue(TankValveBlock.OUTPUT, output);
    }
}
