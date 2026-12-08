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
final class CarModels {
    private static final Map<CarBody, JsonObject> FILES = new EnumMap<>(CarBody.class);
    private static final Map<CarBuild, CarMesh> MESHES = new HashMap<>();
    private static final CarMesh NOTHING = new CarMesh(List.of(), List.of());

    private CarModels() {
    }

    static CarMesh mesh(CarBuild build) {
        return MESHES.computeIfAbsent(build.looks(), CarModels::make);
    }

    private static CarMesh make(CarBuild build) {
        try {
            return CarMesh.of(CarShape.compose(FILES.computeIfAbsent(build.body(), CarModels::read), build));
        } catch (RuntimeException e) {
            // A broken resource pack must not crash the game; the car is just invisible.
            CarsMod.LOGGER.error("Could not build the model for {}", build, e);
            return NOTHING;
        }
    }

    private static JsonObject read(CarBody body) {
        Identifier file = Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_models/" + body.id + ".json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
