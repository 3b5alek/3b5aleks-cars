package io.github._3b5alek.cars_3b5alek.fuel;

import net.minecraft.world.phys.Vec3;

/** A vehicle with a tank: what the fuel station and the dial work on. */
public interface Fueled {
    /** False for what has no tank, such as a trailer. */
    default boolean usesFuel() {
        return true;
    }

    /** Pours fuel in; returns how much fitted. */
    int addFuel(int offered);

    int getFuelPercent();

    /** How much a full tank holds, in the same units as addFuel. */
    int fuelCapacity();

    /** How far the vehicle is from a hose at this point. */
    double distanceFromHose(Vec3 from);
}
