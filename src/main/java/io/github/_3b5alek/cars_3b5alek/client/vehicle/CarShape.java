package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import java.util.HashMap;
import java.util.Map;

/**
 * Puts a car together out of its model file, as a grid of coloured cubes of 1/16 block.
 * No Minecraft classes in here, so tools/CarShapeCheck.java can compare it with the drawings.
 */
public final class CarShape {
    private static final String[] WHEELS = {"basic", "sports", "offroad"};
    private static final int OFFSET = 64;

    private CarShape() {
    }

    /** One number for a grid position. */
    public static int key(int x, int y, int z) {
        return (x + OFFSET) | (y + OFFSET) << 8 | (z + OFFSET) << 16;
    }

    public static int x(int key) {
        return (key & 255) - OFFSET;
    }

    public static int y(int key) {
        return (key >> 8 & 255) - OFFSET;
    }

    public static int z(int key) {
        return (key >> 16 & 255) - OFFSET;
    }

    /**
     * Position to ARGB colour. The order of the steps matters, as later parts cover earlier ones,
     * and is the same as compose() in tools/export-car-models.py.
     */
    public static Map<Integer, Integer> compose(JsonObject model, CarBuild build) {
        int[] palette = palette(model.getAsJsonArray("palette"));
        JsonObject patches = model.getAsJsonObject("patches");
        int lift = build.lift();
        Map<Integer, Integer> cubes = new HashMap<>();
        set(cubes, model.getAsJsonArray("body"), palette, lift);
        if (build.panels() > 0) {
            apply(cubes, patches, "panels" + build.panels(), palette, lift);
        }
        // After the panels, so panels never paint a wheel. Wheels are stored at their own height;
        // everything else rides up with the body.
        set(cubes, patches.getAsJsonObject("wheels_" + WHEELS[build.wheels()]).getAsJsonArray("set"), palette, 0);
        apply(cubes, patches, "engine" + build.engine(), palette, lift);
        if (build.turbo() > 0) {
            apply(cubes, patches, "turbo" + build.turbo(), palette, lift);
        }
        if (build.spoiler() > 0) {
            apply(cubes, patches, "spoiler" + build.spoiler(), palette, lift);
        }
        if (build.storage() > 0) {
            apply(cubes, patches,
                    "storage" + build.storage() + "_panels" + build.panels() + "_spoiler" + build.spoiler(),
                    palette, lift);
        }
        return cubes;
    }

    private static int[] palette(JsonArray numbers) {
        int[] colours = new int[numbers.size()];
        for (int i = 0; i < colours.length; i++) {
            // ARGB with full alpha does not fit a positive int, so it is read as a long first.
            colours[i] = (int) numbers.get(i).getAsLong();
        }
        return colours;
    }

    private static void apply(Map<Integer, Integer> cubes, JsonObject patches, String name, int[] palette, int lift) {
        JsonObject patch = patches.getAsJsonObject(name);
        forEachCube(patch.getAsJsonArray("remove"), lift, (key, colour) -> cubes.remove(key));
        set(cubes, patch.getAsJsonArray("set"), palette, lift);
    }

    private static void set(Map<Integer, Integer> cubes, JsonArray boxes, int[] palette, int lift) {
        forEachCube(boxes, lift, (key, colour) -> cubes.put(key, palette[colour]));
    }

    private interface Cube {
        void accept(int key, int colour);
    }

    /** Boxes are stored as seven numbers each: x, y, z, width, height, depth, palette index. */
    private static void forEachCube(JsonArray boxes, int lift, Cube cube) {
        for (int start = 0; start < boxes.size(); start += 7) {
            int[] box = new int[7];
            for (int i = 0; i < 7; i++) {
                box[i] = boxes.get(start + i).getAsInt();
            }
            for (int x = box[0]; x < box[0] + box[3]; x++) {
                for (int y = box[1]; y < box[1] + box[4]; y++) {
                    for (int z = box[2]; z < box[2] + box[5]; z++) {
                        cube.accept(key(x, y + lift, z), box[6]);
                    }
                }
            }
        }
    }
}
