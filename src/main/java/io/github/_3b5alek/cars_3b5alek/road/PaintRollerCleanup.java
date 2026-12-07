package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Clears unfinished paint strokes and Road Tool points that would otherwise stay in memory. */
@EventBusSubscriber(modid = CarsMod.MODID)
public final class PaintRollerCleanup {
    private PaintRollerCleanup() {
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PaintRollerItem.forget(event.getEntity().getUUID());
        RoadToolItem.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        PaintRollerItem.forgetAll();
        RoadToolItem.forgetAll();
    }
}
