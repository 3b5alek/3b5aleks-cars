package io.github._3b5alek.cars_3b5alek.vehicle;

import java.util.Locale;

/** The groups vehicles are shown in. Empty ones are left out of the creative tab. */
public enum CarCategory {
    MOTORBIKE, SMALL, FAST, OFFROAD, VAN_AND_BUS, TRUCK;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
