package io.github._3b5alek.cars_3b5alek.road;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The points chosen with a Road Tool, saved on the tool so the client can draw the preview from them.
 * Directions are those of {@link RoadDirection}.
 */
public record RoadSelection(GlobalPos start, int startDirection, Optional<GlobalPos> end, int endDirection) {
    public static final Codec<RoadSelection> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("start").forGetter(RoadSelection::start),
            Codec.INT.fieldOf("start_direction").forGetter(RoadSelection::startDirection),
            GlobalPos.CODEC.optionalFieldOf("end").forGetter(RoadSelection::end),
            Codec.INT.fieldOf("end_direction").forGetter(RoadSelection::endDirection))
            .apply(instance, RoadSelection::new));

    public static final StreamCodec<ByteBuf, RoadSelection> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, RoadSelection::start,
            ByteBufCodecs.VAR_INT, RoadSelection::startDirection,
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC), RoadSelection::end,
            ByteBufCodecs.VAR_INT, RoadSelection::endDirection,
            RoadSelection::new);

    public RoadSelection {
        startDirection = Math.floorMod(startDirection, 8);
        endDirection = Math.floorMod(endDirection, 8);
    }
}
