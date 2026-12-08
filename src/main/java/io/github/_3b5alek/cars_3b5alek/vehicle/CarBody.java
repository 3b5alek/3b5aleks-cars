package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * The five bodies and the numbers the server needs about them. The shapes themselves are in
 * assets/cars_3b5alek/car_models, which a dedicated server does not read.
 * tools/CarShapeCheck.java fails if these numbers stop matching the drawings.
 *
 * Positions are in sixteenths of a block on the drawing grid: x from the driver's left,
 * y from the ground (with basic wheels), z from the nose.
 */
public enum CarBody {
    ROADSTER("roadster", 60, 10, 10, 41, 2, 20, 20, 30, 24, 22),
    HATCHBACK("hatchback", 62, 10, 10, 37, 3, 20, 30, 37, 37, 37),
    SEDAN("sedan", 72, 10, 10, 40, 3, 20, 30, 35, 35, 22),
    COUPE("coupe", 68, 10, 8, 44, 1, 19, 21, 31, 31, 25),
    CLASSIC("classic", 66, 10, 10, 33, 2, 25, 38, 38, 38, 32);

    /** The middle of the grid across the car. */
    public static final int CENTRE_X = 18;

    public final String id;
    public final int length;
    public final int driverX;
    public final int driverY;
    public final int driverZ;
    public final int maxStorage;
    /** The height of each fifth of the car, nose first, with basic wheels. */
    private final int[] rowHeights;

    CarBody(String id, int length, int driverX, int driverY, int driverZ, int maxStorage, int... rowHeights) {
        this.id = id;
        this.length = length;
        this.driverX = driverX;
        this.driverY = driverY;
        this.driverZ = driverZ;
        this.maxStorage = maxStorage;
        this.rowHeights = rowHeights;
    }

    public int rowHeight(int row) {
        return rowHeights[row];
    }
}
