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

/**
 * Tells a racing driver's game how the lap stands, each time a gate is crossed; its clock runs on by itself.
 *
 * @param running milliseconds since the lap began
 * @param last the lap before this one, or 0
 * @param record the line's best lap, or 0
 */
@EventBusSubscriber(modid = CarsMod.MODID)
public record RacePayload(int running, int passed, int checkpoints, int last, int record) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RacePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "race"));

    public static final StreamCodec<ByteBuf, RacePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RacePayload::running, ByteBufCodecs.VAR_INT, RacePayload::passed,
            ByteBufCodecs.VAR_INT, RacePayload::checkpoints, ByteBufCodecs.VAR_INT, RacePayload::last,
            ByteBufCodecs.VAR_INT, RacePayload::record, RacePayload::new);

    @Override
    public CustomPacketPayload.Type<RacePayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        // The client's side of it is RaceHud.
        event.registrar("1").playToClient(TYPE, CODEC);
    }
}
