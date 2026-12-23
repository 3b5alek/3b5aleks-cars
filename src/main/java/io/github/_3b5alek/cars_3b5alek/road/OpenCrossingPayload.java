package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** To a player who used a traffic light: show the crossing's screen. The plan itself is in the light already. */
@EventBusSubscriber(modid = CarsMod.MODID)
public record OpenCrossingPayload(BlockPos light) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenCrossingPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "open_crossing"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenCrossingPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenCrossingPayload::light, OpenCrossingPayload::new);

    @Override
    public CustomPacketPayload.Type<OpenCrossingPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        // The client's side of it is RoadClient.
        event.registrar("1").playToClient(TYPE, CODEC);
    }
}
