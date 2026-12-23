import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarMesh;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarShape;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Checks that the game builds the same cars as the model files say: run refresh-references.py, build the mod,
 * then run this from the project folder with the compiled classes and Gson on the class path.
 */
public class CarShapeCheck {
    /** What worlds have saved as 0, 1, 2 and so on. Only ever add to it; 11 and 24 were the electric ones. */
    private static final String SAVED = """
            roadster hatchback sedan coupe classic scooter street_bike sport_bike
            dirt_bike touring_bike quad street_bike city_mini hot_hatch estate taxi
            police muscle grand_tourer supercar hypercar rally drag formula
            grand_tourer compact_suv large_suv jeep pickup double_cab buggy monster
            safari semi_tractor tow_truck
            """;

    public static void main(String[] args) throws Exception {
        int failed = 0;
        String[] saved = SAVED.trim().split("\\s+");
        for (int number = 0; number < saved.length; number++) {
            CarBody body = CarBuild.unpack(number & 15 | (number >> 4) << 20).body();
            if (!body.id.equals(saved[number])) {
                System.out.println("Saved vehicle " + number + " would become " + body + ", not " + saved[number]);
                failed++;
            }
        }
        for (CarBody body : CarBody.values()) {
            if (body.number >= saved.length || CarBody.byNumber(body.number) != body) {
                System.out.println(body + " needs its number " + body.number + " in the list of saved ones");
                failed++;
            }
        }
        // The first five cars have more sample builds, written by export-car-models.py.
        List<String> lines = new java.util.ArrayList<>(Files.readAllLines(Path.of("tools/car-model-reference.txt")));
        lines.addAll(Files.readAllLines(Path.of("tools/vehicle-model-reference.txt")));
        int mostSolid = 0;
        int mostGlass = 0;
        for (String line : lines) {
            String[] word = line.split(" ");
            CarBody body = CarBody.valueOf(word[0].toUpperCase(Locale.ROOT));
            JsonObject model = JsonParser.parseString(Files.readString(
                    Path.of("src/main/resources/assets/cars_3b5alek/car_models", body.id + ".json"))).getAsJsonObject();
            var driver = model.getAsJsonArray("driver");
            if (model.get("length").getAsInt() != body.length || model.get("maxStorage").getAsInt() != body.maxStorage
                    || driver.get(0).getAsInt() != body.seat(0)[0] || driver.get(1).getAsInt() != body.seat(0)[1]
                    || driver.get(2).getAsInt() != body.seat(0)[2]) {
                System.out.println("CarBody." + body + " does not match its drawing");
                failed++;
            }
            var axles = model.getAsJsonArray("axles");
            if (axles.get(0).getAsInt() != body.frontAxleZ || axles.get(1).getAsInt() != body.rearAxleZ) {
                System.out.println("CarBody." + body + " axles do not match its drawing");
                failed++;
            }
            int[] n = new int[6];
            for (int i = 0; i < 6; i++) {
                n[i] = Integer.parseInt(word[i + 1]);
            }
            CarBuild build = new CarBuild(body, n[0], n[1], n[2], n[3], n[4], n[5]);
            if (!CarBuild.unpack(build.pack()).equals(build)) {
                System.out.println("Packing loses " + build);
                failed++;
            }
            Map<Integer, Integer> cubes = CarShape.compose(model, build);
            if (cubes.size() != Integer.parseInt(word[7]) || !fingerprint(cubes).equals(word[8])) {
                System.out.println("Different cubes: " + line + " (got " + cubes.size() + ")");
                failed++;
            }
            if (build.equals(CarBuild.basic(body))) {
                for (int row = 0; row < body.rows(); row++) {
                    double from = (double) body.length * row / body.rows();
                    double to = (double) body.length * (row + 1) / body.rows();
                    int top = cubes.keySet().stream().filter(k -> CarShape.z(k) >= from && CarShape.z(k) < to)
                            .mapToInt(k -> CarShape.y(k) + 1).max().orElse(0);
                    if (top != body.rowHeight(row)) {
                        System.out.println("CarBody." + body + " row " + row + " is " + top + " high, not " + body.rowHeight(row));
                        failed++;
                    }
                }
            }
            int inGroups = 0;
            for (int group = 0; group <= 18; group++) {
                inGroups += CarShape.compose(model, build, 1 << group, 0).size();
            }
            if (inGroups != cubes.size()) {
                System.out.println("Part groups hold " + inGroups + " of " + cubes.size() + " cubes: " + line);
                failed++;
            }
            // Each wheel is drawn turning on its own, so its group must be a disc and nothing else.
            int found = 0;
            for (int group : CarShape.WHEEL_GROUPS) {
                var round = CarShape.compose(model, build, 1 << group, 0).keySet();
                if (round.isEmpty()) {
                    continue;
                }
                found++;
                var tall = round.stream().mapToInt(CarShape::y).summaryStatistics();
                var deep = round.stream().mapToInt(CarShape::z).summaryStatistics();
                if (tall.getMax() - tall.getMin() != deep.getMax() - deep.getMin()) {
                    System.out.println("Wheel group " + group + " is not round: " + line);
                    failed++;
                }
            }
            if (found < body.wheels) {
                System.out.println("Only " + found + " wheels: " + line);
                failed++;
            }
            CarMesh mesh = CarMesh.of(cubes);
            // Solid faces only: CarMesh smooths the glass into one clear pane on purpose.
            long drawn = area(mesh.solid());
            if (drawn != visibleFaces(cubes)) {
                System.out.println("Faces drawn " + drawn + ", faces visible " + visibleFaces(cubes) + ": " + line);
                failed++;
            }
            mostSolid = Math.max(mostSolid, mesh.solid().size());
            mostGlass = Math.max(mostGlass, mesh.glass().size());
        }
        System.out.println("Most rectangles in one car: " + mostSolid + " solid, " + mostGlass + " glass");
        System.out.println(failed == 0 ? "OK: " + lines.size() + " builds match" : failed + " problems");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static String fingerprint(Map<Integer, Integer> cubes) throws Exception {
        String text = cubes.entrySet().stream()
                .map(e -> new int[] {CarShape.x(e.getKey()), CarShape.y(e.getKey()), CarShape.z(e.getKey()), e.getValue()})
                .sorted((a, b) -> a[0] != b[0] ? a[0] - b[0] : a[1] != b[1] ? a[1] - b[1] : a[2] - b[2])
                .map(c -> c[0] + "," + c[1] + "," + c[2] + "," + Integer.toUnsignedLong(c[3]) + "\n")
                .collect(Collectors.joining());
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8)));
    }

    private static long area(List<CarMesh.Quad> quads) {
        long sum = 0;
        for (CarMesh.Quad quad : quads) {
            int[] c = quad.corners();
            long size = 1;
            for (int axis = 0; axis < 3; axis++) {
                int side = Math.abs(c[axis] - c[6 + axis]);
                size *= Math.max(1, side);
            }
            sum += size;
        }
        return sum;
    }

    private static long visibleFaces(Map<Integer, Integer> cubes) {
        long faces = 0;
        for (var cube : cubes.entrySet()) {
            int x = CarShape.x(cube.getKey());
            int y = CarShape.y(cube.getKey());
            int z = CarShape.z(cube.getKey());
            if (cube.getValue() >>> 24 != 255) {
                continue;
            }
            for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                Integer next = cubes.get(CarShape.key(x + d[0], y + d[1], z + d[2]));
                if (next == null || next >>> 24 != 255) {
                    faces++;
                }
            }
        }
        return faces;
    }
}
