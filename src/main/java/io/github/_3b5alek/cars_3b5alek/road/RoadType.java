package io.github._3b5alek.cars_3b5alek.road;

/**
 * The roads the Road Tool can build, as one letter per block across: s sidewalk, a asphalt, y dashed yellow,
 * Y solid yellow, d white lane divider, e white edge line. Plain Java so it can be tested without the game.
 */
public enum RoadType {
    SMALL_STREET("small_street", "s^y^s", 2),
    STREET("street", "ss^y^ss", 3),
    SMALL_HIGHWAY("small_highway", "e^Y^e", 4),
    HIGHWAY("highway", "e^d^Y^d^e", 4),
    PLAIN("plain", "^", 5);

    private final String id;
    /** The letters across the road, where ^ is one lane. */
    private final String layout;
    private final int defaultWidth;

    RoadType(String id, String layout, int defaultWidth) {
        this.id = id;
        this.layout = layout;
        this.defaultWidth = defaultWidth;
    }

    public String id() {
        return this.id;
    }

    /** The number the menu changes: the width of one lane, or of the whole road for plain asphalt. */
    public int defaultWidth() {
        return this.defaultWidth;
    }

    public int minWidth() {
        return this == PLAIN ? 1 : 2;
    }

    public int maxWidth() {
        return this == PLAIN ? 32 : 6;
    }

    public int clampWidth(int width) {
        return Math.max(minWidth(), Math.min(maxWidth(), width));
    }

    /** The letters across the road, left to right. */
    public String columns(int width) {
        return this.layout.replace("^", "a".repeat(clampWidth(width)));
    }

    /** A curb goes on the sidewalk column next to the road: -1 for the road on its left, 1 on its right, else 0. */
    public static int curbSide(String columns, int column) {
        if (columns.charAt(column) != 's') {
            return 0;
        }
        if (column > 0 && columns.charAt(column - 1) != 's') {
            return -1;
        }
        return column + 1 < columns.length() && columns.charAt(column + 1) != 's' ? 1 : 0;
    }
}
