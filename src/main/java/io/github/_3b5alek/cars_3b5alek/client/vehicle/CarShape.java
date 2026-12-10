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

    /** The part groups of the model files, as numbered in tools/export-car-models.py. */
    public static final int FRAME = 0;
    public static final int ENGINE = 1;
    public static final int GEARBOX = 2;
    public static final int TANK = 3;
    public static final int SEATS = 4;
    public static final int PANELS = 5;
    public static final int GLASS = 6;
    public static final int LIGHTS = 7;
    /** Four groups in a row, one per wheel. */
    public static final int FIRST_WHEEL = 8;
    public static final int TURBO = 12;
    public static final int SPOILER = 13;
    public static final int STORAGE = 14;
    /** The two wheels of a third axle, where there is one. */
    public static final int THIRD_AXLE = 3 << 15;
    public static final int[] WHEEL_GROUPS = {8, 9, 10, 11, 15, 16};
    public static final int ALL_WHEELS = 0xF << FIRST_WHEEL | THIRD_AXLE;
    /** The front doors, which swing: left (the driver's side) and right. */
    public static final int LEFT_DOOR = 17;
    public static final int RIGHT_DOOR = 18;
    public static final int DOORS = 3 << LEFT_DOOR;

    /** The whole car: position to ARGB colour. */
    public static Map<Integer, Integer> compose(JsonObject model, CarBuild build) {
        return compose(model, build, -1);
    }

    /**
     * The car with only the groups whose bit is set in {@code groupMask}. The order of the steps
     * matters, as later parts cover earlier ones, and is the same as compose() in
     * tools/export-car-models.py.
     */
    public static Map<Integer, Integer> compose(JsonObject model, CarBuild build, int groupMask) {
        JsonObject patches = model.getAsJsonObject("patches");
        int lift = build.lift();
        Map<Integer, Integer> cubes = new HashMap<>(); // position to palette entry
        set(cubes, model.getAsJsonArray("body"), lift);
        // Light panels keep the car's own paint, a shade lighter for each level: the panels patch only says where
        // they are (its carbon colours are not used). Remembered as position to the body's palette entry there.
        Map<Integer, Integer> panels = new HashMap<>();
        if (build.panels() > 0) {
            forEachCube(patches.getAsJsonObject("panels" + build.panels()).getAsJsonArray("set"), lift,
                    (key, entry) -> {
                        Integer under = cubes.get(key);
                        if (under != null) {
                            panels.put(key, under);
                        }
                    });
        }
        // After the panels, so panels never paint a wheel. Wheels are stored at their own height;
        // everything else rides up with the body.
        set(cubes, patches.getAsJsonObject("wheels_" + WHEELS[build.wheels()]).getAsJsonArray("set"), 0);
        apply(cubes, patches, "engine" + build.engine(), lift);
        if (build.turbo() > 0) {
            apply(cubes, patches, "turbo" + build.turbo(), lift);
        }
        if (build.spoiler() > 0) {
            apply(cubes, patches, "spoiler" + build.spoiler(), lift);
        }
        if (build.storage() > 0) {
            // The first five cars have a boot picture for each mix of panels and spoiler.
            String boot = "storage" + build.storage();
            String mixed = boot + "_panels" + build.panels() + "_spoiler" + build.spoiler();
            apply(cubes, patches, patches.has(mixed) ? mixed : boot, lift);
        }
        JsonArray groups = model.getAsJsonArray("groups");
        cubes.values().removeIf(entry -> (groupMask & 1 << groups.get(entry).getAsInt()) == 0);
        int[] palette = palette(model.getAsJsonArray("palette"));
        float lighter = PANEL_LIGHTER * build.panels();
        cubes.replaceAll((position, entry) -> entry.equals(panels.get(position))
                ? lighten(palette[entry], lighter) : palette[entry]);
        return cubes;
    }

    /** How much nearer white each panel level makes the paint. */
    private static final float PANEL_LIGHTER = 0.11F;

    private static int lighten(int argb, float amount) {
        int r = argb >> 16 & 255;
        int g = argb >> 8 & 255;
        int b = argb & 255;
        r += Math.round((255 - r) * amount);
        g += Math.round((255 - g) * amount);
        b += Math.round((255 - b) * amount);
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** A model with no parts to choose, such as the garage floor: position to ARGB colour. */
    public static Map<Integer, Integer> plain(JsonObject model, String boxes) {
        Map<Integer, Integer> cubes = new HashMap<>();
        set(cubes, model.getAsJsonArray(boxes), 0);
        int[] palette = palette(model.getAsJsonArray("palette"));
        cubes.replaceAll((position, entry) -> palette[entry]);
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

    private static void apply(Map<Integer, Integer> cubes, JsonObject patches, String name, int lift) {
        JsonObject patch = patches.getAsJsonObject(name);
        forEachCube(patch.getAsJsonArray("remove"), lift, (key, entry) -> cubes.remove(key));
        set(cubes, patch.getAsJsonArray("set"), lift);
    }

    private static void set(Map<Integer, Integer> cubes, JsonArray boxes, int lift) {
        forEachCube(boxes, lift, cubes::put);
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
