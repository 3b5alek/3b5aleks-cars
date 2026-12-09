package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.client.Minecraft;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import io.github._3b5alek.cars_3b5alek.vehicle.OpenCarScreenPayload;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Hooks up how the car looks and is seen. Client only: a dedicated server has no models. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class CarClient {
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

    /** E opens the car's own screen for the driver; passengers get their usual inventory. */
    @SubscribeEvent
    static void carScreen(ScreenEvent.Opening event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof CarEntity car && car.getDriver() == player
                && (event.getNewScreen() instanceof InventoryScreen
                        || event.getNewScreen() instanceof CreativeModeInventoryScreen)) {
            event.setCanceled(true);
            ClientPacketDistributor.sendToServer(new OpenCarScreenPayload());
        }
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.CAR.get(), CarScreen::new);
    }

    /** Every car that comes into view gets its engine sound, which stays silent until someone is in it. */
    @SubscribeEvent
    static void engineSound(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof CarEntity car) {
            Minecraft.getInstance().getSoundManager().play(new CarEngineSound(car));
        }
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CAR.get(), CarRenderer::new);
    }
}
