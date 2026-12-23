package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The crossing screen's message: "these settings, please". The server listens only to someone close by who may
 * build there, and TrafficPlan keeps the times in their range.
 */
@EventBusSubscriber(modid = CarsMod.MODID)
public record SetCrossingPayload(BlockPos light, TrafficPlan.Mode mode, int northSouth, int eastWest, TrafficPlan.Road hand)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SetCrossingPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "set_crossing"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetCrossingPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetCrossingPayload::light,
            ByteBufCodecs.idMapper(i -> TrafficPlan.Mode.values()[Math.floorMod(i, 4)], TrafficPlan.Mode::ordinal),
            SetCrossingPayload::mode,
            ByteBufCodecs.VAR_INT, SetCrossingPayload::northSouth,
            ByteBufCodecs.VAR_INT, SetCrossingPayload::eastWest,
            ByteBufCodecs.idMapper(i -> TrafficPlan.Road.values()[Math.floorMod(i, 3)], TrafficPlan.Road::ordinal),
            SetCrossingPayload::hand, SetCrossingPayload::new);

    @Override
    public CustomPacketPayload.Type<SetCrossingPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, SetCrossingPayload::handle);
    }

    private static void handle(SetCrossingPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            TrafficLightBlock.change(player, payload);
        }
    }
}
