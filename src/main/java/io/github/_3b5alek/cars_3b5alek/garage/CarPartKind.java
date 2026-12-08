package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import java.util.Locale;

/** Every part item there is. The id is the item's name in the game. */
public enum CarPartKind {
    FRAME_ROADSTER(Slot.FRAME, CarBody.ROADSTER.ordinal()),
    FRAME_HATCHBACK(Slot.FRAME, CarBody.HATCHBACK.ordinal()),
    FRAME_SEDAN(Slot.FRAME, CarBody.SEDAN.ordinal()),
    FRAME_COUPE(Slot.FRAME, CarBody.COUPE.ordinal()),
    FRAME_CLASSIC(Slot.FRAME, CarBody.CLASSIC.ordinal()),
    ENGINE_1(Slot.ENGINE, 1),
    ENGINE_2(Slot.ENGINE, 2),
    ENGINE_3(Slot.ENGINE, 3),
    GEARBOX_1(Slot.GEARBOX, 1),
    GEARBOX_2(Slot.GEARBOX, 2),
    GEARBOX_3(Slot.GEARBOX, 3),
    FUEL_TANK(Slot.TANK, 0),
    FUEL_TANK_2(Slot.TANK, 1),
    FUEL_TANK_3(Slot.TANK, 2),
    CAR_SEATS(Slot.SEATS, 0),
    STEEL_PANELS(Slot.PANELS, 0),
    LIGHT_PANELS_1(Slot.PANELS, 1),
    LIGHT_PANELS_2(Slot.PANELS, 2),
    LIGHT_PANELS_3(Slot.PANELS, 3),
    CAR_GLASS(Slot.GLASS, 0),
    CAR_LIGHTS(Slot.LIGHTS, 0),
    BASIC_WHEEL(Slot.WHEEL, 0),
    SPORTS_WHEEL(Slot.WHEEL, 1),
    OFFROAD_WHEEL(Slot.WHEEL, 2),
    TURBO_1(Slot.TURBO, 1),
    TURBO_2(Slot.TURBO, 2),
    TURBO_3(Slot.TURBO, 3),
    SPOILER_1(Slot.SPOILER, 1),
    SPOILER_2(Slot.SPOILER, 2),
    SPOILER_3(Slot.SPOILER, 3),
    STORAGE_1(Slot.STORAGE, 1),
    STORAGE_2(Slot.STORAGE, 2),
    STORAGE_3(Slot.STORAGE, 3);

    /** A place in the car. Each takes one item, except the wheels, which take four. */
    public enum Slot {
        FRAME(1, true), ENGINE(1, true), GEARBOX(1, true), TANK(1, true), SEATS(1, true), PANELS(1, true),
        GLASS(1, true), LIGHTS(1, true), WHEEL(4, true), TURBO(1, false), SPOILER(1, false), STORAGE(1, false);

        public final int count;
        public final boolean needed;

        Slot(int count, boolean needed) {
            this.count = count;
            this.needed = needed;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final Slot slot;
    /** The body, quality level or wheel type, depending on the slot. */
    public final int value;

    CarPartKind(Slot slot, int value) {
        this.slot = slot;
        this.value = value;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
