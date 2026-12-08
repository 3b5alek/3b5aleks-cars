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
    FRAME_SCOOTER(Slot.FRAME, CarBody.SCOOTER.ordinal()),
    FRAME_STREET_BIKE(Slot.FRAME, CarBody.STREET_BIKE.ordinal()),
    FRAME_SPORT_BIKE(Slot.FRAME, CarBody.SPORT_BIKE.ordinal()),
    FRAME_CHOPPER(Slot.FRAME, CarBody.CHOPPER.ordinal()),
    FRAME_DIRT_BIKE(Slot.FRAME, CarBody.DIRT_BIKE.ordinal()),
    FRAME_TOURING_BIKE(Slot.FRAME, CarBody.TOURING_BIKE.ordinal()),
    FRAME_QUAD(Slot.FRAME, CarBody.QUAD.ordinal()),
    FRAME_ELECTRIC_BIKE(Slot.FRAME, CarBody.ELECTRIC_BIKE.ordinal()),
    FRAME_CITY_MINI(Slot.FRAME, CarBody.CITY_MINI.ordinal()),
    FRAME_HOT_HATCH(Slot.FRAME, CarBody.HOT_HATCH.ordinal()),
    FRAME_ESTATE(Slot.FRAME, CarBody.ESTATE.ordinal()),
    FRAME_TAXI(Slot.FRAME, CarBody.TAXI.ordinal()),
    FRAME_POLICE(Slot.FRAME, CarBody.POLICE.ordinal()),
    FRAME_MUSCLE(Slot.FRAME, CarBody.MUSCLE.ordinal()),
    FRAME_GRAND_TOURER(Slot.FRAME, CarBody.GRAND_TOURER.ordinal()),
    FRAME_SUPERCAR(Slot.FRAME, CarBody.SUPERCAR.ordinal()),
    FRAME_HYPERCAR(Slot.FRAME, CarBody.HYPERCAR.ordinal()),
    FRAME_RALLY(Slot.FRAME, CarBody.RALLY.ordinal()),
    FRAME_DRAG(Slot.FRAME, CarBody.DRAG.ordinal()),
    FRAME_FORMULA(Slot.FRAME, CarBody.FORMULA.ordinal()),
    FRAME_ELECTRIC_SPORTS(Slot.FRAME, CarBody.ELECTRIC_SPORTS.ordinal()),
    FRAME_COMPACT_SUV(Slot.FRAME, CarBody.COMPACT_SUV.ordinal()),
    FRAME_LARGE_SUV(Slot.FRAME, CarBody.LARGE_SUV.ordinal()),
    FRAME_JEEP(Slot.FRAME, CarBody.JEEP.ordinal()),
    FRAME_PICKUP(Slot.FRAME, CarBody.PICKUP.ordinal()),
    FRAME_DOUBLE_CAB(Slot.FRAME, CarBody.DOUBLE_CAB.ordinal()),
    FRAME_BUGGY(Slot.FRAME, CarBody.BUGGY.ordinal()),
    FRAME_MONSTER(Slot.FRAME, CarBody.MONSTER.ordinal()),
    FRAME_SAFARI(Slot.FRAME, CarBody.SAFARI.ordinal()),
    FRAME_SMALL_VAN(Slot.FRAME, CarBody.SMALL_VAN.ordinal()),
    FRAME_CARGO_VAN(Slot.FRAME, CarBody.CARGO_VAN.ordinal()),
    FRAME_CAMPER(Slot.FRAME, CarBody.CAMPER.ordinal()),
    FRAME_AMBULANCE(Slot.FRAME, CarBody.AMBULANCE.ordinal()),
    FRAME_ICE_CREAM(Slot.FRAME, CarBody.ICE_CREAM.ordinal()),
    FRAME_MINIBUS(Slot.FRAME, CarBody.MINIBUS.ordinal()),
    FRAME_SCHOOL_BUS(Slot.FRAME, CarBody.SCHOOL_BUS.ordinal()),
    FRAME_CITY_BUS(Slot.FRAME, CarBody.CITY_BUS.ordinal()),
    FRAME_COACH(Slot.FRAME, CarBody.COACH.ordinal()),
    FRAME_DOUBLE_DECKER(Slot.FRAME, CarBody.DOUBLE_DECKER.ordinal()),
    FRAME_BOX_TRUCK(Slot.FRAME, CarBody.BOX_TRUCK.ordinal()),
    FRAME_FLATBED(Slot.FRAME, CarBody.FLATBED.ordinal()),
    FRAME_DUMP_TRUCK(Slot.FRAME, CarBody.DUMP_TRUCK.ordinal()),
    FRAME_TANKER(Slot.FRAME, CarBody.TANKER.ordinal()),
    FRAME_FIRE_TRUCK(Slot.FRAME, CarBody.FIRE_TRUCK.ordinal()),
    FRAME_TOW_TRUCK(Slot.FRAME, CarBody.TOW_TRUCK.ordinal()),
    FRAME_GARBAGE_TRUCK(Slot.FRAME, CarBody.GARBAGE_TRUCK.ordinal()),
    FRAME_CEMENT_MIXER(Slot.FRAME, CarBody.CEMENT_MIXER.ordinal()),
    FRAME_TRACTOR(Slot.FRAME, CarBody.TRACTOR.ordinal()),
    FRAME_SEMI_TRACTOR(Slot.FRAME, CarBody.SEMI_TRACTOR.ordinal()),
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
