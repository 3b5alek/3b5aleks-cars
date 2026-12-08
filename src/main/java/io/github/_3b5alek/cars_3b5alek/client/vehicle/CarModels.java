package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Reads the model files and remembers each finished car, so one is only put together once. */
public final class CarModels {
    private static final Map<CarBody, JsonObject> FILES = new EnumMap<>(CarBody.class);
    private static final Map<CarBuild, CarMesh> MESHES = new HashMap<>();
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

    static CarMesh mesh(CarBuild build) {
        return MESHES.computeIfAbsent(build.looks(), key -> make(key, -1));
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
