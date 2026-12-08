package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Reads the model files and remembers each finished car, so one is only put together once. */
public final class CarModels {
    private static final Map<CarBody, JsonObject> FILES = new EnumMap<>(CarBody.class);
    private static final Map<CarBuild, Driving> DRIVING = new HashMap<>();
    private static final CarMesh NOTHING = new CarMesh(List.of(), List.of());

    private static final Map<Partial, CarMesh> PARTIALS = new HashMap<>();
    private static final Map<String, CarMesh> GARAGE = new HashMap<>();

    private record Partial(CarBuild build, int groups) {
    }

    private CarModels() {
    }

    /** A car on the garage holder, showing only the part groups put in so far. */
    public static CarMesh partial(CarBuild build, int groups) {
        return PARTIALS.computeIfAbsent(new Partial(build.looks(), groups), key -> make(key.build(), key.groups()));
    }

    /** A piece of the garage itself: "base" (floor and bench) or "stands". */
    public static CarMesh garage(String piece) {
        return GARAGE.computeIfAbsent(piece, name -> {
            try {
                return CarMesh.of(CarShape.plain(read("garage"), name));
            } catch (RuntimeException e) {
                CarsMod.LOGGER.error("Could not build the garage model", e);
                return NOTHING;
            }
        });
    }

    /** The boat or the plane: one fixed model. */
    public static CarMesh craft(String name) {
        return GARAGE.computeIfAbsent(name, key -> {
            try {
                return CarMesh.of(CarShape.plain(read(key), "body"));
            } catch (RuntimeException e) {
                CarsMod.LOGGER.error("Could not build the model of {}", key, e);
                return NOTHING;
            }
        });
    }

    /** One wheel on its own, with the point it turns about (grid units) and its size in blocks. */
    record Wheel(CarMesh mesh, float x, float y, float z, float radius) {
    }

    /** A car on the road: everything that stays still, and the four wheels (front pair first). */
    record Driving(CarMesh body, List<Wheel> wheels) {
    }

    static Driving driving(CarBuild build) {
        return DRIVING.computeIfAbsent(build.looks(), key -> {
            int allWheels = 0xF << CarShape.FIRST_WHEEL;
            List<Wheel> wheels = new ArrayList<>(4);
            for (int i = 0; i < 4; i++) {
                Wheel wheel = wheel(key, 1 << CarShape.FIRST_WHEEL + i);
                if (wheel != null) {
                    wheels.add(wheel);
                }
            }
            return new Driving(make(key, ~allWheels), wheels);
        });
    }

    private static @Nullable Wheel wheel(CarBuild build, int group) {
        try {
            JsonObject file = FILES.computeIfAbsent(build.body(), body -> read(body.id));
            Map<Integer, Integer> cubes = CarShape.compose(file, build, group);
            if (cubes.isEmpty()) {
                return null;
            }
            IntSummaryStatistics x = cubes.keySet().stream().mapToInt(CarShape::x).summaryStatistics();
            IntSummaryStatistics y = cubes.keySet().stream().mapToInt(CarShape::y).summaryStatistics();
            IntSummaryStatistics z = cubes.keySet().stream().mapToInt(CarShape::z).summaryStatistics();
            // A cube fills from its number to the next, hence the + 1.
            return new Wheel(CarMesh.of(cubes), (x.getMin() + x.getMax() + 1) / 2.0F,
                    (y.getMin() + y.getMax() + 1) / 2.0F, (z.getMin() + z.getMax() + 1) / 2.0F,
                    (y.getMax() + 1 - y.getMin()) / 32.0F);
        } catch (RuntimeException e) {
            CarsMod.LOGGER.error("Could not build a wheel for {}", build, e);
            return null;
        }
    }

    private static CarMesh make(CarBuild build, int groups) {
        try {
            JsonObject file = FILES.computeIfAbsent(build.body(), body -> read(body.id));
            return CarMesh.of(CarShape.compose(file, build, groups));
        } catch (RuntimeException e) {
            // A broken resource pack must not crash the game; the car is just invisible.
            CarsMod.LOGGER.error("Could not build the model for {}", build, e);
            return NOTHING;
        }
    }

    private static JsonObject read(String name) {
        Identifier file = Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_models/" + name + ".json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
