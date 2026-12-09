package io.github._3b5alek.cars_3b5alek.craft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;

/**
 * What boat parts do, read from data/cars_3b5alek/boat_stats/default.json. Lists are one number
 * for each part level; plating starts with the number for no plating. Fuel is in the same units as
 * car fuel.
 */
public record BoatStats(List<Double> engineSpeed, List<Double> engineUse, List<Double> propellerPush,
        List<Double> rudderTurn, List<Double> platingToughness, List<Integer> tank, Map<String, Double> boatUse,
        double emptySpeed) {

    private static final Codec<List<Double>> THREE = Codec.DOUBLE.listOf(3, 3);

    public static final Codec<BoatStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            THREE.fieldOf("engine_speed").forGetter(BoatStats::engineSpeed),
            THREE.fieldOf("engine_use").forGetter(BoatStats::engineUse),
            THREE.fieldOf("propeller_push").forGetter(BoatStats::propellerPush),
            THREE.fieldOf("rudder_turn").forGetter(BoatStats::rudderTurn),
            Codec.doubleRange(0.1, 100).listOf(4, 4).fieldOf("plating_toughness")
                    .forGetter(BoatStats::platingToughness),
            Codec.intRange(1, Integer.MAX_VALUE).listOf(3, 3).fieldOf("tank").forGetter(BoatStats::tank),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("boat_use").forGetter(BoatStats::boatUse),
            Codec.DOUBLE.fieldOf("empty_speed").forGetter(BoatStats::emptySpeed)
    ).apply(i, BoatStats::new));

    /** Used only if the data file is missing or broken. */
    static final BoatStats PLAIN = new BoatStats(List.of(1.0, 1.0, 1.0), List.of(1.0, 1.0, 1.0),
            List.of(1.0, 1.0, 1.0), List.of(1.0, 1.0, 1.0), List.of(1.0, 1.0, 1.0, 1.0),
            List.of(120000, 180000, 240000), Map.of(), 0.08);

    /** A level's number; a missing part counts as level 1. */
    private static <T> T at(List<T> numbers, int level) {
        return numbers.get(Math.max(1, level) - 1);
    }

    public double topSpeed(BoatType type, BoatBuild build) {
        return type.topSpeed * (type.rowed() ? 1 : at(engineSpeed, build.engine()));
    }

    public double push(BoatType type, BoatBuild build) {
        return type.push * (type.rowed() ? 1 : at(propellerPush, build.propeller()));
    }

    public double turn(BoatType type, BoatBuild build) {
        return type.turn * (type.rowed() ? 1 : at(rudderTurn, build.rudder()));
    }

    /** How many times more blows it takes. */
    public double toughness(BoatBuild build) {
        return platingToughness.get(build.plating());
    }

    public int capacity(BoatBuild build) {
        return at(tank, build.tank());
    }

    /** What is really in the tank; a negative amount means full. */
    public int level(BoatBuild build, int fuel) {
        return fuel < 0 ? capacity(build) : Math.min(fuel, capacity(build));
    }

    /** Units burnt in one tick with the throttle held. */
    public double use(BoatType type, BoatBuild build) {
        return at(engineUse, build.engine()) * boatUse.getOrDefault(type.id, 1.0);
    }

    public int percent(BoatBuild build, int fuel) {
        int in = level(build, fuel);
        // Never shows empty while there is a drop left.
        return in == 0 ? 0 : Math.max(1, (int) (100L * in / capacity(build)));
    }
}
