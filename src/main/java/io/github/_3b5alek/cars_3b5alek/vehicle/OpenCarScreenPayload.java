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

/** The E key while riding a car asks the server to open the car's screen. */
@EventBusSubscriber(modid = CarsMod.MODID)
public record OpenCarScreenPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenCarScreenPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "open_car_screen"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenCarScreenPayload> CODEC =
            StreamCodec.unit(new OpenCarScreenPayload());

    @Override
    public CustomPacketPayload.Type<OpenCarScreenPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, OpenCarScreenPayload::handle);
    }

    private static void handle(OpenCarScreenPayload payload, IPayloadContext context) {
        if (context.player().getVehicle() instanceof CarEntity car && car.getDriver() == context.player()) {
            car.openScreen(context.player());
        }
    }
}
