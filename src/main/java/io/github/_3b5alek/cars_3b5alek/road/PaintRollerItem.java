package io.github._3b5alek.cars_3b5alek.road;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Right-click paints a line along the way you face; sneak + right-click removes it. */
public class PaintRollerItem extends Item {
    public PaintRollerItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AsphaltBlock)) {
            return InteractionResult.PASS;
        }

        boolean erase = context.isSecondaryUseActive();
        BlockState painted = erase
                ? state.setValue(RoadLine.PROPERTY, RoadLine.NONE)
                : state.setValue(RoadLine.PROPERTY, RoadLine.CENTRE_DASHED)
                        .setValue(AsphaltBlock.FACING, context.getHorizontalDirection());
        if (painted == state) {
            return InteractionResult.PASS;
        }

        // The server owns the world, so only it changes the block and wears the tool.
        if (!level.isClientSide()) {
            level.setBlock(pos, painted, Block.UPDATE_ALL);
            Player player = context.getPlayer();
            if (player != null && !erase) {
                context.getItemInHand().hurtAndBreak(1, player, context.getHand());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
