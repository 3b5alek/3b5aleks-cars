import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadRaster;
import io.github._3b5alek.cars_3b5alek.road.RoadType;
import io.github._3b5alek.cars_3b5alek.road.StrokePath;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * The preview plans every road the player points at, including ones that cannot be built. None of them may
 * throw. Needs the same classpath as RoadJunctionCheck.
 */
public class RoadFuzzCheck {
    public static void main(String[] args) {
        Random random = new Random(3);
        int planned = 0;
        int failed = 0;
        Map<StrokePath.Cell, RoadRaster.Column> previous = new HashMap<>();
        for (int attempt = 0; attempt < 20000; attempt++) {
            RoadType type = RoadType.values()[random.nextInt(RoadType.values().length)];
            String columns = type.columns(type.minWidth() + random.nextInt(type.maxWidth() - type.minWidth() + 1));
            // Mostly short distances, where unbuildable shapes loop back on themselves.
            int reach = attempt % 2 == 0 ? 12 : 60;
            RoadCurve curve = RoadCurve.between(0, 64, 0, random.nextInt(8),
                    random.nextInt(2 * reach + 1) - reach, 64 + random.nextInt(9) - 4,
                    random.nextInt(2 * reach + 1) - reach, random.nextInt(8), columns);
            try {
                // Against an empty world, and against the previous road still standing.
                RoadRaster.merge(curve, curve.cells(), columns, Map.of(), false, false);
                Map<StrokePath.Cell, RoadRaster.Column> next = new HashMap<>();
                RoadRaster.merge(curve, curve.cells(), columns, previous, attempt % 3 == 0, attempt % 5 == 0)
                        .forEach((at, result) -> {
                            // Only the newest road stays, so the pretend world does not keep growing.
                            if (result.added()) {
                                next.put(at, result.column());
                            }
                        });
                previous = next;
                planned++;
            } catch (RuntimeException error) {
                if (failed++ == 0) {
                    System.out.println("first failure: " + type + " " + curve.problem() + " " + error);
                }
            }
        }
        System.out.println((failed == 0 ? "OK: " : "FAILED " + failed + " of ") + (planned + failed) + " plans");
    }
}
