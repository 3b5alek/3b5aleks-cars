package io.github._3b5alek.cars_3b5alek.client.money;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.money.DealerMenu;
import io.github._3b5alek.cars_3b5alek.money.DealerStatePayload;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** The dealer's screen, and what the server sends for it. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class DealerClient {
    private DealerClient() {
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.DEALER.get(), DealerScreen::new);
    }

    @SubscribeEvent
    static void registerHandler(RegisterClientPayloadHandlersEvent event) {
        event.register(DealerStatePayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof DealerMenu menu && menu.containerId == payload.menu()) {
                menu.showJobs(payload.rows());
            }
        });
    }
}
