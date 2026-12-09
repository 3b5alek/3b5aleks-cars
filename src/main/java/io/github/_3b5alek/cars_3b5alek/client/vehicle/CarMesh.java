package io.github._3b5alek.cars_3b5alek.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Turns a grid of cubes into the flat rectangles to draw: only faces that can be seen, with
 * neighbouring faces of one colour joined. Glass is kept apart because it is drawn see-through.
 * No Minecraft classes in here.
 */
public record CarMesh(List<Quad> solid, List<Quad> glass) {
    /**
     * Four corners (x, y, z each, in grid units), counter-clockwise seen from outside,
     * and the direction the face points.
     */
    public record Quad(int[] corners, int nx, int ny, int nz, int argb) {
        Quad scaled(int factor) {
            int[] bigger = corners.clone();
            for (int i = 0; i < bigger.length; i++) {
                bigger[i] *= factor;
            }
            return new Quad(bigger, nx, ny, nz, argb);
        }
    }

    public static CarMesh of(Map<Integer, Integer> cubes) {
        CarMesh mesh = new CarMesh(new ArrayList<>(), new ArrayList<>());
        int[] low = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] high = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (int key : cubes.keySet()) {
            int[] at = {CarShape.x(key), CarShape.y(key), CarShape.z(key)};
            for (int i = 0; i < 3; i++) {
                low[i] = Math.min(low[i], at[i]);
                high[i] = Math.max(high[i], at[i]);
            }
        }
        if (cubes.isEmpty()) {
            return mesh;
        }
        cubes = mesh.smoothGlass(cubes);
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int slice = low[axis]; slice <= high[axis]; slice++) {
                    mesh.addSlice(cubes, low, high, axis, sign, slice);
                }
            }
        }
        return mesh;
    }

    /**
     * The same shape with less detail, for cars far away: each {@code factor}-sided cube of the grid becomes one
     * cube, kept when at least a quarter of it is filled, in its most common colour. Thin panels survive; the
     * many small faces of patterns and the cabin go. Corners come back in the full grid's units.
     */
    public static CarMesh coarse(Map<Integer, Integer> cubes, int factor) {
        Map<Integer, Map<Integer, Integer>> counts = new java.util.HashMap<>();
        for (Map.Entry<Integer, Integer> cube : cubes.entrySet()) {
            int key = cube.getKey();
            int big = CarShape.key(Math.floorDiv(CarShape.x(key), factor), Math.floorDiv(CarShape.y(key), factor),
                    Math.floorDiv(CarShape.z(key), factor));
            counts.computeIfAbsent(big, k -> new java.util.HashMap<>()).merge(cube.getValue(), 1, Integer::sum);
        }
        Map<Integer, Integer> coarse = new java.util.HashMap<>();
        int needed = Math.max(1, factor * factor * factor / 4);
        for (Map.Entry<Integer, Map<Integer, Integer>> cell : counts.entrySet()) {
            int filled = 0;
            int best = 0;
            int colour = 0;
            for (Map.Entry<Integer, Integer> c : cell.getValue().entrySet()) {
                filled += c.getValue();
                // Solid colours win over glass, so a far car is not see-through in patches.
                int weight = c.getValue() * (isGlass(c.getKey()) ? 1 : 2);
                if (weight > best) {
                    best = weight;
                    colour = c.getKey();
                }
            }
            if (filled >= needed) {
                coarse.put(cell.getKey(), colour);
            }
        }
        CarMesh small = of(coarse);
        CarMesh scaled = new CarMesh(new ArrayList<>(small.solid.size()), new ArrayList<>(small.glass.size()));
        for (Quad quad : small.solid) {
            scaled.solid.add(quad.scaled(factor));
        }
        for (Quad quad : small.glass) {
            scaled.glass.add(quad.scaled(factor));
        }
        return scaled;
    }

    /** All faces of one layer that point one way. */
    private void addSlice(Map<Integer, Integer> cubes, int[] low, int[] high, int axis, int sign, int slice) {
        int u = (axis + 1) % 3;
        int v = (axis + 2) % 3;
        int width = high[u] - low[u] + 1;
        int height = high[v] - low[v] + 1;
        Integer[][] faces = new Integer[width][height];
        int[] at = new int[3];
        at[axis] = slice;
        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                at[u] = low[u] + i;
                at[v] = low[v] + j;
                Integer colour = cubes.get(CarShape.key(at[0], at[1], at[2]));
                if (colour == null) {
                    continue;
                }
                at[axis] += sign;
                Integer next = cubes.get(CarShape.key(at[0], at[1], at[2]));
                at[axis] -= sign;
                if (next == null || isGlass(next) && !isGlass(colour)) {
                    faces[i][j] = colour;
                }
            }
        }
        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                Integer colour = faces[i][j];
                if (colour == null) {
                    continue;
                }
                int tall = 1;
                while (j + tall < height && colour.equals(faces[i][j + tall])) {
                    tall++;
                }
                int wide = 1;
                while (i + wide < width && sameColumn(faces[i + wide], j, tall, colour)) {
                    wide++;
                }
                for (int a = i; a < i + wide; a++) {
                    for (int b = j; b < j + tall; b++) {
                        faces[a][b] = null;
                    }
                }
                add(axis, sign, slice, low[u] + i, low[v] + j, wide, tall, colour);
            }
        }
    }

    /** Glass is drawn this clear whatever the model file says (the user asked for clearer glass). */
    private static final int GLASS_ALPHA = 40;
    /** Rows of glass longer than this are side windows, not a windscreen. */
    private static final int PANE_DEPTH = 8;

    /**
     * Windscreens and rear windows are drawn in the model as stairs of glass cubes, one row per
     * sixteenth, which from the seat look like bands. Each such staircase, one column at a time,
     * becomes a single slanted pane from its lowest row to its highest, and its cubes are left out.
     * Neighbouring columns with the same slope are joined. Upright glass is left as it is.
     */
    private Map<Integer, Integer> smoothGlass(Map<Integer, Integer> cubes) {
        // column (x) -> row (y) -> glass z values
        Map<Integer, java.util.TreeMap<Integer, java.util.TreeSet<Integer>>> columns = new java.util.TreeMap<>();
        for (Map.Entry<Integer, Integer> cube : cubes.entrySet()) {
            if (isGlass(cube.getValue())) {
                int key = cube.getKey();
                columns.computeIfAbsent(CarShape.x(key), x -> new java.util.TreeMap<>())
                        .computeIfAbsent(CarShape.y(key), y -> new java.util.TreeSet<>()).add(CarShape.z(key));
            }
        }
        if (columns.isEmpty()) {
            return cubes;
        }
        Map<Integer, Integer> kept = new java.util.HashMap<>(cubes);
        // pane shape (y0, y1, outer z at bottom, outer z at top, front?) and colour -> columns using it
        Map<List<Integer>, java.util.TreeSet<Integer>> panes = new java.util.LinkedHashMap<>();
        for (var column : columns.entrySet()) {
            int x = column.getKey();
            for (int[] run : chains(column.getValue())) {
                // run: y0, y1, front z bottom, front z top, back z bottom, back z top (back is the last cube)
                boolean front = run[3] > run[2];
                boolean back = run[5] < run[4];
                if (front == back) {
                    continue;
                }
                int colour = 0;
                // The stretch of each row that belongs to this chain: between the two leaning edges.
                for (int y = run[0]; y <= run[1]; y++) {
                    float t = run[1] == run[0] ? 0 : (y - run[0]) / (float) (run[1] - run[0]);
                    float lo = run[2] + (run[3] - run[2]) * t - 1.5F;
                    float hi = run[4] + (run[5] - run[4]) * t + 1.5F;
                    for (int z : column.getValue().get(y)) {
                        if (z >= lo && z <= hi) {
                            Integer c = kept.remove(CarShape.key(x, y, z));
                            if (c != null) {
                                colour = c;
                            }
                        }
                    }
                }
                List<Integer> shape = front
                        ? List.of(run[0], run[1] + 1, run[2], run[3], 1, colour)
                        : List.of(run[0], run[1] + 1, run[4] + 1, run[5] + 1, 0, colour);
                panes.computeIfAbsent(shape, k -> new java.util.TreeSet<>()).add(x);
            }
        }
        for (var pane : panes.entrySet()) {
            List<Integer> p = pane.getKey();
            Integer start = null;
            Integer last = null;
            for (int x : pane.getValue()) {
                if (start != null && x != last + 1) {
                    addPane(p, start, last + 1);
                    start = null;
                }
                if (start == null) {
                    start = x;
                }
                last = x;
            }
            addPane(p, start, last + 1);
        }
        return kept;
    }

    /**
     * Stairs in one column: runs of glass along z, each short and touching a run in the row below.
     * One row can hold several (a windscreen and a rear window). Each chain is
     * {y0, y1, front z bottom, front z top, back z bottom, back z top}.
     */
    private static List<int[]> chains(java.util.TreeMap<Integer, java.util.TreeSet<Integer>> rows) {
        List<int[]> found = new ArrayList<>();
        List<int[]> open = new ArrayList<>();
        for (var row : rows.entrySet()) {
            int y = row.getKey();
            List<int[]> next = new ArrayList<>();
            for (int[] run : runs(row.getValue())) {
                boolean pane = run[1] - run[0] + 1 <= PANE_DEPTH;
                int[] chain = null;
                for (int[] c : open) {
                    if (pane && c[1] == y - 1 && run[0] <= c[5] + 3 && run[1] >= c[3] - 3 && !next.contains(c)) {
                        chain = c;
                        break;
                    }
                }
                if (chain != null) {
                    chain[1] = y;
                    chain[3] = run[0];
                    chain[5] = run[1];
                    next.add(chain);
                } else if (pane) {
                    next.add(new int[] {y, y, run[0], run[0], run[1], run[1]});
                }
            }
            for (int[] c : open) {
                if (!next.contains(c) && c[1] > c[0]) {
                    found.add(c);
                }
            }
            open = next;
        }
        for (int[] c : open) {
            if (c[1] > c[0]) {
                found.add(c);
            }
        }
        return found;
    }

    /** The unbroken stretches {first, last} of a row of z values. */
    private static List<int[]> runs(java.util.TreeSet<Integer> zs) {
        List<int[]> runs = new ArrayList<>();
        int[] run = null;
        for (int z : zs) {
            if (run != null && z == run[1] + 1) {
                run[1] = z;
            } else {
                run = new int[] {z, z};
                runs.add(run);
            }
        }
        return runs;
    }

    /** One slanted pane across columns x0 to x1, its outer face from (y0, zBottom) to (y1, zTop). */
    private void addPane(List<Integer> p, int x0, int x1) {
        int y0 = p.get(0);
        int y1 = p.get(1);
        int zb = p.get(2);
        int zt = p.get(3);
        boolean front = p.get(4) == 1;
        int[] corners = front
                ? new int[] {x0, y0, zb, x1, y0, zb, x1, y1, zt, x0, y1, zt}
                : new int[] {x1, y0, zb, x0, y0, zb, x0, y1, zt, x1, y1, zt};
        int colour = p.get(5) & 0xFFFFFF | GLASS_ALPHA << 24;
        glass.add(new Quad(corners, 0, front ? 1 : 1, front ? -1 : 1, colour));
    }

    private static boolean sameColumn(Integer[] column, int from, int count, Integer colour) {
        for (int j = from; j < from + count; j++) {
            if (!colour.equals(column[j])) {
                return false;
            }
        }
        return true;
    }

    private void add(int axis, int sign, int slice, int u0, int v0, int wide, int tall, int colour) {
        int u = (axis + 1) % 3;
        int v = (axis + 2) % 3;
        int[][] square = {{0, 0}, {wide, 0}, {wide, tall}, {0, tall}};
        int[] corners = new int[12];
        for (int c = 0; c < 4; c++) {
            // Faces pointing down the axis go round the other way.
            int[] step = square[sign > 0 ? c : 3 - c];
            corners[c * 3 + axis] = slice + (sign > 0 ? 1 : 0);
            corners[c * 3 + u] = u0 + step[0];
            corners[c * 3 + v] = v0 + step[1];
        }
        int[] normal = new int[3];
        normal[axis] = sign;
        if (isGlass(colour)) {
            glass.add(new Quad(corners, normal[0], normal[1], normal[2], colour & 0xFFFFFF | GLASS_ALPHA << 24));
        } else {
            solid.add(new Quad(corners, normal[0], normal[1], normal[2], colour));
        }
    }

    private static boolean isGlass(int argb) {
        return argb >>> 24 != 255;
    }
}
