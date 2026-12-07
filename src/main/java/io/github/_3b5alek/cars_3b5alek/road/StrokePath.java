package io.github._3b5alek.cars_3b5alek.road;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns the blocks a player swept over into a clean line of straights, diagonals and 45-degree bends.
 * Plain Java on purpose (no Minecraft classes), so it can be tested alone and ports unchanged.
 *
 * <p>Directions are numbered clockwise: 0 north, 1 north-east, 2 east, ... 7 north-west.
 */
public final class StrokePath {
    /** A column of the world, seen from above. */
    public record Cell(int x, int z) {
        int distance(Cell other) {
            return Math.max(Math.abs(x - other.x), Math.abs(z - other.z));
        }
    }

    /** What to paint in one cell: a shape, turned {@code quarterTurns} times clockwise. */
    public record Piece(RoadShape shape, int quarterTurns) {
    }

    /** Adds a cell, filling any gap, and rubbing out the tail if the player drew back over it. */
    public static void extend(List<Cell> path, Cell next, int maxCells) {
        if (path.isEmpty()) {
            path.add(next);
            return;
        }
        Cell from = path.get(path.size() - 1);
        int steps = from.distance(next);
        for (int i = 1; i <= steps; i++) {
            Cell cell = new Cell(
                    from.x() + Math.round((next.x() - from.x()) * (float) i / steps),
                    from.z() + Math.round((next.z() - from.z()) * (float) i / steps));
            int seen = path.indexOf(cell);
            if (seen >= 0) {
                path.subList(seen + 1, path.size()).clear();
            } else if (path.size() < maxCells) {
                path.add(cell);
            }
        }
    }

    /** Removes square corners and one-block wobbles, leaving only straight steps and 45-degree changes. */
    public static List<Cell> tidy(List<Cell> raw) {
        List<Cell> path = new ArrayList<>(raw);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = 1; i < path.size() - 1; i++) {
                Cell before = path.get(i - 1);
                Cell here = path.get(i);
                Cell after = path.get(i + 1);
                if (before.distance(after) <= 1) {
                    // A corner or a spur: the neighbours already touch, so this cell is not needed.
                    path.remove(i);
                    if (before.equals(after)) {
                        path.remove(i);
                    }
                    changed = true;
                    break;
                }
                int dx = after.x() - before.x();
                int dz = after.z() - before.z();
                if ((dx == 0 && Math.abs(dz) == 2) || (dz == 0 && Math.abs(dx) == 2)) {
                    Cell middle = new Cell(before.x() + dx / 2, before.z() + dz / 2);
                    if (!middle.equals(here)) {
                        path.set(i, middle);
                        changed = true;
                        break;
                    }
                }
            }
        }
        return path;
    }

    /** One piece per cell of a tidy path. {@code fallbackDirection} (0, 2, 4 or 6) is used for a single block. */
    public static List<Piece> pieces(List<Cell> path, int fallbackDirection) {
        List<Piece> pieces = new ArrayList<>(path.size());
        for (int i = 0; i < path.size(); i++) {
            Cell here = path.get(i);
            Integer back = i > 0 ? direction(here, path.get(i - 1)) : null;
            Integer ahead = i < path.size() - 1 ? direction(here, path.get(i + 1)) : null;
            if (back == null && ahead == null) {
                ahead = fallbackDirection;
            }
            // The two ends of a stroke carry straight on to the edge of their block.
            if (back == null) {
                back = (ahead + 4) % 8;
            }
            if (ahead == null) {
                ahead = (back + 4) % 8;
            }
            pieces.add(piece(back, ahead));
        }
        return pieces;
    }

    /** The piece whose line joins the two given directions. */
    static Piece piece(int a, int b) {
        for (RoadShape shape : RoadShape.values()) {
            for (int turns = 0; turns < 4; turns++) {
                int first = (shape.firstEnd() + 2 * turns) % 8;
                int second = (shape.secondEnd() + 2 * turns) % 8;
                if ((first == a && second == b) || (first == b && second == a)) {
                    return new Piece(shape, turns);
                }
            }
        }
        // Not reachable for a tidy path; fall back to a straight rather than fail.
        return new Piece(RoadShape.STRAIGHT, (a % 4) / 2);
    }

    static int direction(Cell from, Cell to) {
        int dx = Integer.signum(to.x() - from.x());
        int dz = Integer.signum(to.z() - from.z());
        int[][] table = {{7, 0, 1}, {6, -1, 2}, {5, 4, 3}};
        return table[dz + 1][dx + 1];
    }

    private StrokePath() {
    }
}
