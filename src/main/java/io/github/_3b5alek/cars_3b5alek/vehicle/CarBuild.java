package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * What one car is made of. Saved and sent as a single number, two to four bits per choice;
 * zero is a plain roadster, which is what cars saved before there were choices become.
 *
 * wheels: 0 basic, 1 sports, 2 off-road. engine: 1 to 3. turbo, spoiler, panels: 0 (none) to 3.
 * storage: 0 (none) to the body's maximum.
 */
public record CarBuild(CarBody body, int wheels, int engine, int turbo, int spoiler, int panels, int storage) {
    public static final int OFFROAD = 2;
    /** How far off-road wheels raise the body, in sixteenths of a block. */
    private static final int OFFROAD_LIFT = 5;

    public CarBuild {
        wheels = Math.clamp(wheels, 0, OFFROAD);
        engine = Math.clamp(engine, 1, 3);
        turbo = Math.clamp(turbo, 0, 3);
        spoiler = Math.clamp(spoiler, 0, 3);
        panels = Math.clamp(panels, 0, 3);
        storage = Math.clamp(storage, 0, body.maxStorage);
    }

    public static CarBuild basic(CarBody body) {
        return new CarBuild(body, 0, 1, 0, 0, 0, 0);
    }

    public static CarBuild unpack(int packed) {
        CarBody[] bodies = CarBody.values();
        int body = packed & 15;
        return new CarBuild(bodies[body < bodies.length ? body : 0], packed >> 4 & 3, (packed >> 6 & 3) + 1,
                packed >> 8 & 3, packed >> 10 & 3, packed >> 12 & 3, packed >> 14 & 3);
    }

    public int pack() {
        return body.ordinal() | wheels << 4 | (engine - 1) << 6 | turbo << 8 | spoiler << 10 | panels << 12
                | storage << 14;
    }

    public int lift() {
        return wheels == OFFROAD ? OFFROAD_LIFT : 0;
    }
}
