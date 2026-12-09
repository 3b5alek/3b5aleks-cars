package io.github._3b5alek.cars_3b5alek.client.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.client.craft.BoatyardScreen;
import io.github._3b5alek.cars_3b5alek.client.fuel.RefineryScreen;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;

@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class GarageClient {
    private GarageClient() {
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.GARAGE.get(), GarageRenderer::new);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.GARAGE.get(), GarageScreen::new);
        event.register(ModMenus.REFINERY.get(), RefineryScreen::new);
        event.register(ModMenus.BOATYARD.get(), BoatyardScreen::new);
    }

    @SubscribeEvent
    static void registerPictures(RegisterPictureInPictureRenderersEvent event) {
        event.register(CarPicture.class, CarPictureRenderer::new);
    }
}
