package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Hooks up how the car looks and is seen. Client only: a dedicated server has no models. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class CarClient {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(CarsMod.MODID, "car"), "main");

    /** Blocks between the camera and the driver in third person. Vanilla's 4 is cramped for a car. */
    private static final float THIRD_PERSON_DISTANCE = 7.0F;

    private CarClient() {
    }

    /** F5 switches views as usual and first person stays the default; this only moves the camera back. */
    @SubscribeEvent
    static void cameraDistance(CalculateDetachedCameraDistanceEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof CarEntity) {
            event.setDistance(Math.max(event.getDistance(), THIRD_PERSON_DISTANCE));
        }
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
