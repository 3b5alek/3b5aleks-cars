package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The horn and indicator keys' message to the server: {@link #HORN}, or one of the car's
 * {@link CarEntity#LEFT}, {@link CarEntity#RIGHT}, {@link CarEntity#HAZARD} and {@link CarEntity#SIREN}. Only the driver's count.
 */
@EventBusSubscriber(modid = CarsMod.MODID)
public record CarControlPayload(int action) implements CustomPacketPayload {
    public static final int HORN = 0;

    public static final CustomPacketPayload.Type<CarControlPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_control"));

    public static final StreamCodec<ByteBuf, CarControlPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(CarControlPayload::new, CarControlPayload::action);

    @Override
    public CustomPacketPayload.Type<CarControlPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, CarControlPayload::handle);
    }

    private static void handle(CarControlPayload payload, IPayloadContext context) {
        if (!(context.player().getVehicle() instanceof CarEntity car) || car.getDriver() != context.player()
                || car.lockedFor(context.player())) {
            return;
        }
        switch (payload.action()) {
            case HORN -> car.honk();
            case CarEntity.LEFT, CarEntity.RIGHT, CarEntity.HAZARD, CarEntity.SIREN -> car.signal(payload.action());
            default -> {
            }
        }
    }
}
