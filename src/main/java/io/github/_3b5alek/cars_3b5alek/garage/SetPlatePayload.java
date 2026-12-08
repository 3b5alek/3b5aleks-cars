package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The garage screen's message to the server: "put this on the number plate". The server only
 * listens to someone who has that bench's screen open, and cleans the text itself.
 */
@EventBusSubscriber(modid = CarsMod.MODID)
public record SetPlatePayload(String plate) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SetPlatePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "set_plate"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetPlatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(CarExtras.PLATE_LENGTH * 4), SetPlatePayload::plate, SetPlatePayload::new);

    @Override
    public CustomPacketPayload.Type<SetPlatePayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, SetPlatePayload::handle);
    }

    private static void handle(SetPlatePayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof GarageMenu menu) {
            menu.setPlate(context.player(), payload.plate());
        }
    }
}
