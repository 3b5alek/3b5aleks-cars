package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.road.StrokePath.Cell;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Works out what a new road and the roads already there look like together, one column of the world at a time,
 * before any block is changed. No Minecraft calls, so junctions can be tested without the game.
 *
 * <p>The rules: asphalt always wins over sidewalk. Where the new road crosses or meets an old one there are no
 * lines. Where it merely carries on from an old road's end, the lines run through. Sidewalk squeezed between
 * roads becomes asphalt, and curbs are decided last, from the finished surfaces.
 */
public final class RoadRaster {
    public static final int NORTH = 1;
    public static final int EAST = 2;
    public static final int SOUTH = 4;
    public static final int WEST = 8;

    /** This close to an end that carries on from a road, lines are kept and painted. */
    private static final double END_ZONE = 0.75;
    /** Untouched columns around the new road that may need their curbs redone. */
    private static final int MARGIN = 2;

    public enum Kind {
        ASPHALT, SIDEWALK
    }

    /** A painted piece: the line letter of {@link RoadType}, its shape and how often it is turned. */
    public record Line(char letter, RoadShape shape, int quarterTurns) {
    }

    /**
     * One column of road surface.
     *
     * @param quarters height of the surface in quarter blocks above y = 0
     * @param line paint on asphalt, or null
     */
    public record Column(Kind kind, int quarters, Line line) {
    }

    /**
     * @param curbSides for sidewalk, which sides touch asphalt (0 means no curb)
     * @param added true if the new road covers this column, false if it is only a neighbour
     */
    public record Result(Column column, int curbSides, boolean added) {
    }

    private RoadRaster() {
    }

    /** All columns that have to be looked at, each with the height to look at: the new road and a margin. */
    public static Map<Cell, Integer> region(List<RoadCurve.Cell> cells) {
        Map<Cell, Integer> heights = new LinkedHashMap<>();
        for (RoadCurve.Cell cell : cells) {
            heights.put(new Cell(cell.x(), cell.z()), cell.quarters());
        }
        for (RoadCurve.Cell cell : cells) {
            for (int dx = -MARGIN; dx <= MARGIN; dx++) {
                for (int dz = -MARGIN; dz <= MARGIN; dz++) {
                    heights.putIfAbsent(new Cell(cell.x() + dx, cell.z() + dz), cell.quarters());
                }
            }
        }
        return heights;
    }

    /** The painted pieces of the new road, drawn with the same straights, diagonals and bends as the roller. */
    public static Map<Cell, Line> lines(RoadCurve curve, String columns) {
        return lines(curve, columns, new LinkedHashMap<>());
    }

    /** Also notes how far along the road each painted block is. */
    private static Map<Cell, Line> lines(RoadCurve curve, String columns, Map<Cell, Double> distances) {
        Map<Cell, Line> lines = new LinkedHashMap<>();
        List<RoadCurve.Sample> samples = curve.samples();
        for (int column = 0; column < columns.length(); column++) {
            char letter = columns.charAt(column);
            if (letter != 'y' && letter != 'Y' && letter != 'd' && letter != 'e') {
                continue;
            }
            double offset = curve.offsetAt(column + 0.5);
            List<Cell> path = new ArrayList<>();
            double heading = 0;
            for (int i = 0; i + 1 < samples.size(); i++) {
                RoadCurve.Sample a = samples.get(i);
                RoadCurve.Sample b = samples.get(i + 1);
                for (int step = 0; step <= 4; step++) {
                    double t = step / 4.0;
                    double s = a.s() + (b.s() - a.s()) * t;
                    if (s < -1.0E-6 || s > curve.length() + 1.0E-6) {
                        continue;
                    }
                    double dirX = a.dirX() + (b.dirX() - a.dirX()) * t;
                    double dirZ = a.dirZ() + (b.dirZ() - a.dirZ()) * t;
                    if (path.isEmpty()) {
                        heading = Math.toDegrees(Math.atan2(-dirX, dirZ));
                    }
                    double x = a.x() + (b.x() - a.x()) * t - dirZ * offset;
                    double z = a.z() + (b.z() - a.z()) * t + dirX * offset;
                    Cell cell = new Cell((int) Math.floor(x + 1.0E-6), (int) Math.floor(z + 1.0E-6));
                    distances.putIfAbsent(cell, s);
                    if (path.isEmpty() || !path.get(path.size() - 1).equals(cell)) {
                        StrokePath.extend(path, cell, Integer.MAX_VALUE);
                    }
                }
            }
            List<Cell> tidy = StrokePath.tidy(path);
            // A single block of line points the way the road does: north, east, south or west.
            int fallback = Math.floorMod((int) Math.round((heading - 180) / 90), 4) * 2;
            List<StrokePath.Piece> pieces = StrokePath.pieces(tidy, fallback);
            for (int i = 0; i < tidy.size(); i++) {
                lines.put(tidy.get(i), new Line(letter, pieces.get(i).shape(), pieces.get(i).quarterTurns()));
            }
        }
        return lines;
    }

