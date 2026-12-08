package io.github._3b5alek.cars_3b5alek.fuel;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;

/**
 * Fuel numbers, read from data/cars_3b5alek/car_fuel/default.json. One unit is what a plain car
 * burns in one tick with a pedal held, so 120000 is 100 minutes of driving.
 *
 * @param capacity what each tank level holds
 * @param engineUse and turboUse and bodyUse multiply the use
 * @param emptySpeed the speed an empty car can still crawl at, in blocks per tick
 * @param canSize what a full jerry can holds
 * @param crudeYield fuel from one can of crude oil
 * @param bambooYield fuel from one bamboo
 */
public record FuelStats(List<Integer> capacity, List<Double> engineUse, List<Double> turboUse,
        Map<String, Double> bodyUse, double emptySpeed, int canSize, int crudeYield, int bambooYield) {

    public static final Codec<FuelStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, Integer.MAX_VALUE).listOf(3, 3).fieldOf("capacity").forGetter(FuelStats::capacity),
            Codec.DOUBLE.listOf(3, 3).fieldOf("engine_use").forGetter(FuelStats::engineUse),
            Codec.DOUBLE.listOf(4, 4).fieldOf("turbo_use").forGetter(FuelStats::turboUse),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("body_use").forGetter(FuelStats::bodyUse),
            Codec.DOUBLE.fieldOf("empty_speed").forGetter(FuelStats::emptySpeed),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("can_size").forGetter(FuelStats::canSize),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("crude_yield").forGetter(FuelStats::crudeYield),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("bamboo_yield").forGetter(FuelStats::bambooYield)
    ).apply(i, FuelStats::new));

    /** Used only if the data file is missing or broken. */
    static final FuelStats PLAIN = new FuelStats(List.of(120000, 180000, 240000), List.of(1.0, 1.0, 1.0),
            List.of(1.0, 1.0, 1.0, 1.0), Map.of(), 0.1, 30000, 30000, 1000);

    public int capacity(CarBuild build) {
        return capacity.get(build.tank() - 1);
    }

    /** What is really in the tank: "full" and anything over the top become the capacity. */
    public int level(CarBuild build, int fuel) {
        return fuel == CarExtras.FULL ? capacity(build) : Math.min(fuel, capacity(build));
    }

    /** Units burnt in one tick with a pedal held. */
    public double use(CarBuild build) {
        return engineUse.get(build.engine() - 1) * turboUse.get(build.turbo())
                * bodyUse.getOrDefault(build.body().id, 1.0);
    }

    public int percent(CarBuild build, int fuel) {
        int in = level(build, fuel);
        // Never shows empty while there is a drop left.
        return in == 0 ? 0 : Math.max(1, (int) (100L * in / capacity(build)));
    }
}
