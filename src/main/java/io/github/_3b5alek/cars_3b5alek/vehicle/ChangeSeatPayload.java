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

/** The change-seat key's message: any rider moves to the next free seat. */
@EventBusSubscriber(modid = CarsMod.MODID)
public record ChangeSeatPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ChangeSeatPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "change_seat"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChangeSeatPayload> CODEC =
            StreamCodec.unit(new ChangeSeatPayload());

    @Override
    public CustomPacketPayload.Type<ChangeSeatPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, ChangeSeatPayload::handle);
    }

    private static void handle(ChangeSeatPayload payload, IPayloadContext context) {
        if (context.player().getVehicle() instanceof CarEntity car) {
            int seat = car.nextSeat(context.player());
            context.player().sendOverlayMessage(net.minecraft.network.chat.Component.translatable(seat < 0
                    ? "car." + CarsMod.MODID + ".no_free_seat" : seat == 0 ? "car." + CarsMod.MODID + ".seat_driver"
                    : "car." + CarsMod.MODID + ".seat_passenger", seat + 1));
        }
    }
}
