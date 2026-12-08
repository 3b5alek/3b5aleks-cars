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
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int slice = low[axis]; slice <= high[axis]; slice++) {
                    mesh.addSlice(cubes, low, high, axis, sign, slice);
                }
            }
        }
        return mesh;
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
        (isGlass(colour) ? glass : solid).add(new Quad(corners, normal[0], normal[1], normal[2], colour));
    }

    private static boolean isGlass(int argb) {
        return argb >>> 24 != 255;
    }
}
