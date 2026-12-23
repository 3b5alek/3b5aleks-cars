package io.github._3b5alek.cars_3b5alek.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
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
        List<Double> spoilerSlide, double spoilerFromSpeed, List<Wheel> wheels, double hitMinSpeed, double hitDamage,
        double fallLimit, Map<String, Double> bodySpeed, Map<String, Double> bodyGrip,
        Map<String, Double> bodyToughness) {

    public record Wheel(double roadSlide, double otherSlide, double otherSpeed) {
        static final Codec<Wheel> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.fieldOf("road_slide").forGetter(Wheel::roadSlide),
                Codec.DOUBLE.fieldOf("other_slide").forGetter(Wheel::otherSlide),
                Codec.DOUBLE.fieldOf("other_speed").forGetter(Wheel::otherSpeed)
        ).apply(i, Wheel::new));
    }

    /** What one particular car can do. */
    public record Tuning(double roadSpeed, double otherSpeed, double reverseSpeed, double acceleration,
            double roadSlide, double otherSlide, double spoilerSlide, double spoilerFromSpeed, double damage,
            double grip) {
        /** The same car with an empty tank: it can only creep. */
        Tuning crawling(double speed) {
            return new Tuning(speed, speed, speed, acceleration, roadSlide, otherSlide, spoilerSlide,
                    spoilerFromSpeed, damage, grip);
        }

        /** The same car on worn tyres or a slippery road: it brakes, turns and holds the road only this well. */
        Tuning gripping(double share, double speed) {
            return new Tuning(roadSpeed * speed, otherSpeed * speed, reverseSpeed, acceleration, slipping(roadSlide, share),
                    slipping(otherSlide, share), spoilerSlide, spoilerFromSpeed, damage, grip * share);
        }

        private static double slipping(double slide, double share) {
            return 1 - (1 - slide) * share;
        }
    }

    private static Codec<List<Double>> levels(int count) {
        return Codec.DOUBLE.listOf(count, count);
    }

    public static final Codec<CarStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("road_speed").forGetter(CarStats::roadSpeed),
            Codec.DOUBLE.fieldOf("other_speed").forGetter(CarStats::otherSpeed),
            Codec.DOUBLE.fieldOf("reverse_speed").forGetter(CarStats::reverseSpeed),
            Codec.DOUBLE.fieldOf("acceleration").forGetter(CarStats::acceleration),
            BodyNumbers.CODEC.forGetter(stats -> new BodyNumbers(stats.bodySpeed(), stats.bodyAcceleration(),
                    stats.bodyGrip(), stats.bodyToughness())),
            levels(3).fieldOf("engine_speed").forGetter(CarStats::engineSpeed),
            levels(3).fieldOf("gearbox_speed").forGetter(CarStats::gearboxSpeed),
            levels(4).fieldOf("turbo_acceleration").forGetter(CarStats::turboAcceleration),
            levels(4).fieldOf("panel_acceleration").forGetter(CarStats::panelAcceleration),
            levels(4).fieldOf("panel_damage").forGetter(CarStats::panelDamage),
            levels(4).fieldOf("spoiler_slide").forGetter(CarStats::spoilerSlide),
            Codec.DOUBLE.fieldOf("spoiler_from_speed").forGetter(CarStats::spoilerFromSpeed),
            Wheel.CODEC.listOf(3, 4).fieldOf("wheels").forGetter(CarStats::wheels),
            // Hitting: below this speed nothing is hurt; above it, damage is speed times this.
            Codec.DOUBLE.optionalFieldOf("hit_min_speed", 0.15).forGetter(CarStats::hitMinSpeed),
            Codec.DOUBLE.optionalFieldOf("hit_damage", 14.0).forGetter(CarStats::hitDamage),
            // A drop of more than this many blocks takes the car apart.
            Codec.DOUBLE.optionalFieldOf("fall_limit", 6.0).forGetter(CarStats::fallLimit)
    ).apply(i, (road, other, reverse, pull, bodies, engine, gearbox, turbo, panelPull, panelDamage, slide, slideFrom,
            wheels, hitSpeed, hitDamage, fall) -> new CarStats(road, other, reverse, pull, bodies.acceleration(), engine,
            gearbox, turbo, panelPull, panelDamage, slide, slideFrom, wheels, hitSpeed, hitDamage, fall,
            bodies.speed(), bodies.grip(), bodies.toughness())));

    /**
     * The per-body tables, read side by side from the same file. Grip divides how much a body slides and
     * toughness divides the damage it takes; a body missing from a table gets 1.
     */
    private record BodyNumbers(Map<String, Double> speed, Map<String, Double> acceleration, Map<String, Double> grip,
            Map<String, Double> toughness) {
        static final MapCodec<BodyNumbers> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("body_speed", Map.of())
                        .forGetter(BodyNumbers::speed),
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("body_acceleration")
                        .forGetter(BodyNumbers::acceleration),
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("body_grip", Map.of())
                        .forGetter(BodyNumbers::grip),
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("body_toughness", Map.of())
                        .forGetter(BodyNumbers::toughness)
        ).apply(i, BodyNumbers::new));
    }

    /** Used only if the data file is missing or broken: every part the same. */
    static final CarStats PLAIN = new CarStats(0.70, 0.35, 0.15, 0.012, Map.of(),
            flat(3), flat(3), flat(4), flat(4), flat(4), flat(4), 0.4,
            List.of(new Wheel(0.45, 0.70, 1), new Wheel(0.45, 0.70, 1), new Wheel(0.45, 0.70, 1)), 0.15, 14, 6,
            Map.of(), Map.of(), Map.of());

    private static List<Double> flat(int count) {
        return java.util.Collections.nCopies(count, 1.0);
    }

    /**
     * Five numbers from 0 to 100 for the garage screen: top speed, pick-up, grip, off road and
     * toughness. The first, second and fourth are shares of the best any parts could give.
     */
    public int[] ratings(CarBuild build) {
        Tuning car = TyreStats.current().on(tune(build), build.wheels(), TyreStats.Surface.CLEAR, 0);
        double bestSpeed = max(engineSpeed) * max(gearboxSpeed)
                * bodySpeed.values().stream().mapToDouble(d -> d).max().orElse(1);
        double bestPull = acceleration * bodyAcceleration.values().stream().mapToDouble(d -> d).max().orElse(1)
                * max(turboAcceleration) * max(panelAcceleration);
        double bestOther = otherSpeed * bestSpeed * wheels.stream().mapToDouble(Wheel::otherSpeed).max().orElse(1);
        return new int[] {percent(car.roadSpeed() / (roadSpeed * bestSpeed)), percent(car.acceleration() / bestPull),
                percent(1 - car.roadSlide() * car.spoilerSlide()), percent(car.otherSpeed() / bestOther),
                percent(1 / car.damage())};
    }

    private static double max(List<Double> levels) {
        return levels.stream().mapToDouble(d -> d).max().orElse(1);
    }

    private static int percent(double share) {
        return (int) Math.round(Math.clamp(share, 0, 1) * 100);
    }

    public Tuning tune(CarBuild build) {
        // A data pack from before snow tyres has three kinds: those then drive like basic ones.
        Wheel wheel = wheels.get(build.wheels() < wheels.size() ? build.wheels() : 0);
        double speed = engineSpeed.get(build.engine() - 1) * gearboxSpeed.get(build.gearbox() - 1)
                * bodySpeed.getOrDefault(build.body().id, 1.0);
        double pull = acceleration * bodyAcceleration.getOrDefault(build.body().id, 1.0)
                * turboAcceleration.get(build.turbo()) * panelAcceleration.get(build.panels());
        double grip = bodyGrip.getOrDefault(build.body().id, 1.0);
        double toughness = bodyToughness.getOrDefault(build.body().id, 1.0);
        return new Tuning(roadSpeed * speed, otherSpeed * speed * wheel.otherSpeed(), reverseSpeed, pull,
                wheel.roadSlide() / grip, wheel.otherSlide() / grip, spoilerSlide.get(build.spoiler()),
                spoilerFromSpeed, panelDamage.get(build.panels()) / toughness, 1);
    }
}
