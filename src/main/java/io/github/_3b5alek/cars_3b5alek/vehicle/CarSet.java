package io.github._3b5alek.cars_3b5alek.vehicle;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

/**
 * The ready-made forms every vehicle is offered in. A new body gets all of them by itself.
 */
public enum CarSet {
    STANDARD, SPEED, OFFROAD;

    /** Arguments of CarBuild: body, wheels, engine, turbo, spoiler, panels, storage, gearbox. */
    public CarBuild build(CarBody body) {
        return switch (this) {
            case STANDARD -> CarBuild.basic(body);
            case SPEED -> new CarBuild(body, 1, 3, 3, 3, 3, 0, 3);
            case OFFROAD -> new CarBuild(body, CarBuild.OFFROAD, 2, 0, 0, 0, body.maxStorage, 2);
        };
    }

    /** The set a car is exactly, or null if its parts have been mixed. */
    public static @Nullable CarSet of(CarBuild build) {
        for (CarSet set : values()) {
            if (set.build(build.body()).equals(build)) {
                return set;
            }
        }
        return null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
