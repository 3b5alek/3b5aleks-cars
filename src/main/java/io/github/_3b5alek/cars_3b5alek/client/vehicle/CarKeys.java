package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.mojang.blaze3d.platform.InputConstants;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.ChangeSeatPayload;
import io.github._3b5alek.cars_3b5alek.vehicle.CarControlPayload;
import io.github._3b5alek.cars_3b5alek.vehicle.ToggleLightsPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The keys the cars add: lights, changing seat, and hitching a trailer. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class CarKeys {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(CarsMod.MODID, "cars"));
    public static final KeyMapping LIGHTS =
            new KeyMapping("key." + CarsMod.MODID + ".lights", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, CATEGORY);

    public static final KeyMapping HITCH =
            new KeyMapping("key." + CarsMod.MODID + ".hitch", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, CATEGORY);
    public static final KeyMapping HORN =
            new KeyMapping("key." + CarsMod.MODID + ".horn", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY);
    public static final KeyMapping LEFT =
            new KeyMapping("key." + CarsMod.MODID + ".indicate_left", InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, CATEGORY);
    public static final KeyMapping RIGHT =
            new KeyMapping("key." + CarsMod.MODID + ".indicate_right", InputConstants.Type.KEYBOARD, InputConstants.KEY_X, CATEGORY);
    public static final KeyMapping HAZARD =
            new KeyMapping("key." + CarsMod.MODID + ".hazard", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, CATEGORY);
    public static final KeyMapping SIREN =
            new KeyMapping("key." + CarsMod.MODID + ".siren", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, CATEGORY);
    public static final KeyMapping SEAT =
            new KeyMapping("key." + CarsMod.MODID + ".seat", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CATEGORY);

    private CarKeys() {
    }

    @SubscribeEvent
    static void register(RegisterKeyMappingsEvent event) {
        event.register(LIGHTS);
        event.register(SEAT);
        event.register(HITCH);
        event.register(HORN);
        event.register(LEFT);
        event.register(RIGHT);
        event.register(HAZARD);
        event.register(SIREN);
    }

    private static void send(KeyMapping key, int action) {
        Minecraft minecraft = Minecraft.getInstance();
        while (key.consumeClick()) {
            if (minecraft.player != null && minecraft.player.getVehicle() instanceof CarEntity) {
                ClientPacketDistributor.sendToServer(new CarControlPayload(action));
            }
        }
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (LIGHTS.consumeClick()) {
            if (minecraft.player != null && minecraft.player.getVehicle() instanceof CarEntity) {
                ClientPacketDistributor.sendToServer(new ToggleLightsPayload());
            }
        }
        while (HITCH.consumeClick()) {
            if (minecraft.player != null && minecraft.player.getVehicle() instanceof CarEntity) {
                ClientPacketDistributor.sendToServer(new io.github._3b5alek.cars_3b5alek.vehicle.HitchPayload());
            }
        }
        send(HORN, CarControlPayload.HORN);
        send(LEFT, CarEntity.LEFT);
        send(RIGHT, CarEntity.RIGHT);
        send(HAZARD, CarEntity.HAZARD);
        send(SIREN, CarEntity.SIREN);
        while (SEAT.consumeClick()) {
            if (minecraft.player != null && minecraft.player.getVehicle() instanceof CarEntity) {
                ClientPacketDistributor.sendToServer(new ChangeSeatPayload());
            }
        }
    }
}
