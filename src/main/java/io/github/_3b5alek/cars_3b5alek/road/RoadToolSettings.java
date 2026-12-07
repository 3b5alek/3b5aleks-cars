package io.github._3b5alek.cars_3b5alek.road;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a Road Tool is set to build. The width matters only for plain asphalt. Out-of-range values are fixed. */
public record RoadToolSettings(RoadType type, int width) {
    public static final RoadToolSettings DEFAULT = new RoadToolSettings(RoadType.STREET, 5);

    public static final Codec<RoadToolSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("type").forGetter(settings -> settings.type().ordinal()),
            Codec.INT.fieldOf("width").forGetter(RoadToolSettings::width))
            .apply(instance, RoadToolSettings::of));

    public static final StreamCodec<ByteBuf, RoadToolSettings> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, settings -> settings.type().ordinal(),
            ByteBufCodecs.VAR_INT, RoadToolSettings::width,
            RoadToolSettings::of);

    public RoadToolSettings {
        width = Math.max(RoadType.MIN_WIDTH, Math.min(RoadType.MAX_WIDTH, width));
    }

    private static RoadToolSettings of(int type, int width) {
        RoadType[] types = RoadType.values();
        return new RoadToolSettings(type >= 0 && type < types.length ? types[type] : DEFAULT.type(), width);
    }

    public String columns() {
        return this.type.columns(this.width);
    }
}
