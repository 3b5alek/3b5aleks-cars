import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadDirection;
import io.github._3b5alek.cars_3b5alek.road.RoadType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Checks road geometry without the game. Run: java -cp build/classes/java/main tools/RoadCurveCheck.java */
public class RoadCurveCheck {
    static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }

    public static void main(String[] args) {
        // The fixed layouts keep the agreed sizes.
        check(columns(RoadType.SMALL_STREET).equals("saayaas"), "small street");
        check(columns(RoadType.STREET).equals("ssaaayaaass"), "street");
        check(columns(RoadType.SMALL_HIGHWAY).equals("eaaaaYaaaae"), "small highway");
        check(columns(RoadType.HIGHWAY).equals("eaaaadaaaaYaaaadaaaae"), "highway");

        // A straight road: exact rectangle, no shapes.
        RoadCurve straight = RoadCurve.between(0, 64, 0, 6, 10, 64, 0, 6, columns(RoadType.STREET));
        check(straight.problem() == RoadCurve.Problem.NONE && straight.isStraight(), "straight");
        check(straight.cells().size() == 11 * 11, "straight size " + straight.cells().size());
        check(straight.cells().stream().allMatch(c -> c.shapes().length == 0), "straight shapes");

        check(RoadCurve.between(0, 64, 0, 6, -10, 64, 0, 6, "aaa").problem() == RoadCurve.Problem.BEHIND, "behind");
        check(RoadCurve.between(0, 64, 0, 6, 10, 70, 0, 6, "aaa").problem() == RoadCurve.Problem.TOO_STEEP, "steep");
        check(RoadCurve.between(0, 64, 0, 6, 300, 64, 0, 6, "aaa").problem() == RoadCurve.Problem.TOO_LONG, "long");
        check(RoadCurve.between(0, 64, 0, 6, 5, 64, 5, 0, columns(RoadType.HIGHWAY)).problem()
                == RoadCurve.Problem.TOO_SHARP, "sharp");

        Random random = new Random(1);
        int built = 0;
        for (int attempt = 0; attempt < 20000 && built < 1500; attempt++) {
            RoadType type = RoadType.values()[random.nextInt(RoadType.values().length)];
            String columns = type.columns(type.minWidth() + random.nextInt(type.maxWidth() - type.minWidth() + 1));
            int d0 = random.nextInt(8);
            int d1 = Math.floorMod(d0 + random.nextInt(5) - 2, 8);
            int x = random.nextInt(161) - 80;
            int z = random.nextInt(161) - 80;
            int y = random.nextInt(9) - 4;
            RoadCurve curve = RoadCurve.between(0, 64, 0, d0, x, 64 + y, z, d1, columns);
            if (curve.problem() != RoadCurve.Problem.NONE) {
                continue;
            }
            built++;
            String at = type + " " + columns.length() + " d" + d0 + "->d" + d1 + " to " + x + "," + y + "," + z;
            Map<Long, RoadCurve.Cell> cells = new HashMap<>();
            for (RoadCurve.Cell cell : curve.cells()) {
                check(cells.put(key(cell.x(), cell.z()), cell) == null, "duplicate " + at);
            }
            check(cells.containsKey(key(0, 0)) && cells.containsKey(key(x, z)), "ends " + at);
            check(cells.size() == curve.cells().size(), "repeatable " + at);

            // No holes: every point inside the road, away from its edges and ends, has a block.
            for (RoadCurve.Sample sample : curve.samples()) {
                if (sample.s() < 0 || sample.s() > curve.length()) {
                    continue;
                }
                for (double v = 0.8; v <= columns.length() - 0.8; v += 0.2) {
                    double offset = curve.offsetAt(v);
                    double px = sample.x() - sample.dirZ() * offset;
                    double pz = sample.z() + sample.dirX() * offset;
                    check(cells.containsKey(key((int) Math.floor(px), (int) Math.floor(pz))),
                            "hole at s=" + sample.s() + " v=" + v + " " + at);
                }
            }
            // Slope: never more than a quarter block per block of length.
            int before = curve.surfaceQuarters(0);
            for (int s = 1; s <= curve.length(); s++) {
                int now = curve.surfaceQuarters(s);
                check(Math.abs(now - before) <= 1, "steep step " + at);
                before = now;
            }
            // Shapes stay inside their block, and every painted line of the road appears somewhere.
            Set<Integer> kinds = new HashSet<>();
            for (RoadCurve.Cell cell : cells.values()) {
                int[] data = cell.shapes();
                for (int i = 0; i < data.length;) {
                    int kind = data[i] >> 8;
                    int corners = data[i++] & 0xFF;
                    kinds.add(kind);
                    check(corners >= 3 && corners <= 8, "corners " + at);
                    for (int c = 0; c < corners; c++, i++) {
                        int cx = data[i] >> 16;
                        int cz = data[i] & 0xFFFF;
                        check(cx >= 0 && cx <= RoadCurve.UNITS && cz >= 0 && cz <= RoadCurve.UNITS, "outside " + at);
                    }
                }
            }
            if (!curve.isStraight()) {
                check(!(columns.contains("y") || columns.contains("Y")) || kinds.contains(RoadCurve.YELLOW), "yellow " + at);
                check(!(columns.contains("s")) || kinds.contains(RoadCurve.CURB), "curb " + at);
            }
        }
        check(built > 500, "too few roads " + built);
        check(RoadDirection.fromYaw(0) == 0 && RoadDirection.fromYaw(-90) == 6 && RoadDirection.along(90, -80) == 6,
                "directions");
        System.out.println("OK: " + built + " random roads");
    }

    static String columns(RoadType type) {
        return type.columns(type.defaultWidth());
    }

    static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }
}
