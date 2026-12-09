package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The Sign Maker screen's message: "make (or save) this design". Only someone with that screen open
 * is listened to, and the design is cleaned again on arrival.
 */
@EventBusSubscriber(modid = CarsMod.MODID)
public record SignDesignPayload(SignDesign design) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SignDesignPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "sign_design"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SignDesignPayload> CODEC = StreamCodec.composite(
            SignDesign.STREAM_CODEC, SignDesignPayload::design, SignDesignPayload::new);

    @Override
    public CustomPacketPayload.Type<SignDesignPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, SignDesignPayload::handle);
    }

    private static void handle(SignDesignPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof SignMakerMenu menu) {
            menu.apply(player, payload.design());
        }
    }
}