    /**
     * @param old the road surfaces already in the world, for columns of {@link #region}
     * @return the finished surfaces: every column of the new road, and the old ones around it
     */
    public static Map<Cell, Result> merge(RoadCurve curve, List<RoadCurve.Cell> cells, String columns,
            Map<Cell, Column> old, boolean carriesOnAtStart, boolean carriesOnAtEnd) {
        Map<Cell, Double> distances = new LinkedHashMap<>();
        Map<Cell, Line> lines = lines(curve, columns, distances);
        Map<Cell, RoadCurve.Cell> added = new LinkedHashMap<>();
        for (RoadCurve.Cell cell : cells) {
            added.put(new Cell(cell.x(), cell.z()), cell);
        }
        // On a curve an outer line can fall just outside the road's blocks; those blocks join the road.
        lines.forEach((at, line) -> added.putIfAbsent(at, new RoadCurve.Cell(at.x(), at.z(),
                curve.surfaceQuarters(distances.get(at)), line.letter(), distances.get(at))));
        Map<Cell, Column> result = new LinkedHashMap<>(old);
        for (Map.Entry<Cell, RoadCurve.Cell> entry : added.entrySet()) {
            Cell at = entry.getKey();
            RoadCurve.Cell cell = entry.getValue();
            Column before = old.get(at);
            Line paint = lines.get(at);
            boolean joining = joins(curve, cell, carriesOnAtStart, carriesOnAtEnd);
            if (cell.sidewalk() && paint == null) {
                // A new sidewalk never closes off asphalt that is already there; that asphalt loses its paint.
                result.put(at, before != null && before.kind() == Kind.ASPHALT
                        ? new Column(Kind.ASPHALT, before.quarters(), joining ? before.line() : null)
                        : new Column(Kind.SIDEWALK, cell.quarters(), null));
                continue;
            }
            if (before != null) {
                if (!joining) {
                    paint = null;
                } else if (before.line() != null) {
                    paint = before.line();
                }
            }
            result.put(at, new Column(Kind.ASPHALT, cell.quarters(), paint));
        }
        openSqueezedSidewalk(result);

        Map<Cell, Result> finished = new LinkedHashMap<>();
        for (Map.Entry<Cell, Column> entry : result.entrySet()) {
            Column column = entry.getValue();
            int sides = column.kind() == Kind.SIDEWALK ? asphaltSides(result, entry.getKey()) : 0;
            finished.put(entry.getKey(), new Result(column, sides, added.containsKey(entry.getKey())));
        }
        return finished;
    }

    private static boolean joins(RoadCurve curve, RoadCurve.Cell cell, boolean atStart, boolean atEnd) {
        return cell.s() <= END_ZONE && atStart || cell.s() >= curve.length() - END_ZONE && atEnd;
    }

    /** Sidewalk with road on opposite sides or on three sides is a sliver left in a junction: pave it. */
    private static void openSqueezedSidewalk(Map<Cell, Column> columns) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Map.Entry<Cell, Column> entry : columns.entrySet()) {
                Column column = entry.getValue();
                if (column.kind() != Kind.SIDEWALK) {
                    continue;
                }
                int sides = asphaltSides(columns, entry.getKey());
                boolean opposite = (sides & (NORTH | SOUTH)) == (NORTH | SOUTH)
                        || (sides & (EAST | WEST)) == (EAST | WEST);
                if (opposite || Integer.bitCount(sides) >= 3) {
                    entry.setValue(new Column(Kind.ASPHALT, column.quarters(), null));
                    changed = true;
                }
            }
        }
    }

    private static int asphaltSides(Map<Cell, Column> columns, Cell at) {
        int[][] around = {{0, -1, NORTH}, {1, 0, EAST}, {0, 1, SOUTH}, {-1, 0, WEST}};
        int sides = 0;
        for (int[] side : around) {
            Column column = columns.get(new Cell(at.x() + side[0], at.z() + side[1]));
            if (column != null && column.kind() == Kind.ASPHALT) {
                sides |= side[2];
            }
        }
        return sides;
    }
}
