package io.github._3b5alek.cars_3b5alek.client;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.road.RoadToolItem;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Opens the Road Tool menu on sneak + right-click in the air. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class RoadToolClient {
    private RoadToolClient() {
    }

    @SubscribeEvent
    static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide() && event.getItemStack().getItem() instanceof RoadToolItem
                && event.getEntity().isShiftKeyDown() && event.getEntity().hasInfiniteMaterials()) {
            Minecraft.getInstance().gui.setScreen(new RoadToolScreen(RoadToolItem.settings(event.getItemStack())));
        }
    }
}
