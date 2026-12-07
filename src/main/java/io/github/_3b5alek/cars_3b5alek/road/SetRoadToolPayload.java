package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The menu's message to the server: "set my Road Tool to this". The server only changes a Road Tool the
 * sender is holding, and the values are range-checked when read.
 */
@EventBusSubscriber(modid = CarsMod.MODID)
public record SetRoadToolPayload(RoadToolSettings settings) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SetRoadToolPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "set_road_tool"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetRoadToolPayload> CODEC = StreamCodec.composite(
            RoadToolSettings.STREAM_CODEC, SetRoadToolPayload::settings, SetRoadToolPayload::new);

    @Override
    public CustomPacketPayload.Type<SetRoadToolPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, SetRoadToolPayload::handle);
    }

    private static void handle(SetRoadToolPayload payload, IPayloadContext context) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = context.player().getItemInHand(hand);
            if (held.getItem() instanceof RoadToolItem) {
                held.set(ModDataComponents.ROAD_TOOL.get(), payload.settings());
                return;
            }
        }
    }
}
