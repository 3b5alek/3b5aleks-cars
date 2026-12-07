package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Hooks up how the car looks. Client only: a dedicated server has no models. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class CarClient {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(CarsMod.MODID, "car"), "main");

    private CarClient() {
    }

    @SubscribeEvent
    static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, CarModel::createBodyLayer);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CAR.get(), CarRenderer::new);
    }
}
