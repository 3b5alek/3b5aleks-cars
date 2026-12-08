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
    ROADSTER("roadster", CarCategory.SMALL, 12, 60, 60, 10, 10, 41, 2, 13, 47, 20, 20, 30, 24, 22),
    HATCHBACK("hatchback", CarCategory.SMALL, 12, 62, 62, 10, 10, 37, 3, 12, 49, 20, 30, 37, 37, 37),
    SEDAN("sedan", CarCategory.SMALL, 12, 72, 72, 10, 10, 40, 3, 13, 56, 20, 30, 35, 35, 22),
    COUPE("coupe", CarCategory.SMALL, 9, 68, 68, 10, 8, 44, 1, 13, 52, 19, 21, 31, 31, 25),
    CLASSIC("classic", CarCategory.SMALL, 12, 64, 66, 10, 10, 33, 2, 12, 52, 25, 38, 38, 38, 32);

    /** The middle of the grid across the car. */
    public static final int CENTRE_X = 18;

    public final String id;
    public final CarCategory category;
    /** The rear number plate: its lower edge, and the z of its face. It is 10 wide and 4 high. */
    public final int plateY;
    public final int plateZ;
    public final int length;
    public final int driverX;
    public final int driverY;
    public final int driverZ;
    public final int maxStorage;
    public final int frontAxleZ;
    public final int rearAxleZ;
    /** The height of each fifth of the car, nose first, with basic wheels. */
    private final int[] rowHeights;

    CarBody(String id, CarCategory category, int plateY, int plateZ, int length, int driverX, int driverY, int driverZ, int maxStorage, int frontAxleZ, int rearAxleZ,
            int... rowHeights) {
        this.id = id;
        this.category = category;
        this.plateY = plateY;
        this.plateZ = plateZ;
        this.length = length;
        this.driverX = driverX;
        this.driverY = driverY;
        this.driverZ = driverZ;
        this.maxStorage = maxStorage;
        this.frontAxleZ = frontAxleZ;
        this.rearAxleZ = rearAxleZ;
        this.rowHeights = rowHeights;
    }

    /** Distance of the front axle ahead of the car's middle, in blocks. */
    public double frontAxleAhead() {
        return (length / 2.0 - frontAxleZ) / 16.0;
    }

    /** The same for the rear axle: negative, as it is behind the middle. */
    public double rearAxleAhead() {
        return (length / 2.0 - rearAxleZ) / 16.0;
    }

    public int rowHeight(int row) {
        return rowHeights[row];
    }
}
