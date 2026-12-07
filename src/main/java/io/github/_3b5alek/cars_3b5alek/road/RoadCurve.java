package io.github._3b5alek.cars_3b5alek.road;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The geometry of one road between two chosen blocks. The centre line is a Bezier curve that leaves the start
 * and reaches the end in the chosen directions. Plain Java so it can be tested without the game.
 *
 * <p>Words used here: "s" is the distance along the centre line; "v" is the distance across the road in
 * columns, so column i of the road covers v from i to i + 1.
 */
public final class RoadCurve {
    public static final int MAX_LENGTH = 128;

    private static final double STEP = 0.25;
    private static final int FINE = 2048;
    public enum Problem {
        NONE, TOO_SHORT, BEHIND, TOO_TURNED, TOO_SHARP, TOO_LONG, TOO_STEEP
    }

    /** A point on the centre line with the direction of travel there. */
    public record Sample(double x, double z, double dirX, double dirZ, double s) {
    }

    /**
     * One block of the new road.
     *
     * @param quarters height of the surface in quarter blocks above y = 0
     * @param letter what the road has here, see {@link RoadType}
     * @param s distance along the road
     */
    public record Cell(int x, int z, int quarters, char letter, double s) {
        public boolean sidewalk() {
            return this.letter == 's';
        }
    }

    private final String columns;
    private final List<Sample> samples = new ArrayList<>();
    private final double length;
    private final int startQuarters;
    private final int rise;
    private final boolean straight;
    private final Problem problem;

    private RoadCurve(int x0, int y0, int z0, int direction0, int x1, int y1, int z1, int direction1, String columns) {
        this.columns = columns;
        this.startQuarters = (y0 + 1) * 4;
        this.rise = (y1 - y0) * 4;

        double startX = x0 + 0.5;
        double startZ = z0 + 0.5;
        double endX = x1 + 0.5;
        double endZ = z1 + 0.5;
        double chord = Math.hypot(endX - startX, endZ - startZ);
        int steps = Math.abs(direction0 - direction1) % 8;
        int turn = Math.min(steps, 8 - steps);
        double handle = chord / (3 * Math.pow(Math.cos(turn * Math.PI / 16), 2));
        double[] bx = {startX, startX + RoadDirection.x(direction0) * handle,
                endX - RoadDirection.x(direction1) * handle, endX};
        double[] bz = {startZ, startZ + RoadDirection.z(direction0) * handle,
                endZ - RoadDirection.z(direction1) * handle, endZ};

        // Walk the curve finely to learn its length and its sharpest bend.
        double[] reached = new double[FINE + 1];
        double sharpest = 0;
        for (int i = 0; i <= FINE; i++) {
            double t = (double) i / FINE;
            if (i > 0) {
                double before = (double) (i - 1) / FINE;
                reached[i] = reached[i - 1] + Math.hypot(point(bx, t) - point(bx, before),
                        point(bz, t) - point(bz, before));
            }
            double vx = slope(bx, t);
            double vz = slope(bz, t);
            double speed = Math.hypot(vx, vz);
            if (speed > 1.0E-6) {
                sharpest = Math.max(sharpest,
                        Math.abs(vx * bend(bz, t) - vz * bend(bx, t)) / (speed * speed * speed));
            }
        }
        this.length = reached[FINE];
        this.straight = direction0 == direction1 && direction0 % 2 == 0
                && Math.abs((endX - startX) * RoadDirection.z(direction0)
                        - (endZ - startZ) * RoadDirection.x(direction0)) < 1.0E-6;
        this.problem = judge(chord, turn, sharpest,
                (endX - startX) * RoadDirection.x(direction0) + (endZ - startZ) * RoadDirection.z(direction0),
                (endX - startX) * RoadDirection.x(direction1) + (endZ - startZ) * RoadDirection.z(direction1));
        if (this.problem == Problem.TOO_SHORT || this.problem == Problem.TOO_LONG) {
            return;
        }

        // Evenly spaced points, plus half a block straight on past each end so the end blocks are covered.
        samples.add(new Sample(startX - RoadDirection.x(direction0) * 0.5, startZ - RoadDirection.z(direction0) * 0.5,
                RoadDirection.x(direction0), RoadDirection.z(direction0), -0.5));
        int count = (int) Math.ceil(this.length / STEP);
        int i = 0;
        for (int n = 0; n <= count; n++) {
            double s = this.length * n / count;
            while (i < FINE - 1 && reached[i + 1] < s) {
                i++;
            }
            double span = reached[i + 1] - reached[i];
            double t = (i + (span > 0 ? (s - reached[i]) / span : 0)) / FINE;
            double vx = slope(bx, t);
            double vz = slope(bz, t);
            double speed = Math.hypot(vx, vz);
            samples.add(speed > 1.0E-6
                    ? new Sample(point(bx, t), point(bz, t), vx / speed, vz / speed, s)
                    : new Sample(point(bx, t), point(bz, t), RoadDirection.x(direction0),
                            RoadDirection.z(direction0), s));
        }
        samples.add(new Sample(endX + RoadDirection.x(direction1) * 0.5, endZ + RoadDirection.z(direction1) * 0.5,
                RoadDirection.x(direction1), RoadDirection.z(direction1), this.length + 0.5));
    }

