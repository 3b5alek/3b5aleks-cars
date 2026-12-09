package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The lights key's message to the server. Only the driver of a car can switch its lights. */
@EventBusSubscriber(modid = CarsMod.MODID)
public record ToggleLightsPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ToggleLightsPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "toggle_lights"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleLightsPayload> CODEC =
            StreamCodec.unit(new ToggleLightsPayload());

    @Override
    public CustomPacketPayload.Type<ToggleLightsPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, ToggleLightsPayload::handle);
    }

    private static void handle(ToggleLightsPayload payload, IPayloadContext context) {
        if (context.player().getVehicle() instanceof CarEntity car && car.getFirstPassenger() == context.player()) {
            car.toggleLights();
        }
    }
}
