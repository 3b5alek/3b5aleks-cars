package io.github._3b5alek.cars_3b5alek.money;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The job board as this player sees it, sent when the dealer's screen opens and after each change.
 *
 * @param menu the open screen's number
 */
@EventBusSubscriber(modid = CarsMod.MODID)
public record DealerStatePayload(int menu, List<Row> rows) implements CustomPacketPayload {
    public enum State {
        /** Can be taken; is this player's job now; has been done today. */
        OPEN, MINE, DONE
    }

    public record Row(Job job, State state) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(Job.STREAM_CODEC, Row::job,
                ByteBufCodecs.idMapper(i -> State.values()[Math.floorMod(i, State.values().length)], State::ordinal),
                Row::state, Row::new);
    }

    public static final CustomPacketPayload.Type<DealerStatePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "dealer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DealerStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DealerStatePayload::menu,
            Row.CODEC.apply(ByteBufCodecs.list()), DealerStatePayload::rows, DealerStatePayload::new);

    @Override
    public CustomPacketPayload.Type<DealerStatePayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        // The client's side of it is DealerClient.
        event.registrar("1").playToClient(TYPE, CODEC);
    }
}