    /** A road whose centre line was worked out elsewhere, such as a highway. The caller decides its height. */
    private RoadCurve(List<Sample> samples, double length, String columns) {
        this.columns = columns;
        this.samples.addAll(samples);
        this.length = length;
        this.startQuarters = 0;
        this.rise = 0;
        this.straight = false;
        this.problem = Problem.NONE;
    }

    public static RoadCurve along(List<Sample> samples, double length, String columns) {
        return new RoadCurve(samples, length, columns);
    }

    public static RoadCurve between(int x0, int y0, int z0, int direction0, int x1, int y1, int z1, int direction1,
            String columns) {
        return new RoadCurve(x0, y0, z0, direction0, x1, y1, z1, direction1, columns);
    }

    private Problem judge(double chord, int turn, double sharpest, double aheadOfStart, double behindEnd) {
        if (chord < 1.5) {
            return Problem.TOO_SHORT;
        }
        if (this.length > MAX_LENGTH - 1 + 1.0E-6) {
            return Problem.TOO_LONG;
        }
        if (aheadOfStart <= 0 || behindEnd <= 0) {
            return Problem.BEHIND;
        }
        if (turn > 2) {
            return Problem.TOO_TURNED;
        }
        if (sharpest * minimumRadius() > 1) {
            return Problem.TOO_SHARP;
        }
        if (Math.abs(this.rise) > this.length + 1.0E-6) {
            return Problem.TOO_STEEP;
        }
        return Problem.NONE;
    }

    private static double point(double[] p, double t) {
        double u = 1 - t;
        return u * u * u * p[0] + 3 * u * u * t * p[1] + 3 * u * t * t * p[2] + t * t * t * p[3];
    }

    private static double slope(double[] p, double t) {
        double u = 1 - t;
        return 3 * u * u * (p[1] - p[0]) + 6 * u * t * (p[2] - p[1]) + 3 * t * t * (p[3] - p[2]);
    }

    private static double bend(double[] p, double t) {
        return 6 * (1 - t) * (p[2] - 2 * p[1] + p[0]) + 6 * t * (p[3] - 2 * p[2] + p[1]);
    }

    public Problem problem() {
        return this.problem;
    }

    public double length() {
        return this.length;
    }

    /** True for a road running exactly north-south or east-west, which needs no curve blocks. */
    public boolean isStraight() {
        return this.straight;
    }

    /** Smallest radius of the centre line this road's width allows. */
    public double minimumRadius() {
        return this.columns.length() / 2.0 + 2;
    }

    /** Shortest road that can reach the end height. */
    public int lengthNeeded() {
        return Math.abs(this.rise) + 1;
    }

