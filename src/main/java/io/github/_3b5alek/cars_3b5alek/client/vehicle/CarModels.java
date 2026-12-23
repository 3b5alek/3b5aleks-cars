package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerEntity;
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
    private static final Map<Look, Driving> DRIVING = new HashMap<>();
    private static final CarMesh NOTHING = new CarMesh(List.of(), List.of());

    private static final Map<Partial, CarMesh> PARTIALS = new HashMap<>();
    private static final Map<String, CarMesh> GARAGE = new HashMap<>();

    private record Partial(CarBuild build, int groups, int paint) {
    }

    /** What a car on the road looks like: its parts and its paint. */
    private record Look(CarBuild build, int paint) {
    }

    private CarModels() {
    }

    /** A car on the garage holder, showing only the part groups put in so far. */
    public static CarMesh partial(CarBuild build, int groups, int paint) {
        // The doors come with the panels.
        int shown = (groups >> CarShape.PANELS & 1) != 0 ? groups | CarShape.DOORS : groups;
        return PARTIALS.computeIfAbsent(new Partial(build.looks(), shown, paint),
                key -> make(key.build(), key.groups(), key.paint()));
    }

    /** A piece of a garage drawing: "base" (floor and bench) or "stands". */
    public static CarMesh garage(String model, String piece) {
        return GARAGE.computeIfAbsent(model + "/" + piece, name -> {
            try {
                return CarMesh.of(CarShape.plain(read(model), piece));
            } catch (RuntimeException e) {
                CarsMod.LOGGER.error("Could not build the garage model", e);
                return NOTHING;
            }
        });
    }

    /** The tank trailer: everything but its lamps, and the lamps, which copy the truck's. */
    record Trailer(CarMesh body, CarLamps lamps) {
    }

    private static @Nullable Trailer trailer;

    static Trailer trailer() {
        if (trailer == null) {
            try {
                Map<Integer, Integer> body = CarShape.plain(read("tank_trailer"), "body");
                Map<Integer, Integer> lamps = new HashMap<>();
                body.forEach((key, argb) -> {
                    if (CarLamps.red(argb)) {
                        lamps.put(key, argb);
                    }
                });
                body.keySet().removeAll(lamps.keySet());
                trailer = new Trailer(CarMesh.of(body), CarLamps.of(lamps, TankTrailerEntity.WIDTH / 2));
            } catch (RuntimeException e) {
                CarsMod.LOGGER.error("Could not build the trailer model", e);
                trailer = new Trailer(NOTHING, new CarLamps(NOTHING, List.of()));
            }
        }
        return trailer;
    }

    /** What a paint number (a dye's number + 1, 0 for the factory paint) looks like, for CarShape. */
    private static int colour(int paint) {
        return paint <= 0 ? 0 : net.minecraft.world.item.DyeColor.byId(paint - 1).getTextureDiffuseColor();
    }

    /** One wheel on its own, with the point it turns about (grid units) and its size in blocks. */
    record Wheel(CarMesh mesh, float x, float y, float z, float radius) {
    }

    /** A car on the road: everything that stays still, and its wheels. */
    record Driving(CarMesh body, CarLamps lamps, List<Wheel> wheels, List<Door> doors, List<float[]> heads,
            CarMesh half, CarMesh quarter, @Nullable Wipers wipers) {
        /** Less detail the further away: full up close, half past 20 blocks, a quarter past 48. */
        CarMesh body(double distanceSquared) {
            return distanceSquared > 48 * 48 ? quarter : distanceSquared > 20 * 20 ? half : body;
        }
    }

    /**
     * The middle of each headlight, in grid units: the lamp faces that look forward at the front
     * of the car, split into the left and the right one. Bikes have just one.
     */
    private static List<float[]> heads(CarMesh lamps, int centre) {
        float[][] sum = new float[2][4];
        int front = Integer.MAX_VALUE;
        for (CarMesh.Quad quad : lamps.solid()) {
            if (quad.nz() < 0) {
                front = Math.min(front, quad.corners()[2]);
            }
        }
        for (CarMesh.Quad quad : lamps.solid()) {
            int[] c = quad.corners();
            // Only the lamps at the nose: rear lamps face backward, side markers sideways.
            if (quad.nz() >= 0 || c[2] > front + 3) {
                continue;
            }
            float x = (c[0] + c[3] + c[6] + c[9]) / 4.0F;
            float y = (c[1] + c[4] + c[7] + c[10]) / 4.0F;
            float area = Math.abs((c[3] - c[0]) + (c[6] - c[0])) * Math.abs((c[4] - c[1]) + (c[7] - c[1])) + 1;
            float[] side = sum[x < centre ? 0 : 1];
            side[0] += x * area;
            side[1] += y * area;
            side[2] += c[2] * area;
            side[3] += area;
        }
        List<float[]> heads = new ArrayList<>(2);
        for (float[] side : sum) {
            if (side[3] > 0) {
                heads.add(new float[] {side[0] / side[3], side[1] / side[3], side[2] / side[3]});
            }
        }
        // Two halves of one lamp in the middle (a bike) are one light.
        if (heads.size() == 2 && Math.abs(heads.get(0)[0] - heads.get(1)[0]) < 4) {
            float[] a = heads.get(0), b = heads.get(1);
            return List.of(new float[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, Math.min(a[2], b[2])});
        }
        return heads;
    }

    /** A door and its hinge: the front edge on the outside, in grid units. */
    record Door(CarMesh mesh, float x, float z, boolean left) {
    }

    static Driving driving(CarBuild build, int paint) {
        return DRIVING.computeIfAbsent(new Look(build.looks(), paint), look -> {
            CarBuild key = look.build();
            List<Wheel> wheels = new ArrayList<>(CarShape.WHEEL_GROUPS.length);
            for (int group : CarShape.WHEEL_GROUPS) {
                Wheel wheel = wheel(key, 1 << group);
                if (wheel != null) {
                    wheels.add(wheel);
                }
            }
            List<Door> doors = new ArrayList<>(2);
            for (int group : new int[] {CarShape.LEFT_DOOR, CarShape.RIGHT_DOOR}) {
                Door door = door(key, group, look.paint());
                if (door != null) {
                    doors.add(door);
                }
            }
            int apart = CarShape.ALL_WHEELS | CarShape.DOORS | 1 << CarShape.LIGHTS;
            Map<Integer, Integer> lampCubes = cubes(key, 1 << CarShape.LIGHTS, 0);
            Map<Integer, Integer> body = cubes(key, ~apart, look.paint());
            return new Driving(CarMesh.of(body), CarLamps.of(lampCubes, key.body().centreX), wheels, doors,
                    heads(CarMesh.of(lampCubes), key.body().centreX), CarMesh.coarse(body, 2), CarMesh.coarse(body, 4),
                    Wipers.of(cubes(key, -1, 0), cubes(key, 1 << CarShape.GLASS, 0), key.body().centreX));
        });
    }

    private static @Nullable Door door(CarBuild build, int group, int paint) {
        try {
            JsonObject file = FILES.computeIfAbsent(build.body(), body -> read(body.id));
            Map<Integer, Integer> cubes = CarShape.compose(file, build, 1 << group, colour(paint));
            if (cubes.isEmpty()) {
                return null;
            }
            IntSummaryStatistics x = cubes.keySet().stream().mapToInt(CarShape::x).summaryStatistics();
            int z = cubes.keySet().stream().mapToInt(CarShape::z).min().getAsInt();
            boolean left = group == CarShape.LEFT_DOOR;
            // The grid counts x from the left, so the left door's outside is its lowest x.
            return new Door(CarMesh.of(cubes), left ? x.getMin() : x.getMax() + 1, z, left);
        } catch (RuntimeException e) {
            CarsMod.LOGGER.error("Could not build a door for {}", build, e);
            return null;
        }
    }

    private static @Nullable Wheel wheel(CarBuild build, int group) {
        try {
            JsonObject file = FILES.computeIfAbsent(build.body(), body -> read(body.id));
            Map<Integer, Integer> cubes = CarShape.compose(file, build, group, 0);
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

    private static Map<Integer, Integer> cubes(CarBuild build, int groups, int paint) {
        try {
            JsonObject file = FILES.computeIfAbsent(build.body(), body -> read(body.id));
            return CarShape.compose(file, build, groups, colour(paint));
        } catch (RuntimeException e) {
            CarsMod.LOGGER.error("Could not build the model for {}", build, e);
            return Map.of();
        }
    }

    private static CarMesh make(CarBuild build, int groups, int paint) {
        try {
            JsonObject file = FILES.computeIfAbsent(build.body(), body -> read(body.id));
            return CarMesh.of(CarShape.compose(file, build, groups, colour(paint)));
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
