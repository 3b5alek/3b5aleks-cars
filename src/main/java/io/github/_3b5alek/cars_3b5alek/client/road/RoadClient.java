package io.github._3b5alek.cars_3b5alek.client.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent;
import net.minecraft.resources.Identifier;

/** The road signs' renderer, their icons and the Sign Maker's screen. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class RoadClient {
    private RoadClient() {
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.ROAD_SIGN.get(), RoadSignRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TRAFFIC_LIGHT.get(), TrafficLightRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.BARRIER.get(),
                io.github._3b5alek.cars_3b5alek.client.gate.BarrierRenderer::new);
    }

    @SubscribeEvent
    static void registerCrossing(net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent event) {
        event.register(io.github._3b5alek.cars_3b5alek.road.OpenCrossingPayload.TYPE, (payload, context) ->
                net.minecraft.client.Minecraft.getInstance().gui.setScreen(new CrossingScreen(payload.light())));
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SIGN_MAKER.get(), SignMakerScreen::new);
    }

    @SubscribeEvent
    static void registerIconProperty(RegisterSelectItemModelPropertyEvent event) {
        event.register(Identifier.fromNamespaceAndPath(CarsMod.MODID, "sign_shape"), SignIcon.Shape.TYPE);
    }

    @SubscribeEvent
    static void registerIconTint(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(Identifier.fromNamespaceAndPath(CarsMod.MODID, "sign_colour"), SignIcon.Colour.MAP_CODEC);
    }
}
