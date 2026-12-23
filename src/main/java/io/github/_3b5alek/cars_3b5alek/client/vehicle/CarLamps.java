package io.github._3b5alek.cars_3b5alek.client.vehicle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A car's lamps cut into the pieces that light up on their own: the amber corner lamps and
 * headlights at the front, the tail lamps and reverse lamps at the back, each left and right.
 * On the roof, a police light bar's two halves and an amber bar flash on their own. The rest (housings, side
 * markers) only glows with the headlights.
 *
 * <p>Which piece a lamp cube belongs to is read from its colour and where it is: red at the very
 * back is a tail lamp, near-white there a reverse lamp, amber at the very front an indicator, pale
 * yellow there a headlight. A car with no reverse lamp uses the bottom row of its tail lamps; a car
 * with no amber lamp at the front blinks its headlight instead. No Minecraft classes in here.
 *
 * @param rest everything that is not a piece
 */
record CarLamps(CarMesh rest, List<Piece> pieces) {
    enum Kind {
        HEAD, FRONT_AMBER, TAIL, REVERSE, TAIL_REVERSE,
        /** A police light bar's halves, and a tow truck's amber bar on the roof. */
        BAR_RED, BAR_BLUE, BEACON;

        boolean onRoof() {
            return this == BAR_RED || this == BAR_BLUE || this == BEACON;
        }
    }

    /**
     * One lamp piece, ready drawn in each colour it can show.
     *
     * @param blinks whether it shows the indicator on its side
     * @param flash the colour it blinks in: amber, or a light bar's own
     * @param dim its own colour darkened, for a lamp that is on but not bright, or blinking but in the dark half
     */
    record Piece(Kind kind, boolean left, boolean blinks, CarMesh own, CarMesh dim, CarMesh flash, CarMesh red,
            CarMesh white) {
    }

    static final int AMBER = 0xFFFFA820;
    static final int RED = 0xFFFF3A2C;
    static final int BLUE = 0xFF50A0FF;
    static final int WHITE = 0xFFF8F8EE;
    private static final float DIM = 0.62F;
    private static final float DARK = 0.42F;
    /** How far in from the nose or the tail, in grid units, a lamp still counts as at the front or back. */
    private static final int END = 3;

