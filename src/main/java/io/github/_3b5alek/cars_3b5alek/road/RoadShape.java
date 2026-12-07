package io.github._3b5alek.cars_3b5alek.road;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The path a painted line takes through one block. Each shape joins two of the eight directions
 * (0 north, 1 north-east, ... 7 north-west) as drawn when the block faces north.
 */
public enum RoadShape implements StringRepresentable {
    STRAIGHT("straight", 4, 0),
    DIAGONAL("diagonal", 5, 1),
    BEND_LEFT("bend_left", 4, 7),
    BEND_RIGHT("bend_right", 4, 1);

    public static final EnumProperty<RoadShape> PROPERTY = EnumProperty.create("shape", RoadShape.class);

    private final String name;
    private final int firstEnd;
    private final int secondEnd;

    RoadShape(String name, int firstEnd, int secondEnd) {
        this.name = name;
        this.firstEnd = firstEnd;
        this.secondEnd = secondEnd;
    }

    public int firstEnd() {
        return this.firstEnd;
    }

    public int secondEnd() {
        return this.secondEnd;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
