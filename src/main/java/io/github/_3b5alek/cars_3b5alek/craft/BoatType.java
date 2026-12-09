package io.github._3b5alek.cars_3b5alek.craft;

import net.minecraft.world.phys.Vec3;

/**
 * Every boat and what sets it apart. Speeds are blocks per tick, turning is degrees per tick.
 * Seats and the middle are points on the drawing (design/drafts/v4/boats.py), in sixteenths of a
 * block: x from the left side, y from the keel, z from the bow. The shapes are model files written
 * by tools/export-craft-models.py.
 */
public enum BoatType {
    ROWBOAT("rowboat", "Rowing Boat", 0.25, 0.22, 0.1, 0.006, 4.0F, 1, 1, 12, 24, 2.0,
            new int[] {11, 9, 10, 11},
            new int[][] {{12, 9, 20}, {12, 9, 36}}),
    JET_SKI("jet_ski", "Jet Ski", 0.25, 0.85, 0.08, 0.022, 5.0F, 1, 1, 9, 21, 1.8,
            new int[] {10, 20, 14, 17, 10},
            new int[][] {{9, 17, 25}, {9, 17, 33}}),
    SPEEDBOAT("speedboat", "Speedboat", 0.35, 0.6, 0.15, 0.012, 3.2F, 2, 1, 18, 42, 3.5,
            new int[] {16, 16, 16, 16, 16},
            new int[][] {{11, 11, 44}, {25, 11, 44}, {12, 12, 65}, {24, 12, 65}}),
    FISHING_BOAT("fishing_boat", "Fishing Boat", 0.4, 0.4, 0.12, 0.008, 2.6F, 3, 2, 18, 40, 3.5,
            new int[] {17, 38, 38, 8, 17},
            new int[][] {{18, 12, 34}, {12, 10, 60}, {24, 10, 56}}),
    PONTOON("pontoon", "Pontoon", 0.35, 0.35, 0.1, 0.006, 2.2F, 2, 1, 18, 43, 3.5,
            new int[] {10, 14, 36, 36, 36},
            new int[][] {{11, 13, 60}, {28, 13, 62}, {6, 14, 20}, {30, 14, 20}, {6, 14, 34}, {30, 14, 34}}),
    PATROL_BOAT("patrol_boat", "Patrol Boat", 0.45, 0.75, 0.15, 0.015, 3.0F, 2, 1, 18, 44, 4.0,
            new int[] {18, 37, 37, 12, 18},
            new int[][] {{12, 12, 66}, {24, 12, 66}, {12, 12, 76}, {24, 12, 76}}),
    CABIN_CRUISER("cabin_cruiser", "Cabin Cruiser", 0.5, 0.5, 0.12, 0.007, 2.0F, 3, 2, 20, 50, 4.5,
            new int[] {20, 39, 40, 20, 20},
            new int[][] {{20, 42, 50}, {10, 15, 80}, {30, 15, 80}, {10, 15, 88}, {30, 15, 88}, {20, 12, 72}}),
    TUGBOAT("tugboat", "Tugboat", 0.6, 0.25, 0.12, 0.005, 2.0F, 2, 1, 20, 38, 3.5,
            new int[] {20, 51, 35, 20},
            new int[][] {{20, 37, 32}, {14, 21, 58}, {26, 21, 58}}),
    YACHT("yacht", "Yacht", 0.65, 0.45, 0.1, 0.004, 1.4F, 3, 2, 22, 64, 6.0,
            new int[] {24, 26, 58, 58, 42, 24},
            new int[][] {{22, 44, 62}, {12, 26, 28}, {32, 26, 28}, {12, 26, 34}, {32, 26, 34}, {12, 16, 108}, {32, 16, 108}, {12, 16, 114}, {32, 16, 114}, {22, 25, 70}});

    /** Also the name of its entity, item and model file. */
    public final String id;
    public final String title;
    /** How deep the keel sits under the water. */
    public final double draft;
    public final double topSpeed;
    public final double reverseSpeed;
    public final double push;
    public final float turn;
    /** The biggest cargo hold it takes, and the rows of nine slots each level gives. */
    public final int maxHold;
    public final int rowsPerLevel;
    public final int middleX;
    public final int middleZ;
    /** How far from its middle it can be seen, in blocks. */
    public final double reach;
    /** How tall each stretch of the boat is from the bow back, in sixteenths; one pair of boxes each. */
    private final int[] heights;
    private final Vec3[] seats;

    BoatType(String id, String title, double draft, double topSpeed, double reverseSpeed, double push, float turn,
            int maxHold, int rowsPerLevel, int middleX, int middleZ, double reach, int[] heights, int[][] points) {
        this.id = id;
        this.title = title;
        this.draft = draft;
        this.topSpeed = topSpeed;
        this.reverseSpeed = reverseSpeed;
        this.push = push;
        this.turn = turn;
        this.maxHold = maxHold;
        this.rowsPerLevel = rowsPerLevel;
        this.middleX = middleX;
        this.middleZ = middleZ;
        this.reach = reach;
        this.heights = heights;
        this.seats = new Vec3[points.length];
        for (int i = 0; i < points.length; i++) {
            // From the drawing to blocks from the middle: x to the left, z toward the bow. A seated
            // player hangs a little below the point given.
            this.seats[i] = new Vec3((middleX - points[i][0]) / 16.0, (points[i][1] - 2) / 16.0,
                    (middleZ - points[i][2]) / 16.0);
        }
    }

    Vec3[] seats() {
        return seats;
    }

    /** Rows of solid boxes along the boat. */
    public int rows() {
        return heights.length;
    }

    public double rowHeight(int row) {
        return heights[row] / 16.0;
    }

    /** Width and depth of each solid box: half the boat's width. */
    public double side() {
        return middleX / 16.0;
    }

    public double length() {
        return middleZ / 8.0;
    }

    /** Whether its drawing has outboards, which the engine levels replace. */
    public boolean outboards() {
        return this == SPEEDBOAT || this == FISHING_BOAT || this == PONTOON || this == PATROL_BOAT;
    }

    /** Whether it is rowed: no engine, propeller, rudder or fuel. */
    public boolean rowed() {
        return this == ROWBOAT;
    }

    public static BoatType byId(String id) {
        for (BoatType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return SPEEDBOAT;
    }
}
