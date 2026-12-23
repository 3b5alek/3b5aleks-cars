package io.github._3b5alek.cars_3b5alek.money;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.TwoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The car dealer's desk: a model car on one half, a screen on the other. Its front faces whoever placed it. */
public class DealerDeskBlock extends TwoBlock {
    public DealerDeskBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected Direction facingFor(Direction looking) {
        return looking.getOpposite();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            BlockPos main = mainHalf(pos, state);
            PriceList.Goods goods = PriceList.current().goods();
            server.openMenu(new SimpleMenuProvider((id, inventory, who) -> new DealerMenu(id, inventory, goods,
                    ContainerLevelAccess.create(level, main)),
                    Component.translatable("block." + CarsMod.MODID + ".dealer_desk")),
                    buf -> PriceList.Goods.STREAM_CODEC.encode(buf, goods));
            if (server.containerMenu instanceof DealerMenu menu) {
                menu.sendJobs(server);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
