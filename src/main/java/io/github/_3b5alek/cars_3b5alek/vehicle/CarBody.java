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
    ROADSTER("roadster", 60, 10, 10, 41, 2),
    HATCHBACK("hatchback", 62, 10, 10, 37, 3),
    SEDAN("sedan", 72, 10, 10, 40, 3),
    COUPE("coupe", 68, 10, 8, 44, 1),
    CLASSIC("classic", 66, 10, 10, 33, 2);

    /** The middle of the grid across the car. */
    public static final int CENTRE_X = 18;

    public final String id;
    public final int length;
    public final int driverX;
    public final int driverY;
    public final int driverZ;
    public final int maxStorage;

    CarBody(String id, int length, int driverX, int driverY, int driverZ, int maxStorage) {
        this.id = id;
        this.length = length;
        this.driverX = driverX;
        this.driverY = driverY;
        this.driverZ = driverZ;
        this.maxStorage = maxStorage;
    }
}
