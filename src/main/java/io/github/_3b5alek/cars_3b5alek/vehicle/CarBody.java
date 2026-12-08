package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * Every body and the numbers the server needs about it. The shapes themselves are in
 * assets/cars_3b5alek/car_models, which a dedicated server does not read.
 *
 * <p>Written by tools/export-vehicles.py; change that, not this. The order is saved in worlds, so
 * new vehicles only ever go at the end. tools/CarShapeCheck.java fails if the numbers stop
 * matching the drawings.
 *
 * <p>Positions are in sixteenths of a block on the drawing grid: x from the driver's left, y from
 * the ground (with basic wheels), z from the nose.
 */
public enum CarBody {
    ROADSTER("roadster", "Roadster", CarCategory.SMALL,
            60, 18, 36, 5, 4, 2, 1, 13, 47, 12, 60,
            new int[][] {{10, 10, 41}, {26, 10, 41}},
            new int[] {20, 20, 30, 24, 22}),
    HATCHBACK("hatchback", "Hatchback", CarCategory.SMALL,
            62, 18, 36, 5, 4, 3, 1, 12, 49, 12, 62,
            new int[][] {{10, 10, 37}, {26, 10, 37}},
            new int[] {20, 30, 37, 37, 37}),
    SEDAN("sedan", "Sedan", CarCategory.SMALL,
            72, 18, 36, 5, 4, 3, 1, 13, 56, 12, 72,
            new int[][] {{10, 10, 40}, {26, 10, 40}},
            new int[] {20, 30, 35, 35, 22}),
    COUPE("coupe", "Sports Coupe", CarCategory.SMALL,
            68, 18, 36, 5, 4, 1, 1, 13, 52, 9, 68,
            new int[][] {{10, 8, 44}, {26, 8, 44}},
            new int[] {19, 21, 31, 31, 25}),
    CLASSIC("classic", "Classic Car", CarCategory.SMALL,
            66, 18, 36, 5, 4, 2, 1, 12, 52, 12, 64,
            new int[][] {{10, 10, 33}, {26, 10, 33}},
            new int[] {25, 38, 38, 38, 32}),
    SCOOTER("scooter", "Scooter", CarCategory.MOTORBIKE,
            33, 7, 14, 2, 2, 0, 1, 5, 26, 10, 33,
            new int[][] {{7, 19, 22}},
            new int[] {24, 29, 26, 19, 19, 19}),
    STREET_BIKE("street_bike", "Street Bike", CarCategory.MOTORBIKE,
            42, 7, 14, 2, 2, 0, 1, 8, 34, 10, 41,
            new int[][] {{7, 18, 28}},
            new int[] {19, 24, 29, 21, 18, 19, 19}),
    SPORT_BIKE("sport_bike", "Sport Bike", CarCategory.MOTORBIKE,
            41, 7, 14, 2, 2, 0, 1, 8, 33, 10, 40,
            new int[][] {{7, 18, 27}},
            new int[] {20, 26, 26, 22, 18, 19, 21}),
    CHOPPER("chopper", "Chopper", CarCategory.MOTORBIKE,
            54, 7, 14, 2, 2, 0, 1, 8, 46, 5, 53,
            new int[][] {{7, 13, 34}},
            new int[] {19, 19, 28, 33, 16, 17, 29, 19}),
    DIRT_BIKE("dirt_bike", "Dirt Bike", CarCategory.MOTORBIKE,
            44, 7, 14, 2, 2, 0, 1, 9, 35, 15, 42,
            new int[][] {{7, 23, 23}, {7, 23, 31}},
            new int[] {27, 29, 34, 26, 23, 23, 22}),
    TOURING_BIKE("touring_bike", "Touring Bike", CarCategory.MOTORBIKE,
            46, 7, 14, 2, 2, 1, 1, 8, 36, 11, 43,
            new int[][] {{7, 22, 29}},
            new int[] {19, 24, 34, 22, 22, 28, 28}),
    QUAD("quad", "Quad Bike", CarCategory.MOTORBIKE,
            41, 12, 28, 2, 4, 1, 1, 7, 32, 11, 41,
            new int[][] {{12, 19, 22}, {12, 19, 27}},
            new int[] {21, 27, 19, 20}),
    ELECTRIC_BIKE("electric_bike", "Electric Bike", CarCategory.MOTORBIKE,
            42, 7, 14, 2, 2, 0, 1, 8, 34, 10, 41,
            new int[][] {{7, 18, 28}},
            new int[] {19, 22, 27, 21, 18, 19, 19}),
    CITY_MINI("city_mini", "City Mini", CarCategory.SMALL,
            51, 18, 36, 2, 4, 1, 1, 11, 39, 9, 49,
            new int[][] {{10, 10, 28}, {26, 10, 28}},
            new int[] {23, 37, 37}),
    HOT_HATCH("hot_hatch", "Hot Hatch", CarCategory.SMALL,
            65, 18, 36, 2, 4, 2, 1, 13, 50, 9, 63,
            new int[][] {{10, 10, 35}, {26, 10, 35}, {10, 10, 48}, {26, 10, 48}},
            new int[] {21, 33, 33, 34}),
    ESTATE("estate", "Estate", CarCategory.SMALL,
            79, 18, 36, 2, 4, 3, 1, 15, 61, 9, 77,
            new int[][] {{10, 10, 38}, {26, 10, 38}, {10, 10, 51}, {26, 10, 51}},
            new int[] {20, 30, 36, 36, 34}),
    TAXI("taxi", "Taxi", CarCategory.SMALL,
            77, 18, 36, 2, 4, 3, 1, 15, 58, 10, 75,
            new int[][] {{10, 10, 39}, {26, 10, 39}, {10, 10, 53}, {26, 10, 53}},
            new int[] {20, 29, 39, 35, 21}),
    POLICE("police", "Police Car", CarCategory.SMALL,
            79, 18, 36, 2, 4, 2, 1, 17, 60, 10, 77,
            new int[][] {{10, 10, 41}, {26, 10, 41}, {10, 10, 55}, {26, 10, 55}},
            new int[] {20, 27, 38, 35, 21}),
    MUSCLE("muscle", "Muscle Car", CarCategory.FAST,
            79, 18, 36, 2, 4, 2, 1, 16, 60, 9, 77,
            new int[][] {{10, 10, 46}, {26, 10, 46}},
            new int[] {23, 23, 31, 31, 21}),
    GRAND_TOURER("grand_tourer", "Grand Tourer", CarCategory.FAST,
            81, 18, 36, 2, 4, 2, 1, 16, 62, 9, 79,
            new int[][] {{10, 10, 47}, {26, 10, 47}},
            new int[] {20, 20, 30, 30, 21}),
    SUPERCAR("supercar", "Supercar", CarCategory.FAST,
            78, 18, 36, 2, 4, 1, 1, 16, 60, 7, 76,
            new int[][] {{10, 8, 39}, {26, 8, 39}},
            new int[] {20, 20, 27, 23, 23}),
    HYPERCAR("hypercar", "Hypercar", CarCategory.FAST,
            83, 18, 36, 2, 4, 1, 1, 17, 64, 7, 81,
            new int[][] {{10, 8, 38}, {26, 8, 38}},
            new int[] {20, 20, 24, 25, 27}),
    RALLY("rally", "Rally Car", CarCategory.FAST,
            69, 18, 36, 2, 4, 1, 1, 15, 53, 11, 67,
            new int[][] {{10, 12, 38}, {26, 12, 38}},
            new int[] {20, 26, 38, 36, 36}),
    DRAG("drag", "Drag Car", CarCategory.FAST,
            89, 18, 36, 2, 4, 0, 1, 13, 69, 9, 86,
            new int[][] {{10, 9, 61}, {26, 9, 61}},
            new int[] {16, 27, 27, 29, 29, 28}),
    FORMULA("formula", "Formula Car", CarCategory.FAST,
            69, 18, 36, 2, 4, 0, 1, 15, 58, 16, 69,
            new int[][] {{18, 7, 40}},
            new int[] {14, 14, 15, 20, 20}),
    ELECTRIC_SPORTS("electric_sports", "Electric Sports Car", CarCategory.FAST,
            74, 18, 36, 2, 4, 2, 1, 14, 57, 8, 72,
            new int[][] {{10, 9, 39}, {26, 9, 39}},
            new int[] {20, 23, 31, 30, 20}),
    COMPACT_SUV("compact_suv", "Compact SUV", CarCategory.OFFROAD,
            69, 18, 36, 2, 4, 3, 1, 14, 53, 13, 67,
            new int[][] {{10, 13, 34}, {26, 13, 34}, {10, 13, 49}, {26, 13, 49}},
            new int[] {22, 33, 41, 41, 38}),
    LARGE_SUV("large_suv", "Large SUV", CarCategory.OFFROAD,
            83, 18, 36, 2, 4, 3, 2, 16, 64, 15, 81,
            new int[][] {{10, 13, 37}, {26, 13, 37}, {10, 13, 52}, {26, 13, 52}, {10, 13, 66}, {26, 13, 66}},
            new int[] {25, 42, 45, 45, 45}),
    JEEP("jeep", "Jeep", CarCategory.OFFROAD,
            68, 18, 36, 2, 4, 2, 1, 14, 50, 11, 68,
            new int[][] {{10, 14, 35}, {26, 14, 35}, {10, 14, 49}, {26, 14, 49}},
            new int[] {24, 39, 39, 39}),
    PICKUP("pickup", "Pickup", CarCategory.OFFROAD,
            79, 18, 36, 2, 4, 3, 1, 14, 61, 12, 77,
            new int[][] {{10, 13, 36}, {26, 13, 36}},
            new int[] {22, 38, 39, 23, 23}),
    DOUBLE_CAB("double_cab", "Double-Cab Pickup", CarCategory.OFFROAD,
            85, 18, 36, 2, 4, 3, 1, 14, 67, 12, 83,
            new int[][] {{10, 13, 36}, {26, 13, 36}, {10, 13, 50}, {26, 13, 50}},
            new int[] {22, 33, 42, 39, 26, 23}),
    BUGGY("buggy", "Buggy", CarCategory.OFFROAD,
            56, 18, 40, 2, 4, 1, 1, 9, 44, 14, 56,
            new int[][] {{12, 11, 27}, {24, 11, 27}},
            new int[] {35, 35, 43}),
    MONSTER("monster", "Monster Truck", CarCategory.OFFROAD,
            77, 18, 48, 2, 4, 1, 1, 15, 60, 26, 75,
            new int[][] {{10, 27, 36}, {26, 27, 36}},
            new int[] {37, 55, 52, 36}),
    SAFARI("safari", "Safari Truck", CarCategory.OFFROAD,
            87, 18, 36, 2, 4, 3, 2, 18, 67, 14, 84,
            new int[][] {{10, 15, 40}, {26, 15, 40}, {10, 15, 54}, {26, 15, 54}, {10, 15, 67}, {26, 15, 67}},
            new int[] {24, 43, 49, 49, 47, 37}),
    SMALL_VAN("small_van", "Small Van", CarCategory.VAN_AND_BUS,
            65, 18, 36, 2, 4, 3, 1, 13, 49, 11, 63,
            new int[][] {{10, 10, 27}, {26, 10, 27}},
            new int[] {31, 41, 41, 41}),
    CARGO_VAN("cargo_van", "Cargo Van", CarCategory.VAN_AND_BUS,
            85, 18, 36, 2, 4, 3, 2, 14, 66, 11, 83,
            new int[][] {{10, 10, 27}, {26, 10, 27}},
            new int[] {28, 51, 51, 51, 51, 51}),
    CAMPER("camper", "Camper Van", CarCategory.VAN_AND_BUS,
            85, 18, 36, 2, 4, 3, 2, 14, 66, 11, 83,
            new int[][] {{10, 10, 27}, {26, 10, 27}},
            new int[] {48, 48, 51, 51, 47, 47}),
    AMBULANCE("ambulance", "Ambulance", CarCategory.VAN_AND_BUS,
            85, 18, 36, 2, 4, 2, 1, 14, 66, 11, 83,
            new int[][] {{10, 10, 27}, {26, 10, 27}},
            new int[] {28, 52, 49, 49, 49, 52}),
    ICE_CREAM("ice_cream", "Ice Cream Van", CarCategory.VAN_AND_BUS,
            75, 18, 36, 2, 4, 2, 1, 13, 58, 11, 73,
            new int[][] {{10, 10, 27}, {26, 10, 27}},
            new int[] {28, 47, 65, 60, 47}),
    MINIBUS("minibus", "Minibus", CarCategory.VAN_AND_BUS,
            85, 18, 36, 2, 4, 2, 1, 15, 64, 11, 83,
            new int[][] {{10, 10, 26}, {26, 10, 26}, {10, 10, 40}, {26, 10, 40}, {10, 10, 54}, {26, 10, 54}, {10, 10, 68}, {26, 10, 68}},
            new int[] {35, 45, 45, 45, 45, 45}),
    SCHOOL_BUS("school_bus", "School Bus", CarCategory.VAN_AND_BUS,
            117, 20, 40, 2, 4, 2, 1, 26, 92, 11, 115,
            new int[][] {{10, 10, 36}, {30, 10, 36}, {10, 10, 50}, {30, 10, 50}, {10, 10, 64}, {30, 10, 64}, {10, 10, 78}, {30, 10, 78}, {10, 10, 96}, {30, 10, 96}},
            new int[] {22, 49, 47, 47, 47, 47, 49}),
    CITY_BUS("city_bus", "City Bus", CarCategory.VAN_AND_BUS,
            117, 20, 40, 2, 4, 1, 1, 22, 90, 9, 115,
            new int[][] {{10, 10, 28}, {30, 10, 28}, {10, 10, 44}, {30, 10, 44}, {10, 10, 60}, {30, 10, 60}, {10, 10, 76}, {30, 10, 76}, {10, 10, 94}, {30, 10, 94}},
            new int[] {55, 51, 51, 53, 53, 51, 51}),
    COACH("coach", "Coach", CarCategory.VAN_AND_BUS,
            125, 20, 40, 0, 4, 3, 2, 24, 110, 17, 123,
            new int[][] {{10, 10, 30}, {30, 10, 30}, {10, 10, 46}, {30, 10, 46}, {10, 10, 62}, {30, 10, 62}, {10, 10, 78}, {30, 10, 78}, {10, 10, 100}, {30, 10, 100}},
            new int[] {53, 53, 56, 56, 56, 53, 53}),
    DOUBLE_DECKER("double_decker", "Double-Decker Bus", CarCategory.VAN_AND_BUS,
            109, 20, 40, 2, 4, 1, 1, 22, 82, 9, 107,
            new int[][] {{10, 10, 28}, {30, 10, 28}, {11, 49, 30}, {29, 49, 30}, {10, 10, 44}, {30, 10, 44}, {11, 49, 46}, {29, 49, 46}, {10, 10, 60}, {30, 10, 60}, {11, 49, 62}, {29, 49, 62}, {10, 10, 76}, {30, 10, 76}, {11, 49, 78}, {29, 49, 78}},
            new int[] {62, 62, 62, 62, 62, 62}),
    BOX_TRUCK("box_truck", "Box Truck", CarCategory.TRUCK,
            94, 20, 40, 2, 4, 3, 2, 16, 73, 6, 94,
            new int[][] {{10, 14, 22}, {30, 14, 22}},
            new int[] {47, 52, 52, 52, 52}),
    FLATBED("flatbed", "Flatbed Truck", CarCategory.TRUCK,
            96, 20, 40, 0, 4, 3, 2, 16, 79, 6, 96,
            new int[][] {{10, 14, 22}, {30, 14, 22}},
            new int[] {47, 47, 42, 42, 42, 42}),
    DUMP_TRUCK("dump_truck", "Dump Truck", CarCategory.TRUCK,
            94, 20, 40, 0, 4, 3, 2, 16, 77, 6, 94,
            new int[][] {{10, 14, 22}, {30, 14, 22}},
            new int[] {47, 47, 41, 41, 40}),
    TANKER("tanker", "Tanker", CarCategory.TRUCK,
            100, 20, 40, 0, 4, 1, 1, 16, 83, 6, 100,
            new int[][] {{10, 14, 22}, {30, 14, 22}},
            new int[] {47, 47, 52, 52, 52, 52}),
    FIRE_TRUCK("fire_truck", "Fire Truck", CarCategory.TRUCK,
            109, 20, 40, 0, 4, 3, 1, 17, 93, 6, 108,
            new int[][] {{10, 14, 17}, {30, 14, 17}, {10, 14, 28}, {30, 14, 28}},
            new int[] {51, 52, 54, 55, 57, 58}),
    TOW_TRUCK("tow_truck", "Tow Truck", CarCategory.TRUCK,
            94, 20, 40, 2, 4, 2, 1, 16, 65, 6, 88,
            new int[][] {{10, 14, 22}, {30, 14, 22}},
            new int[] {50, 47, 53, 50, 46}),
    GARBAGE_TRUCK("garbage_truck", "Garbage Truck", CarCategory.TRUCK,
            100, 20, 40, 0, 4, 3, 2, 16, 85, 6, 100,
            new int[][] {{10, 14, 22}, {30, 14, 22}},
            new int[] {48, 48, 54, 54, 54, 50}),
    CEMENT_MIXER("cement_mixer", "Cement Mixer", CarCategory.TRUCK,
            103, 20, 40, 0, 4, 1, 1, 16, 85, 6, 100,
            new int[][] {{10, 14, 22}, {30, 14, 22}},
            new int[] {45, 45, 52, 55, 55, 53}),
    TRACTOR("tractor", "Tractor", CarCategory.TRUCK,
            67, 18, 46, 2, 4, 1, 1, 9, 47, 12, 67,
            new int[][] {{18, 18, 46}},
            new int[] {26, 51, 53, 53}),
    SEMI_TRACTOR("semi_tractor", "Semi Tractor", CarCategory.TRUCK,
            92, 20, 40, 0, 4, 2, 1, 13, 82, 6, 90,
            new int[][] {{10, 14, 34}, {30, 14, 34}},
            new int[] {24, 54, 58, 23, 23});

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

    CarBody(String id, String title, CarCategory category, int length, int centreX, int width, int lift, int wheels,
            int maxStorage, int rowsPerLevel, int frontAxleZ, int rearAxleZ, int plateY, int plateZ,
            int[][] seats, int[] rowHeights) {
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
