package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * Every body and the numbers the server needs about it. The shapes themselves are in
 * assets/cars_3b5alek/car_models, which a dedicated server does not read.
 *
 * <p>Written by tools/export-vehicles.py; change that, not this. Each body's number is saved in
 * worlds: it never changes and is never used again ({@link RetiredVehicle}). tools/CarShapeCheck.java
 * fails if the figures stop matching the drawings.
 *
 * <p>Positions are in sixteenths of a block on the drawing grid: x from the driver's left, y from
 * the ground (with basic wheels), z from the nose.
 */
public enum CarBody {
    ROADSTER(0, "roadster", "Roadster", CarCategory.SMALL,
            60, 18, 36, 5, 4, 2, 1, 13, 47, 12, 60,
            new int[][] {{10, 10, 41}, {26, 10, 41}},
            new int[] {20, 20, 30, 25, 22}),
    HATCHBACK(1, "hatchback", "Hatchback", CarCategory.SMALL,
            62, 18, 36, 5, 4, 3, 1, 12, 49, 12, 62,
            new int[][] {{10, 10, 37}, {26, 10, 37}, {10, 10, 48}, {26, 10, 48}},
            new int[] {20, 30, 37, 37, 37}),
    SEDAN(2, "sedan", "Sedan", CarCategory.SMALL,
            72, 18, 36, 5, 4, 3, 1, 13, 56, 12, 72,
            new int[][] {{10, 10, 40}, {26, 10, 40}, {10, 10, 54}, {26, 10, 54}},
            new int[] {20, 30, 35, 35, 22}),
    COUPE(3, "coupe", "Sports Coupe", CarCategory.SMALL,
            68, 18, 36, 5, 4, 1, 1, 13, 52, 9, 68,
            new int[][] {{10, 8, 44}, {26, 8, 44}},
            new int[] {19, 21, 31, 31, 25}),
    CLASSIC(4, "classic", "Classic Car", CarCategory.SMALL,
            66, 18, 36, 5, 4, 2, 1, 12, 52, 12, 64,
            new int[][] {{10, 10, 33}, {26, 10, 33}, {10, 10, 46}, {26, 10, 46}},
            new int[] {25, 38, 38, 38, 32}),
    SCOOTER(5, "scooter", "Scooter", CarCategory.MOTORBIKE,
            33, 7, 14, 2, 2, 0, 1, 5, 26, 10, 33,
            new int[][] {{7, 19, 22}},
            new int[] {24, 29, 26, 19, 19, 19}),
    STREET_BIKE(6, "street_bike", "Street Bike", CarCategory.MOTORBIKE,
            42, 7, 14, 2, 2, 0, 1, 8, 34, 10, 41,
            new int[][] {{7, 18, 28}, {7, 18, 33}},
            new int[] {19, 24, 29, 21, 18, 19, 19}),
    SPORT_BIKE(7, "sport_bike", "Sport Bike", CarCategory.MOTORBIKE,
            41, 7, 14, 2, 2, 0, 1, 8, 33, 10, 40,
            new int[][] {{7, 18, 27}},
            new int[] {20, 26, 26, 22, 18, 19, 21}),
    DIRT_BIKE(8, "dirt_bike", "Dirt Bike", CarCategory.MOTORBIKE,
            44, 7, 14, 2, 2, 0, 1, 9, 35, 15, 42,
            new int[][] {{7, 23, 23}, {7, 23, 31}},
            new int[] {27, 29, 34, 26, 23, 23, 22}),
    TOURING_BIKE(9, "touring_bike", "Touring Bike", CarCategory.MOTORBIKE,
            46, 7, 14, 2, 2, 1, 1, 8, 36, 11, 43,
            new int[][] {{7, 22, 29}},
            new int[] {19, 24, 34, 22, 22, 27, 27}),
    QUAD(10, "quad", "Quad Bike", CarCategory.MOTORBIKE,
            41, 12, 28, 2, 4, 1, 1, 7, 32, 11, 41,
            new int[][] {{12, 19, 22}},
            new int[] {21, 27, 19, 20}),
    CITY_MINI(12, "city_mini", "City Mini", CarCategory.SMALL,
            51, 18, 36, 2, 4, 1, 1, 11, 39, 9, 49,
            new int[][] {{10, 10, 28}, {26, 10, 28}},
            new int[] {23, 37, 37}),
    HOT_HATCH(13, "hot_hatch", "Hot Hatch", CarCategory.SMALL,
            65, 18, 36, 2, 4, 2, 1, 13, 50, 9, 63,
            new int[][] {{10, 9, 35}, {26, 9, 35}, {10, 9, 48}, {26, 9, 48}},
            new int[] {21, 33, 33, 34}),
    ESTATE(14, "estate", "Estate", CarCategory.SMALL,
            79, 18, 36, 2, 4, 3, 1, 15, 61, 9, 77,
            new int[][] {{10, 10, 38}, {26, 10, 38}, {10, 10, 51}, {26, 10, 51}},
            new int[] {20, 28, 36, 36, 34}),
    TAXI(15, "taxi", "Taxi", CarCategory.SMALL,
            77, 18, 36, 2, 4, 3, 1, 15, 58, 10, 75,
            new int[][] {{10, 10, 39}, {26, 10, 39}, {10, 10, 53}, {26, 10, 53}},
            new int[] {20, 28, 39, 35, 21}),
    POLICE(16, "police", "Police Car", CarCategory.SMALL,
            79, 18, 36, 2, 4, 2, 1, 17, 60, 10, 77,
            new int[][] {{10, 10, 41}, {26, 10, 41}, {10, 10, 55}, {26, 10, 55}},
            new int[] {20, 26, 38, 35, 21}),
    MUSCLE(17, "muscle", "Muscle Car", CarCategory.FAST,
            79, 18, 36, 2, 4, 2, 1, 16, 60, 9, 77,
            new int[][] {{10, 7, 46}, {26, 7, 46}},
            new int[] {23, 23, 31, 31, 21}),
    GRAND_TOURER(18, "grand_tourer", "Grand Tourer", CarCategory.FAST,
            81, 18, 36, 2, 4, 2, 1, 16, 62, 9, 79,
            new int[][] {{10, 6, 47}, {26, 6, 47}},
            new int[] {20, 20, 30, 30, 21}),
    SUPERCAR(19, "supercar", "Supercar", CarCategory.FAST,
            78, 18, 36, 2, 4, 1, 1, 16, 60, 7, 76,
            new int[][] {{10, 4, 39}, {26, 4, 39}},
            new int[] {20, 20, 27, 22, 23}),
    HYPERCAR(20, "hypercar", "Hypercar", CarCategory.FAST,
            83, 18, 36, 2, 4, 1, 1, 17, 64, 7, 81,
            new int[][] {{10, 4, 38}, {26, 4, 38}},
            new int[] {20, 20, 25, 25, 27}),
    RALLY(21, "rally", "Rally Car", CarCategory.FAST,
            69, 18, 36, 2, 4, 1, 1, 15, 53, 11, 67,
            new int[][] {{10, 11, 38}, {26, 11, 38}},
            new int[] {20, 25, 38, 36, 36}),
    DRAG(22, "drag", "Drag Car", CarCategory.FAST,
            89, 18, 36, 2, 4, 0, 1, 13, 69, 9, 86,
            new int[][] {{10, 5, 61}, {26, 5, 61}},
            new int[] {16, 27, 27, 29, 29, 28}),
    FORMULA(23, "formula", "Formula Car", CarCategory.FAST,
            69, 18, 36, 2, 4, 0, 1, 15, 58, 16, 69,
            new int[][] {{18, 7, 40}},
            new int[] {14, 14, 15, 20, 20}),
    COMPACT_SUV(25, "compact_suv", "Compact SUV", CarCategory.OFFROAD,
            69, 18, 36, 2, 4, 3, 1, 14, 53, 13, 67,
            new int[][] {{10, 13, 34}, {26, 13, 34}, {10, 13, 49}, {26, 13, 49}},
            new int[] {22, 31, 41, 41, 38}),
    LARGE_SUV(26, "large_suv", "Large SUV", CarCategory.OFFROAD,
            83, 18, 36, 2, 4, 3, 2, 16, 64, 15, 81,
            new int[][] {{10, 13, 37}, {26, 13, 37}, {10, 13, 52}, {26, 13, 52}, {10, 13, 66}, {26, 13, 66}},
            new int[] {25, 42, 45, 45, 45}),
    JEEP(27, "jeep", "Jeep", CarCategory.OFFROAD,
            68, 18, 36, 2, 4, 2, 1, 14, 50, 11, 68,
            new int[][] {{10, 14, 35}, {26, 14, 35}, {10, 14, 49}, {26, 14, 49}},
            new int[] {24, 39, 39, 39}),
    PICKUP(28, "pickup", "Pickup", CarCategory.OFFROAD,
            79, 18, 36, 2, 4, 3, 1, 14, 61, 12, 77,
            new int[][] {{10, 13, 36}, {26, 13, 36}},
            new int[] {22, 38, 39, 23, 23}),
    DOUBLE_CAB(29, "double_cab", "Double-Cab Pickup", CarCategory.OFFROAD,
            85, 18, 36, 2, 4, 3, 1, 14, 67, 12, 83,
            new int[][] {{10, 13, 36}, {26, 13, 36}, {10, 13, 50}, {26, 13, 50}},
            new int[] {22, 29, 42, 39, 24, 23}),
    BUGGY(30, "buggy", "Buggy", CarCategory.OFFROAD,
            56, 18, 40, 2, 4, 1, 1, 9, 44, 14, 56,
            new int[][] {{12, 11, 27}, {24, 11, 27}},
            new int[] {35, 35, 43}),
    MONSTER(31, "monster", "Monster Truck", CarCategory.OFFROAD,
            77, 18, 48, 2, 4, 1, 1, 15, 60, 26, 75,
            new int[][] {{10, 27, 36}, {26, 27, 36}},
            new int[] {37, 55, 52, 36}),
    SAFARI(32, "safari", "Safari Truck", CarCategory.OFFROAD,
            87, 18, 36, 2, 4, 3, 2, 18, 67, 14, 84,
            new int[][] {{10, 15, 40}, {26, 15, 40}, {10, 15, 54}, {26, 15, 54}, {10, 15, 67}, {26, 15, 67}},
            new int[] {24, 43, 49, 49, 47, 33}),
    SEMI_TRACTOR(33, "semi_tractor", "Semi Tractor", CarCategory.TRUCK,
            92, 20, 40, 0, 4, 0, 1, 13, 82, 6, 90,
            new int[][] {{10, 14, 34}, {30, 14, 34}},
            new int[] {24, 54, 58, 23, 23}),
    TOW_TRUCK(34, "tow_truck", "Tow Truck", CarCategory.TRUCK,
            94, 20, 40, 2, 4, 0, 1, 16, 65, 6, 88,
            new int[][] {{10, 14, 22}, {30, 14, 22}},
            new int[] {50, 47, 53, 50, 45});

