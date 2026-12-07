import io.github._3b5alek.cars_3b5alek.world.HighwayPlan;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Checks highway planning against made-up hilly, watery terrain. Run it like the other checks, with the built
 * classes and the game on the classpath (see RoadJunctionCheck).
 */
public class HighwayCheck {
    static final int SEA = 63;

    static HighwayPlan.Terrain hills(long seed) {
        Random random = new Random(seed);
        double a = random.nextDouble() * 9, b = random.nextDouble() * 9;
        if (seed > 8) {
            // A high plateau with steep sides, so neighbouring junctions differ a lot in height.
            return (x, z) -> (int) Math.round(75 + 60 * Math.tanh(Math.sin(x / 400.0 + a) * 4));
        }
        return (x, z) -> (int) Math.round(70 + 28 * Math.sin(x / 140.0 + a) * Math.cos(z / 170.0 + b)
                + 12 * Math.sin((x + z) / 55.0));
    }

    static int failures;

    static void check(boolean ok, String what) {
        if (!ok && failures++ < 15) {
            System.out.println("FAIL " + what);
        }
    }

    public static void main(String[] args) {
        int tunnels = 0, bridges = 0, total = 0;
        double steepest = 0;
        long slowest = 0;
        for (long seed = 1; seed <= 12; seed++) {
            HighwayPlan plan = new HighwayPlan(seed * 7919, SEA, hills(seed));
            Map<Long, HighwayPlan.Column[]> seen = new HashMap<>();
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    for (boolean east : new boolean[] {true, false}) {
                        long before = System.nanoTime();
                        HighwayPlan.Segment segment = plan.segment(i, j, east);
                        segment.chunks();
                        slowest = Math.max(slowest, System.nanoTime() - before);
                        check(segment.length() >= 499 && segment.length() < 760, "length " + segment.length());
                        total++;
                        check(segment.quarters(0) == segment.from().height() * 4
                                        && segment.quarters(segment.length()) == segment.to().height() * 4,
                                "end height " + segment.quarters(0) / 4.0 + "/" + segment.from().height() + " "
                                        + segment.quarters(segment.length()) / 4.0 + "/" + segment.to().height());
                        HighwayPlan.Mode last = HighwayPlan.Mode.GROUND;
                        for (double s = 0; s <= segment.length(); s += 0.5) {
                            if (s >= 4) {
                                double grade = Math.abs(segment.quarters(s) - segment.quarters(s - 4)) / 16.0;
                                steepest = Math.max(steepest, grade);
                            }
                            HighwayPlan.Mode mode = segment.mode(s);
                            if (mode != last) {
                                if (mode == HighwayPlan.Mode.TUNNEL) {
                                    tunnels++;
                                }
                                if (mode == HighwayPlan.Mode.BRIDGE) {
                                    bridges++;
                                }
                                last = mode;
                            }
                            // The middle of the road and both lanes are always there, at the planned height.
                            var sample = segment.sample(s);
                            for (int side : new int[] {-8, 0, 8}) {
                                int x = (int) Math.floor(sample.x() - sample.dirZ() * side);
                                int z = (int) Math.floor(sample.z() + sample.dirX() * side);
                                HighwayPlan.Column column = column(plan, seen, x, z);
                                check(column != null && column.road(),
                                        "hole at " + x + " " + z + " seed " + seed + " s " + s);
                                if (column != null && column.road()) {
                                    check(Math.abs(column.quarters() - segment.quarters(s)) <= 2,
                                            "height jump at " + x + " " + z + ": " + column.quarters() + " / "
                                                    + segment.quarters(s));
                                }
                            }
                        }
                    }
                }
            }
            // The same chunks again from a fresh plan, visited in another order, must come out identical.
            HighwayPlan again = new HighwayPlan(seed * 7919, SEA, hills(seed));
            seen.keySet().stream().sorted((p, q) -> Long.compare(q * 31 % 1009, p * 31 % 1009)).forEach(key -> {
                HighwayPlan.Column[] other = again.chunk((int) (key >> 32), (int) (long) key);
                check(java.util.Arrays.equals(other, seen.get(key)), "chunk differs on second run");
            });
        }
        System.out.println("highways " + total + ", tunnels " + tunnels + ", bridges " + bridges
                + ", steepest 1 in " + Math.round(1 / steepest) + ", slowest highway " + slowest / 1_000_000 + " ms");
        System.out.println(failures == 0 ? "OK" : failures + " failures");
        System.exit(failures == 0 ? 0 : 1);
    }

    static HighwayPlan.Column column(HighwayPlan plan, Map<Long, HighwayPlan.Column[]> seen, int x, int z) {
        HighwayPlan.Column[] chunk = seen.computeIfAbsent(HighwayPlan.key(x >> 4, z >> 4),
                k -> plan.chunk(x >> 4, z >> 4));
        return chunk == null ? null : chunk[(z & 15) * 16 + (x & 15)];
    }
}