    static CarLamps of(Map<Integer, Integer> lamps, int centreX) {
        int front = Integer.MAX_VALUE;
        int back = Integer.MIN_VALUE;
        int top = Integer.MIN_VALUE;
        boolean siren = false;
        for (Map.Entry<Integer, Integer> cube : lamps.entrySet()) {
            int z = CarShape.z(cube.getKey());
            int argb = cube.getValue();
            top = Math.max(top, CarShape.y(cube.getKey()));
            siren |= blue(argb);
            if (head(argb) || amber(argb)) {
                front = Math.min(front, z);
            }
            if (red(argb)) {
                back = Math.max(back, z);
            }
        }
        boolean[] amberAt = new boolean[2];
        boolean ownReverse = false;
        Map<Integer, Integer> rest = new HashMap<>();
        Map<String, Map<Integer, Integer>> sorted = new HashMap<>();
        for (Map.Entry<Integer, Integer> cube : lamps.entrySet()) {
            int key = cube.getKey();
            int argb = cube.getValue();
            int z = CarShape.z(key);
            boolean left = CarShape.x(key) < centreX;
            Kind kind = null;
            // Two cubes high, on the roof: well above every other lamp.
            boolean roof = CarShape.y(key) >= top - 1 && z > front + END && z < back - END;
            if (roof && siren && blue(argb)) {
                kind = Kind.BAR_BLUE;
            } else if (roof && siren && red(argb)) {
                kind = Kind.BAR_RED;
            } else if (roof && amber(argb)) {
                kind = Kind.BEACON;
            } else if (z <= front + END && amber(argb)) {
                kind = Kind.FRONT_AMBER;
                amberAt[left ? 0 : 1] = true;
            } else if (z <= front + END && head(argb)) {
                kind = Kind.HEAD;
            } else if (z >= back - END && red(argb)) {
                kind = Kind.TAIL;
            } else if (z >= back - END && reverse(argb)) {
                kind = Kind.REVERSE;
                ownReverse = true;
            }
            if (kind == null) {
                rest.put(key, argb);
            } else {
                sorted.computeIfAbsent(kind + " " + left, name -> new HashMap<>()).put(key, argb);
            }
        }
        if (!ownReverse) {
            // The bottom row of each tail lamp becomes its reverse lamp.
            for (boolean left : new boolean[] {true, false}) {
                Map<Integer, Integer> tail = sorted.get(Kind.TAIL + " " + left);
                if (tail == null) {
                    continue;
                }
                int lowest = tail.keySet().stream().mapToInt(CarShape::y).min().getAsInt();
                Map<Integer, Integer> bottom = new HashMap<>();
                tail.entrySet().removeIf(cube -> {
                    if (CarShape.y(cube.getKey()) == lowest) {
                        bottom.put(cube.getKey(), cube.getValue());
                        return true;
                    }
                    return false;
                });
                sorted.put(Kind.TAIL_REVERSE + " " + left, bottom);
            }
        }
        List<Piece> pieces = new ArrayList<>();
        for (Map.Entry<String, Map<Integer, Integer>> group : sorted.entrySet()) {
            if (group.getValue().isEmpty()) {
                continue;
            }
            String[] name = group.getKey().split(" ");
            Kind kind = Kind.valueOf(name[0]);
            boolean left = Boolean.parseBoolean(name[1]);
            boolean blinks = switch (kind) {
                case FRONT_AMBER, TAIL, TAIL_REVERSE -> true;
                case HEAD -> !amberAt[left ? 0 : 1];
                case REVERSE, BAR_RED, BAR_BLUE, BEACON -> false;
            };
            Map<Integer, Integer> cubes = group.getValue();
            pieces.add(new Piece(kind, left, blinks, CarMesh.of(cubes), CarMesh.of(scaled(cubes, kind.onRoof() ? DARK : DIM)),
                    CarMesh.of(tinted(cubes, kind == Kind.BAR_RED ? RED : kind == Kind.BAR_BLUE ? BLUE : AMBER)), CarMesh.of(tinted(cubes, RED)), CarMesh.of(tinted(cubes, WHITE))));
        }
        return new CarLamps(CarMesh.of(rest), pieces);
    }

    private static int r(int argb) {
        return argb >> 16 & 255;
    }

    private static int g(int argb) {
        return argb >> 8 & 255;
    }

    private static int b(int argb) {
        return argb & 255;
    }

    static boolean red(int argb) {
        return r(argb) >= 140 && g(argb) <= 110 && b(argb) <= 110 && r(argb) > 2 * g(argb);
    }

    static boolean blue(int argb) {
        return b(argb) >= 180 && r(argb) <= 120 && g(argb) <= 150;
    }

    static boolean amber(int argb) {
        return r(argb) >= 200 && g(argb) >= 100 && g(argb) <= 190 && b(argb) <= 90;
    }

    static boolean head(int argb) {
        return r(argb) >= 245 && g(argb) >= 235 && b(argb) >= 150;
    }

    static boolean reverse(int argb) {
        return Math.min(r(argb), Math.min(g(argb), b(argb))) >= 225;
    }

    /** Every cube in the new colour, keeping a little of how light or dark each was against the others. */
    private static Map<Integer, Integer> tinted(Map<Integer, Integer> cubes, int colour) {
        int brightest = 1;
        for (int argb : cubes.values()) {
            brightest = Math.max(brightest, r(argb) + g(argb) + b(argb));
        }
        Map<Integer, Integer> out = new HashMap<>();
        for (Map.Entry<Integer, Integer> cube : cubes.entrySet()) {
            int argb = cube.getValue();
            float light = 0.75F + 0.25F * (r(argb) + g(argb) + b(argb)) / brightest;
            out.put(cube.getKey(), times(colour, light));
        }
        return out;
    }

    private static Map<Integer, Integer> scaled(Map<Integer, Integer> cubes, float by) {
        Map<Integer, Integer> out = new HashMap<>();
        cubes.forEach((key, argb) -> out.put(key, times(argb, by)));
        return out;
    }

    private static int times(int argb, float by) {
        return argb & 0xFF000000 | Math.min(255, (int) (r(argb) * by)) << 16 | Math.min(255, (int) (g(argb) * by)) << 8
                | Math.min(255, (int) (b(argb) * by));
    }
}
