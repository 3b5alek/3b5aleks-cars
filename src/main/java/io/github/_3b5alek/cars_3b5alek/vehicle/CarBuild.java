package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * What one car is made of. Saved and sent as a single number, two to four bits per choice;
 * zero is a plain roadster, which is what cars saved before there were choices become.
 *
 * wheels: 0 basic, 1 sports, 2 off-road. engine: 1 to 3. turbo, spoiler, panels: 0 (none) to 3.
 * storage: 0 (none) to the body's maximum. gearbox: 1 to 3, hidden inside the car.
 * tank: 1 to 3, how much fuel fits; also hidden.
 */
public record CarBuild(CarBody body, int wheels, int engine, int turbo, int spoiler, int panels, int storage,
        int gearbox, int tank) {
    public static final int OFFROAD = 2;
    public CarBuild {
        wheels = Math.clamp(wheels, 0, OFFROAD);
        engine = Math.clamp(engine, 1, 3);
        turbo = Math.clamp(turbo, 0, 3);
        spoiler = Math.clamp(spoiler, 0, 3);
        panels = Math.clamp(panels, 0, 3);
        storage = Math.clamp(storage, 0, body.maxStorage);
        gearbox = Math.clamp(gearbox, 1, 3);
        tank = Math.clamp(tank, 1, 3);
    }

    /** With the first fuel tank. */
    public CarBuild(CarBody body, int wheels, int engine, int turbo, int spoiler, int panels, int storage,
            int gearbox) {
        this(body, wheels, engine, turbo, spoiler, panels, storage, gearbox, 1);
    }

    /** With the basic gearbox. */
    public CarBuild(CarBody body, int wheels, int engine, int turbo, int spoiler, int panels, int storage) {
        this(body, wheels, engine, turbo, spoiler, panels, storage, 1);
    }

    /** The same car as far as the eye can tell, for remembering models. */
    public CarBuild looks() {
        return new CarBuild(body, wheels, engine, turbo, spoiler, panels, storage);
    }

    public static CarBuild basic(CarBody body) {
        return new CarBuild(body, 0, 1, 0, 0, 0, 0);
    }

    public static CarBuild unpack(int packed) {
        CarBody[] bodies = CarBody.values();
        // Bits 0 to 3 hold the body's number as they did with five bodies; bits 20 to 23 the rest of it.
        int body = packed & 15 | (packed >> 20 & 15) << 4;
        return new CarBuild(bodies[body < bodies.length ? body : 0], packed >> 4 & 3, (packed >> 6 & 3) + 1,
                packed >> 8 & 3, packed >> 10 & 3, packed >> 12 & 3, packed >> 14 & 3,
                (packed >> 16 & 3) + 1, (packed >> 18 & 3) + 1);
    }

    public int pack() {
        return body.ordinal() & 15 | (body.ordinal() >> 4) << 20 | wheels << 4 | (engine - 1) << 6 | turbo << 8 | spoiler << 10 | panels << 12
                | storage << 14 | (gearbox - 1) << 16 | (tank - 1) << 18;
    }

    public int lift() {
        return wheels == OFFROAD ? body.lift : 0;
    }
}