    /** Points along the centre line, for drawing the preview. Empty if the road is too short or too long. */
    public List<Sample> samples() {
        return this.samples;
    }

    /** How far along the road the point of the centre line closest to this position is. */
    public double distanceNear(double x, double z) {
        double best = 0;
        double closest = Double.MAX_VALUE;
        for (Sample sample : this.samples) {
            double distance = Math.hypot(sample.x() - x, sample.z() - z);
            if (distance < closest) {
                closest = distance;
                best = sample.s();
            }
        }
        return best;
    }

    /** Height of the road surface at this distance, in quarter blocks above y = 0. */
    public int surfaceQuarters(double s) {
        if (this.length <= 0) {
            return this.startQuarters;
        }
        double share = Math.max(0, Math.min(1, s / this.length));
        return this.startQuarters + (int) Math.floor(this.rise * share + 0.5);
    }

    /** How far to the right of the centre line a position across the road is. */
    public double offsetAt(double v) {
        return v - 0.5 - this.columns.length() / 2;
    }

    /** Every block of the road. Empty if the road is too short or too long. */
    public List<Cell> cells() {
        Map<Long, Found> found = new LinkedHashMap<>();
        findCells(found);
        List<Cell> cells = new ArrayList<>(found.size());
        for (Found cell : found.values()) {
            cells.add(new Cell(cell.x, cell.z, surfaceQuarters(cell.s), cell.letter, cell.s));
        }
        return cells;
    }

    private static final class Found {
        int x;
        int z;
        char letter;
        double s;
        double distance;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** A block belongs to the road if its centre, seen from the nearest part of the centre line, is within it. */
    private void findCells(Map<Long, Found> found) {
        int width = this.columns.length();
        double reach = width / 2.0 + 1.5;
        Map<Long, Found> nearest = new LinkedHashMap<>();
        for (int i = 0; i + 1 < this.samples.size(); i++) {
            Sample a = this.samples.get(i);
            Sample b = this.samples.get(i + 1);
            double dx = b.x - a.x;
            double dz = b.z - a.z;
            double squared = dx * dx + dz * dz;
            if (squared < 1.0E-9) {
                continue;
            }
            for (int x = (int) Math.floor(Math.min(a.x, b.x) - reach); x <= Math.max(a.x, b.x) + reach; x++) {
                for (int z = (int) Math.floor(Math.min(a.z, b.z) - reach); z <= Math.max(a.z, b.z) + reach; z++) {
                    double px = x + 0.5 - a.x;
                    double pz = z + 0.5 - a.z;
                    double along = (px * dx + pz * dz) / squared;
                    double held = Math.max(0, Math.min(1, along));
                    double distance = Math.hypot(px - dx * held, pz - dz * held);
                    Found cell = nearest.get(key(x, z));
                    if (distance > reach || cell != null && cell.distance <= distance + 1.0E-9) {
                        continue;
                    }
                    if (cell == null) {
                        cell = new Found();
                        cell.x = x;
                        cell.z = z;
                        nearest.put(key(x, z), cell);
                    }
                    double length = Math.sqrt(squared);
                    double dirX = dx / length;
                    double dirZ = dz / length;
                    // Right of travel is (-dirZ, dirX).
                    double right = -px * dirZ + pz * dirX;
                    boolean pastEnd = i == 0 && along < 0 || i == this.samples.size() - 2 && along > 1 + 1.0E-9;
                    double v = right + 0.5 + width / 2;
                    int column = (int) Math.floor(v + 1.0E-9);
                    cell.distance = distance;
                    cell.letter = !pastEnd && column >= 0 && column < width ? this.columns.charAt(column) : 0;
                    cell.s = a.s + (b.s - a.s) * held;
                }
            }
        }
        for (Map.Entry<Long, Found> entry : nearest.entrySet()) {
            if (entry.getValue().letter != 0) {
                found.put(entry.getKey(), entry.getValue());
            }
        }
    }
}
