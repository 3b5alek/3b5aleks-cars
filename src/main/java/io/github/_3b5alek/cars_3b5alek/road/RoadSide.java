package io.github._3b5alek.cars_3b5alek.road;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/**
 * Which sides of a sidewalk or curb touch the road. A corner means two neighbouring sides do, and is named
 * by the first of them going clockwise.
 */
public enum RoadSide implements StringRepresentable {
    NONE("none", null, false),
    NORTH("north", Direction.NORTH, false),
    EAST("east", Direction.EAST, false),
    SOUTH("south", Direction.SOUTH, false),
    WEST("west", Direction.WEST, false),
    NORTH_EAST("north_east", Direction.NORTH, true),
    EAST_SOUTH("east_south", Direction.EAST, true),
    SOUTH_WEST("south_west", Direction.SOUTH, true),
    WEST_NORTH("west_north", Direction.WEST, true);

    public static final EnumProperty<RoadSide> PROPERTY = EnumProperty.create("road", RoadSide.class);

    private final String name;
    private final @Nullable Direction facing;
    private final boolean corner;

    RoadSide(String name, @Nullable Direction facing, boolean corner) {
        this.name = name;
        this.facing = facing;
        this.corner = corner;
    }

    /** The road side, or the first of the two for a corner. Null for NONE. */
    public @Nullable Direction facing() {
        return this.facing;
    }

    public boolean isCorner() {
        return this.corner;
    }

    /** Looks at the four blocks level with this position. */
    public static RoadSide around(BlockGetter level, BlockPos pos) {
        Set<Direction> sides = EnumSet.noneOf(Direction.class);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(direction)).getBlock() instanceof AsphaltBlock) {
                sides.add(direction);
            }
        }
        return of(sides);
    }

    /** One side gives a straight edge, two neighbouring sides a corner, anything else nothing. */
    private static RoadSide of(Set<Direction> sides) {
        for (RoadSide value : values()) {
            if (value.facing != null && value.sides().equals(sides)) {
                return value;
            }
        }
        return NONE;
    }

    private Set<Direction> sides() {
        return this.corner ? EnumSet.of(this.facing, this.facing.getClockWise()) : EnumSet.of(this.facing);
    }

    /** Used when a structure holding the block is rotated or mirrored. */
    public RoadSide turned(UnaryOperator<Direction> turn) {
        if (this.facing == null) {
            return this;
        }
        Set<Direction> sides = EnumSet.noneOf(Direction.class);
        for (Direction direction : sides()) {
            sides.add(turn.apply(direction));
        }
        return of(sides);
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