    /** What worlds save for this body. */
    public final int number;
    public final String id;
    /** The English name. */
    public final String title;
    public final CarCategory category;
    /** The length, the middle across, and how wide the solid boxes are together. */
    public final int length;
    public final int centreX;
    public final int width;
    /** How far off-road wheels raise the body. */
    public final int lift;
    /** How many wheel items it takes. */
    public final int wheels;
    /** Boot levels it can take, and rows of nine slots each level gives. */
    public final int maxStorage;
    public final int rowsPerLevel;
    public final int frontAxleZ;
    public final int rearAxleZ;
    /** The rear number plate: its lower edge, and the z of its face. It is 10 wide and 4 high. */
    public final int plateY;
    public final int plateZ;
    /** Seats as x, y, z, the driver's first. */
    private final int[][] seats;
    /** The height of each solid box along the car, nose first, with basic wheels. */
    private final int[] rowHeights;

    CarBody(int number, String id, String title, CarCategory category, int length, int centreX, int width, int lift,
            int wheels, int maxStorage, int rowsPerLevel, int frontAxleZ, int rearAxleZ, int plateY, int plateZ,
            int[][] seats, int[] rowHeights) {
        this.number = number;
        this.id = id;
        this.title = title;
        this.category = category;
        this.length = length;
        this.centreX = centreX;
        this.width = width;
        this.lift = lift;
        this.wheels = wheels;
        this.maxStorage = maxStorage;
        this.rowsPerLevel = rowsPerLevel;
        this.frontAxleZ = frontAxleZ;
        this.rearAxleZ = rearAxleZ;
        this.plateY = plateY;
        this.plateZ = plateZ;
        this.seats = seats;
        this.rowHeights = rowHeights;
    }

    /** The body a world saved as {@code number}; a retired one becomes its replacement, a wrong one a roadster. */
    public static CarBody byNumber(int number) {
        for (CarBody body : values()) {
            if (body.number == number) {
                return body;
            }
        }
        for (RetiredVehicle retired : RetiredVehicle.values()) {
            if (retired.number == number) {
                return retired.replacement;
            }
        }
        return ROADSTER;
    }

    public int seatCount() {
        return seats.length;
    }

    /** Seat {@code number} as x, y, z. */
    public int[] seat(int number) {
        return seats[Math.clamp(number, 0, seats.length - 1)].clone();
    }

    /** How many solid boxes run along it. */
    public int rows() {
        return rowHeights.length;
    }

    public int rowHeight(int row) {
        return rowHeights[Math.min(row, rowHeights.length - 1)];
    }

    /** Distance of the front axle ahead of the car's middle, in blocks. */
    public double frontAxleAhead() {
        return (length / 2.0 - frontAxleZ) / 16.0;
    }

    /** The same for the rear axle: negative, as it is behind the middle. */
    public double rearAxleAhead() {
        return (length / 2.0 - rearAxleZ) / 16.0;
    }
}
