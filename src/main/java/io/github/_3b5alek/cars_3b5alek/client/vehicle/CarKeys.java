package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.mojang.blaze3d.platform.InputConstants;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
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

/** The keys the cars add: for now one, the lights. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class CarKeys {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(CarsMod.MODID, "cars"));
    public static final KeyMapping LIGHTS =
            new KeyMapping("key." + CarsMod.MODID + ".lights", InputConstants.Type.KEYBOARD, InputConstants.KEY_L, CATEGORY);

    private CarKeys() {
    }

    @SubscribeEvent
    static void register(RegisterKeyMappingsEvent event) {
        event.register(LIGHTS);
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (LIGHTS.consumeClick()) {
            if (minecraft.player != null && minecraft.player.getVehicle() instanceof CarEntity) {
                ClientPacketDistributor.sendToServer(new ToggleLightsPayload());
            }
        }
    }
}
