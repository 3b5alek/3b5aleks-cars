package io.github._3b5alek.cars_3b5alek.road;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The painted line on a road block. A new style is one more constant here, plus its texture. */
public enum RoadLine implements StringRepresentable {
    NONE("none"),
    CENTRE_DASHED("centre_dashed"),
    CENTRE_SOLID("centre_solid"),
    LANE_DASHED("lane_dashed"),
    EDGE_SOLID("edge_solid");

    public static final EnumProperty<RoadLine> PROPERTY = EnumProperty.create("line", RoadLine.class);

    /** Saved on a paint roller as the same word the block state uses. */
    public static final Codec<RoadLine> CODEC = StringRepresentable.fromEnum(RoadLine::values);
    /** Sent from server to client as the position in the list. */
    public static final StreamCodec<ByteBuf, RoadLine> STREAM_CODEC =
            ByteBufCodecs.idMapper(index -> values()[index], RoadLine::ordinal);

    private final String name;

    RoadLine(String name) {
        this.name = name;
    }

    /** The next style a roller can paint. NONE is skipped, because erasing is done by sneaking and drawing. */
    public RoadLine nextPaint() {
        RoadLine[] all = values();
        int next = (ordinal() + 1) % all.length;
        return all[next] == NONE ? all[(next + 1) % all.length] : all[next];
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
