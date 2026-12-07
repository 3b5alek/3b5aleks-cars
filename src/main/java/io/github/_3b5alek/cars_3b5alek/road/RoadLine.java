package io.github._3b5alek.cars_3b5alek.road;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The painted line on a road block. A new style is one more constant here, plus its texture. */
public enum RoadLine implements StringRepresentable {
    NONE("none"),
    CENTRE_DASHED("centre_dashed");

    public static final EnumProperty<RoadLine> PROPERTY = EnumProperty.create("line", RoadLine.class);

    private final String name;

    RoadLine(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
