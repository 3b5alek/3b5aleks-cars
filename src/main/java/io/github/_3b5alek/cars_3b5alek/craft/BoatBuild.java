package io.github._3b5alek.cars_3b5alek.craft;

/**
 * What a boat is fitted with, as levels from 0 (none) to 3. A rowing boat's "engine" 1 is its oars.
 * Saved and sent as one number, two bits each.
 */
public record BoatBuild(int engine, int propeller, int rudder, int plating, int tank, int hold) {
    public BoatBuild {
        engine = Math.clamp(engine, 0, 3);
        propeller = Math.clamp(propeller, 0, 3);
        rudder = Math.clamp(rudder, 0, 3);
        plating = Math.clamp(plating, 0, 3);
        tank = Math.clamp(tank, 0, 3);
        hold = Math.clamp(hold, 0, 3);
    }

    /** The cheapest boat that runs: what a boat item with nothing written on it is. */
    public static BoatBuild stock(BoatType type) {
        return type.rowed() ? new BoatBuild(1, 0, 0, 0, 0, 0) : new BoatBuild(1, 1, 1, 0, 1, 0);
    }

    public int pack() {
        return engine | propeller << 2 | rudder << 4 | plating << 6 | tank << 8 | hold << 10;
    }

    public static BoatBuild unpack(int value) {
        return new BoatBuild(value & 3, value >> 2 & 3, value >> 4 & 3, value >> 6 & 3, value >> 8 & 3,
                value >> 10 & 3);
    }

    /** The level in a slot of the boatyard; the hull is not part of a build. */
    public int level(BoatPartKind.Slot slot) {
        return switch (slot) {
            case HULL -> 1;
            case ENGINE -> engine;
            case PROPELLER -> propeller;
            case RUDDER -> rudder;
            case PLATING -> plating;
            case TANK -> tank;
            case HOLD -> hold;
        };
    }

    /** Whether everything the boat cannot do without is there. */
    public boolean runs(BoatType type) {
        return type.rowed() ? engine > 0 : engine > 0 && propeller > 0 && rudder > 0 && tank > 0;
    }
}
