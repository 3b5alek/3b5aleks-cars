package io.github._3b5alek.cars_3b5alek.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;

/**
 * How parts change driving, read from data/cars_3b5alek/car_stats/default.json (a data pack can
 * replace it). Speeds are blocks per tick, 20 ticks a second. A "slide" is how much sideways
 * sliding survives each tick, so lower grips harder. Lists are indexed by part level.
 */
public record CarStats(double roadSpeed, double otherSpeed, double reverseSpeed, double acceleration,
        Map<String, Double> bodyAcceleration, List<Double> engineSpeed, List<Double> gearboxSpeed,
        List<Double> turboAcceleration, List<Double> panelAcceleration, List<Double> panelDamage,
        List<Double> spoilerSlide, double spoilerFromSpeed, List<Wheel> wheels) {

    public record Wheel(double roadSlide, double otherSlide, double otherSpeed) {
        static final Codec<Wheel> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.fieldOf("road_slide").forGetter(Wheel::roadSlide),
                Codec.DOUBLE.fieldOf("other_slide").forGetter(Wheel::otherSlide),
                Codec.DOUBLE.fieldOf("other_speed").forGetter(Wheel::otherSpeed)
        ).apply(i, Wheel::new));
    }

    /** What one particular car can do. */
    public record Tuning(double roadSpeed, double otherSpeed, double reverseSpeed, double acceleration,
            double roadSlide, double otherSlide, double spoilerSlide, double spoilerFromSpeed, double damage) {
    }

    private static Codec<List<Double>> levels(int count) {
        return Codec.DOUBLE.listOf(count, count);
    }

    public static final Codec<CarStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("road_speed").forGetter(CarStats::roadSpeed),
            Codec.DOUBLE.fieldOf("other_speed").forGetter(CarStats::otherSpeed),
            Codec.DOUBLE.fieldOf("reverse_speed").forGetter(CarStats::reverseSpeed),
            Codec.DOUBLE.fieldOf("acceleration").forGetter(CarStats::acceleration),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("body_acceleration").forGetter(CarStats::bodyAcceleration),
            levels(3).fieldOf("engine_speed").forGetter(CarStats::engineSpeed),
            levels(3).fieldOf("gearbox_speed").forGetter(CarStats::gearboxSpeed),
            levels(4).fieldOf("turbo_acceleration").forGetter(CarStats::turboAcceleration),
            levels(4).fieldOf("panel_acceleration").forGetter(CarStats::panelAcceleration),
            levels(4).fieldOf("panel_damage").forGetter(CarStats::panelDamage),
            levels(4).fieldOf("spoiler_slide").forGetter(CarStats::spoilerSlide),
            Codec.DOUBLE.fieldOf("spoiler_from_speed").forGetter(CarStats::spoilerFromSpeed),
            Wheel.CODEC.listOf(3, 3).fieldOf("wheels").forGetter(CarStats::wheels)
    ).apply(i, CarStats::new));

    /** Used only if the data file is missing or broken: every part the same. */
    static final CarStats PLAIN = new CarStats(0.70, 0.35, 0.15, 0.012, Map.of(),
            flat(3), flat(3), flat(4), flat(4), flat(4), flat(4), 0.4,
            List.of(new Wheel(0.45, 0.70, 1), new Wheel(0.45, 0.70, 1), new Wheel(0.45, 0.70, 1)));

    private static List<Double> flat(int count) {
        return java.util.Collections.nCopies(count, 1.0);
    }

    public Tuning tune(CarBuild build) {
        Wheel wheel = wheels.get(build.wheels());
        double speed = engineSpeed.get(build.engine() - 1) * gearboxSpeed.get(build.gearbox() - 1);
        double pull = acceleration * bodyAcceleration.getOrDefault(build.body().id, 1.0)
                * turboAcceleration.get(build.turbo()) * panelAcceleration.get(build.panels());
        return new Tuning(roadSpeed * speed, otherSpeed * speed * wheel.otherSpeed(), reverseSpeed, pull,
                wheel.roadSlide(), wheel.otherSlide(), spoilerSlide.get(build.spoiler()), spoilerFromSpeed,
                panelDamage.get(build.panels()));
    }
}
