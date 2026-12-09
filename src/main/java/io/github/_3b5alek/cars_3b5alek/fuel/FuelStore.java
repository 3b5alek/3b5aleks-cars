package io.github._3b5alek.cars_3b5alek.fuel;

/** Something fuel can be piped into: a station or a storage tank. */
public interface FuelStore {
    /** Pours fuel in; returns how much fitted. */
    int add(int offered);

    int stored();

    /** Stations are where cars fill up, so tanks send their fuel on to them. */
    boolean isStation();
}
