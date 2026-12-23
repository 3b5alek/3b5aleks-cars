package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.RetiredVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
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
    /** Ticks without moving the mouse before the camera settles back behind the vehicle. */
    private static final int SETTLE_AFTER = 30;
    /** How far down the settled camera looks, in degrees. */
    private static final float SETTLED_PITCH = 12;
    /** With a trailer behind, the camera stands past its end and looks over it. */
    private static final float TOWING_DISTANCE = 16;
    private static final float TOWING_PITCH = 24;

    /** The view the player had before getting in, given back when they get out. */
    private static net.minecraft.client.@org.jspecify.annotations.Nullable CameraType before;
    private static float lastLook;
    private static int stillFor;

    private CarClient() {
    }

    /** The camera stands back by the vehicle's size: close behind a bike, further from a long car or a trailer. */
    @SubscribeEvent
    static void cameraDistance(CalculateDetachedCameraDistanceEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof CarEntity car) {
            float length = car.getBuild().body().length / 16.0F;
            event.setDistance(car.pulls() ? TOWING_DISTANCE : Math.clamp(2.2F + length, 4.0F, 10.0F));
        }
    }

    /**
     * Vehicles are driven in third person only. Getting in switches to the view from behind (the old view comes
     * back on getting out); F5 then swaps between behind and in front, never first person. When the mouse has
     * been left alone for a moment while moving, the camera eases back behind the vehicle.
     */
    @SubscribeEvent
    static void thirdPerson(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        boolean riding = player != null && player.getVehicle() instanceof CarEntity;
        if (!riding) {
            if (before != null) {
                game.options.setCameraType(before);
                before = null;
            }
            return;
        }
        CarEntity car = (CarEntity) player.getVehicle();
        tickIndicator(game, car);
        if (before == null) {
            before = game.options.getCameraType();
            game.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            lastLook = net.minecraft.util.Mth.wrapDegrees(player.getYRot() - car.getYRot());
            stillFor = 0;
        }
        if (game.options.getCameraType().isFirstPerson()) {
            game.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        }
        // The look relative to the vehicle: it changes only when the mouse moves, as the vehicle turns its riders.
        float look = net.minecraft.util.Mth.wrapDegrees(player.getYRot() - car.getYRot());
        stillFor = Math.abs(look - lastLook) > 0.3F ? 0 : stillFor + 1;
        boolean moving = car.getDeltaMovement().horizontalDistanceSqr() > 0.0025;
        if (stillFor > SETTLE_AFTER && moving && game.gui.screen() == null) {
            float eased = look * 0.88F;
            player.setYRot(car.getYRot() + eased);
            player.setYHeadRot(player.getYRot());
            float pitch = car.pulls() ? TOWING_PITCH : SETTLED_PITCH;
            player.setXRot(player.getXRot() + (pitch - player.getXRot()) * 0.1F);
            look = eased;
        }
        lastLook = look;
    }

    private static boolean blinkWasOn;

    /** The relay's click with every blink, a little lower as the lamp goes off. Only heard inside the car. */
    private static void tickIndicator(Minecraft game, CarEntity car) {
        boolean on = CarRenderer.blinkOn(car.level());
        if (on != blinkWasOn && (car.getSignals() & (CarEntity.LEFT | CarEntity.RIGHT | CarEntity.HAZARD)) != 0) {
            game.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    io.github._3b5alek.cars_3b5alek.registry.ModSounds.INDICATOR.get(), on ? 1.0F : 0.8F, 0.35F));
        }
        blinkWasOn = on;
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

    /** Starts the song of every car whose radio has been switched on, once for each time it is. */
    @SubscribeEvent
    static void radios(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.level.getGameTime() % 4 != 0) {
            return;
        }
        for (net.minecraft.world.entity.Entity entity : game.level.entitiesForRendering()) {
            if (!(entity instanceof CarEntity car) || car.heardSince == car.radioSince()) {
                continue;
            }
            car.heardSince = car.radioSince();
            net.minecraft.world.item.JukeboxSong song = car.song();
            if (car.radioSince() != 0 && song != null) {
                game.getSoundManager().play(new CarRadioSound(car, song));
                if (game.player != null && game.player.getVehicle() == car) {
                    game.gui.hud.setNowPlaying(song.description());
                }
            }
        }
    }

    /** Car items remember their picture's name, so those of retired vehicles need one under the old name. */
    @SubscribeEvent
    static void retiredPictures(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event) {
        var pictures = event.getBakingResult().itemStackModels();
        for (RetiredVehicle retired : RetiredVehicle.values()) {
            for (String set : new String[] {"", "_speed", "_offroad"}) {
                String old = "car_" + retired.id + set;
                var now = pictures.get(Identifier.fromNamespaceAndPath(CarsMod.MODID, RetiredVehicle.renamed(old)));
                if (now != null) {
                    pictures.put(Identifier.fromNamespaceAndPath(CarsMod.MODID, old), now);
                }
            }
        }
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CAR.get(), CarRenderer::new);
        event.registerEntityRenderer(ModEntities.TANK_TRAILER.get(), TankTrailerRenderer::new);
    }
}
