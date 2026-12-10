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

/** The hitch key's message to the server: the driver of a truck hitches the trailer behind it, or lets go. */
@EventBusSubscriber(modid = CarsMod.MODID)
public record HitchPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<HitchPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "hitch"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HitchPayload> CODEC = StreamCodec.unit(new HitchPayload());

    @Override
    public CustomPacketPayload.Type<HitchPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, HitchPayload::handle);
    }

    private static void handle(HitchPayload payload, IPayloadContext context) {
        if (context.player().getVehicle() instanceof CarEntity car && car.getDriver() == context.player()) {
            car.toggleHitch(context.player());
        }
    }
}
