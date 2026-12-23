package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * Vehicles that are no longer in the mod, and what the ones already in a world become. Their numbers
 * stay taken, so that no other vehicle ever turns up in their place.
 */
public enum RetiredVehicle {
    ELECTRIC_BIKE(11, "electric_bike", CarBody.STREET_BIKE),
    // The boot is as big, so nothing in it is lost.
    ELECTRIC_SPORTS(24, "electric_sports", CarBody.GRAND_TOURER);

    public final int number;
    public final String id;
    public final CarBody replacement;

    RetiredVehicle(int number, String id, CarBody replacement) {
        this.number = number;
        this.id = id;
        this.replacement = replacement;
    }

    /** The name something saved about a vehicle goes by now: "frame_electric_bike" gives "frame_street_bike". */
    public static String renamed(String name) {
        for (RetiredVehicle retired : values()) {
            if (name.contains(retired.id)) {
                return name.replace(retired.id, retired.replacement.id);
            }
        }
        return name;
    }
}
