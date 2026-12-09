package io.github._3b5alek.cars_3b5alek.craft;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Every boat part item. The name in lower case is the item's id. */
public enum BoatPartKind {
    // The hulls come first, in the order of BoatType.
    HULL_ROWBOAT(BoatType.ROWBOAT),
    HULL_JET_SKI(BoatType.JET_SKI),
    HULL_SPEEDBOAT(BoatType.SPEEDBOAT),
    HULL_FISHING_BOAT(BoatType.FISHING_BOAT),
    HULL_PONTOON(BoatType.PONTOON),
    HULL_PATROL_BOAT(BoatType.PATROL_BOAT),
    HULL_CABIN_CRUISER(BoatType.CABIN_CRUISER),
    HULL_TUGBOAT(BoatType.TUGBOAT),
    HULL_YACHT(BoatType.YACHT),
    OARS(Slot.ENGINE, 1, "Oars"),
    BOAT_ENGINE_1(Slot.ENGINE, 1, "Boat Engine I"),
    BOAT_ENGINE_2(Slot.ENGINE, 2, "Boat Engine II"),
    BOAT_ENGINE_3(Slot.ENGINE, 3, "Boat Engine III"),
    PROPELLER_1(Slot.PROPELLER, 1, "Propeller I"),
    PROPELLER_2(Slot.PROPELLER, 2, "Propeller II"),
    PROPELLER_3(Slot.PROPELLER, 3, "Propeller III"),
    RUDDER_1(Slot.RUDDER, 1, "Rudder I"),
    RUDDER_2(Slot.RUDDER, 2, "Rudder II"),
    RUDDER_3(Slot.RUDDER, 3, "Rudder III"),
    HULL_PLATING_1(Slot.PLATING, 1, "Hull Plating I"),
    HULL_PLATING_2(Slot.PLATING, 2, "Hull Plating II"),
    HULL_PLATING_3(Slot.PLATING, 3, "Hull Plating III"),
    MARINE_TANK_1(Slot.TANK, 1, "Marine Tank I"),
    MARINE_TANK_2(Slot.TANK, 2, "Marine Tank II"),
    MARINE_TANK_3(Slot.TANK, 3, "Marine Tank III"),
    CARGO_HOLD_1(Slot.HOLD, 1, "Cargo Hold I"),
    CARGO_HOLD_2(Slot.HOLD, 2, "Cargo Hold II"),
    CARGO_HOLD_3(Slot.HOLD, 3, "Cargo Hold III");

    /** The boatyard's places, in the order of its slots. */
    public enum Slot {
        HULL, ENGINE, PROPELLER, RUDDER, PLATING, TANK, HOLD
    }

    public final Slot slot;
    public final int level;
    public final String title;
    /** The boat a hull builds; null for other parts. */
    public final @Nullable BoatType hull;

    BoatPartKind(BoatType hull) {
        this.slot = Slot.HULL;
        this.level = 1;
        this.title = hull.title + " Hull";
        this.hull = hull;
    }

    BoatPartKind(Slot slot, int level, String title) {
        this.slot = slot;
        this.level = level;
        this.title = title;
        this.hull = null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static BoatPartKind hullOf(BoatType type) {
        return values()[type.ordinal()];
    }

    /** The part for a level of a slot on this boat, or null for level 0. */
    public static @Nullable BoatPartKind of(BoatType type, Slot slot, int level) {
        if (slot == Slot.HULL) {
            return hullOf(type);
        }
        for (BoatPartKind kind : values()) {
            if (kind.slot == slot && kind.level == level && kind.fits(type)) {
                return kind;
            }
        }
        return null;
    }

    /** Whether this part goes on that boat at all. */
    public boolean fits(BoatType type) {
        return switch (slot) {
            case HULL -> hull == type;
            case ENGINE -> (this == OARS) == type.rowed();
            case PROPELLER, RUDDER, TANK -> !type.rowed();
            case PLATING -> true;
            case HOLD -> level <= type.maxHold;
        };
    }
}
