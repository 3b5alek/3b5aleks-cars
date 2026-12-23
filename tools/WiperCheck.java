import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarShape;
import io.github._3b5alek.cars_3b5alek.client.vehicle.Wipers;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeSet;

/** Checks that every car's wipers stay on its windscreen: never inside a cube, never far off the glass. */
public class WiperCheck {
    public static void main(String[] args) throws Exception {
        TreeSet<String> none = new TreeSet<>();
        int bad = 0;
        for (CarBody body : CarBody.values()) {
            JsonObject model = JsonParser.parseString(Files.readString(
                    Path.of("src/main/resources/assets/cars_3b5alek/car_models", body.id + ".json"))).getAsJsonObject();
            CarBuild build = CarBuild.basic(body);
            Map<Integer, Integer> all = CarShape.compose(model, build, -1, 0);
            Wipers wipers = Wipers.of(all, CarShape.compose(model, build, 1 << CarShape.GLASS, 0), body.centreX);
            if (wipers == null) {
                none.add(body.id);
                continue;
            }
            int inside = 0, points = 0;
            double furthest = 0;
            for (int which = 0; which < Wipers.count(); which++) {
                for (int step = 0; step <= 10; step++) {
                    for (float[] p : wipers.blade(which, step / 10.0F)) {
                        points++;
                        double nearest = 99;
                        boolean in = false;
                        for (int key : all.keySet()) {
                            double dx = Math.max(0, Math.max(CarShape.x(key) - p[0], p[0] - CarShape.x(key) - 1));
                            double dy = Math.max(0, Math.max(CarShape.y(key) - p[1], p[1] - CarShape.y(key) - 1));
                            double dz = Math.max(0, Math.max(CarShape.z(key) - p[2], p[2] - CarShape.z(key) - 1));
                            double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
                            nearest = Math.min(nearest, far);
                            in |= far == 0;
                        }
                        inside += in ? 1 : 0;
                        furthest = Math.max(furthest, nearest);
                    }
                }
            }
            boolean wrong = inside > 0 || furthest > 2;
            bad += wrong ? 1 : 0;
            System.out.printf("%-14s %s inside %d of %d, furthest %.2f%n", body.id, wrong ? "BAD" : "ok ", inside, points, furthest);
        }
        System.out.println("without wipers: " + none);
        System.out.println(bad == 0 ? "OK" : bad + " BAD");
    }
}
