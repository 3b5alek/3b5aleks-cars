package io.github._3b5alek.cars_3b5alek.road;

/**
 * The roads the Road Tool can build, as one letter per block across: s sidewalk, a asphalt, y dashed yellow,
 * Y solid yellow, d white lane divider, e white edge line. Plain Java so it can be tested without the game.
 */
public enum RoadType {
    SMALL_STREET("small_street", "saayaas"),
    STREET("street", "ssaaayaaass"),
    SMALL_HIGHWAY("small_highway", "eaaaaYaaaae"),
    HIGHWAY("highway", "eaaaadaaaaYaaaadaaaae"),
    PLAIN("plain", "");

    public static final int MIN_WIDTH = 1;
    public static final int MAX_WIDTH = 32;

    private final String id;
    private final String columns;

    RoadType(String id, String columns) {
        this.id = id;
        this.columns = columns;
    }

    public String id() {
        return this.id;
    }

    /** The letters across the road, left to right. The width is used only by plain asphalt. */
    public String columns(int plainWidth) {
        if (this != PLAIN) {
            return this.columns;
        }
        return "a".repeat(Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, plainWidth)));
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
