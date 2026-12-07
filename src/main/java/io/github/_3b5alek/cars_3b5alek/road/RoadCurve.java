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

    /** Kinds of shapes a curve block draws on top of itself. */
    public static final int ASPHALT = 0;
    public static final int SIDEWALK = 1;
    public static final int YELLOW = 2;
    public static final int WHITE = 3;
    public static final int CURB = 4;

    /** Shape corners are stored in 256ths of a block. */
    public static final int UNITS = 256;

    private static final double STEP = 0.25;
    private static final int FINE = 2048;
    private static final double LINE_HALF = 1.0 / 16;
    private static final double CURB_WIDTH = 4.0 / 16;
    private static final double DASH_FROM = 3.0 / 16;
    private static final double DASH_TO = 13.0 / 16;

    public enum Problem {
        NONE, TOO_SHORT, BEHIND, TOO_TURNED, TOO_SHARP, TOO_LONG, TOO_STEEP
    }

    /** A point on the centre line with the direction of travel there. */
    public record Sample(double x, double z, double dirX, double dirZ, double s) {
    }

    /**
     * One block of road surface.
     *
     * @param quarters height of the surface in quarter blocks above y = 0
     * @param heading direction of the road here, as a view angle in degrees
     * @param offset how far this block is to the right of the centre line, in 256ths of a block
     * @param shapes flattened polygons: a header (kind &lt;&lt; 8 | corners) then each corner as x &lt;&lt; 16 | z
     */
    public record Cell(int x, int z, int quarters, boolean sidewalk, char letter, double s, int heading, int offset,
            int[] shapes) {
        public int y() {
            return Math.floorDiv(this.quarters - 1, 4);
        }

        /** 0 for a full block, otherwise how many quarter layers the surface block has. */
        public int layers() {
            return Math.floorMod(this.quarters, 4);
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

    /** Every block of the road with the shapes it has to draw. Only for roads without a problem. */
    public List<Cell> cells() {
        Map<Long, Found> found = new LinkedHashMap<>();
        findCells(found);
        if (!this.straight) {
            addShapes(found);
        }
        List<Cell> cells = new ArrayList<>(found.size());
        for (Found cell : found.values()) {
            cells.add(new Cell(cell.x, cell.z, surfaceQuarters(cell.s), cell.sidewalk(), cell.letter, cell.s,
                    cell.heading, cell.offset, cell.shapes.stream().mapToInt(Integer::intValue).toArray()));
        }
        return cells;
    }

    private static final class Found {
        int x;
        int z;
        char letter;
        double s;
        double distance;
        int heading;
        int offset;
        final List<Integer> shapes = new ArrayList<>();

        boolean sidewalk() {
            return this.letter == 's';
        }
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
                    cell.heading = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dirX, dirZ))), 360);
                    cell.offset = (int) Math.round(right * UNITS);
                }
            }
        }
        for (Map.Entry<Long, Found> entry : nearest.entrySet()) {
            if (entry.getValue().letter != 0) {
                found.put(entry.getKey(), entry.getValue());
            }
        }
    }

    private void addShapes(Map<Long, Found> found) {
        int width = this.columns.length();
        // Surfaces first, then paint, then curbs, so each block lists them in drawing order.
        for (int from = 0; from < width;) {
            boolean sidewalk = this.columns.charAt(from) == 's';
            int to = from + 1;
            while (to < width && this.columns.charAt(to) == 's' == sidewalk) {
                to++;
            }
            addBand(found, sidewalk ? SIDEWALK : ASPHALT, from, to, false);
            from = to;
        }
        for (int column = 0; column < width; column++) {
            char letter = this.columns.charAt(column);
            int paint = switch (letter) {
                case 'y', 'Y' -> YELLOW;
                case 'd', 'e' -> WHITE;
                default -> -1;
            };
            if (paint >= 0) {
                addBand(found, paint, column + 0.5 - LINE_HALF, column + 0.5 + LINE_HALF,
                        letter == 'y' || letter == 'd');
            }
        }
        for (int column = 0; column < width; column++) {
            int side = RoadType.curbSide(this.columns, column);
            if (side != 0) {
                double from = side < 0 ? column : column + 1 - CURB_WIDTH;
                addBand(found, CURB, from, from + CURB_WIDTH, false);
            }
        }
    }

    /** Cuts a strip running along the road into the part that falls in each block. */
    private void addBand(Map<Long, Found> found, int kind, double fromV, double toV, boolean dashed) {
        double near = offsetAt(fromV);
        double far = offsetAt(toV);
        for (int i = 0; i + 1 < this.samples.size(); i++) {
            Sample a = this.samples.get(i);
            Sample b = this.samples.get(i + 1);
            if (b.s - a.s < 1.0E-9) {
                continue;
            }
            if (!dashed) {
                addQuad(found, kind, a, b, 0, 1, near, far);
                continue;
            }
            // One dash in the middle of every block of length, matching the straight line textures.
            for (int dash = (int) Math.floor(a.s + 0.5) - 1; dash - 0.5 + DASH_FROM < b.s; dash++) {
                double first = Math.max(a.s, dash - 0.5 + DASH_FROM);
                double last = Math.min(b.s, dash - 0.5 + DASH_TO);
                if (last > first) {
                    addQuad(found, kind, a, b, (first - a.s) / (b.s - a.s), (last - a.s) / (b.s - a.s), near, far);
                }
            }
        }
    }

    private void addQuad(Map<Long, Found> found, int kind, Sample a, Sample b, double t0, double t1, double near,
            double far) {
        double[][] first = across(a, near, far);
        double[][] second = across(b, near, far);
        double[][] quad = {
                mix(first[0], second[0], t0), mix(first[1], second[1], t0),
                mix(first[1], second[1], t1), mix(first[0], second[0], t1)};
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (double[] corner : quad) {
            minX = Math.min(minX, corner[0]);
            maxX = Math.max(maxX, corner[0]);
            minZ = Math.min(minZ, corner[1]);
            maxZ = Math.max(maxZ, corner[1]);
        }
        for (int x = (int) Math.floor(minX); x < maxX; x++) {
            for (int z = (int) Math.floor(minZ); z < maxZ; z++) {
                Found cell = found.get(key(x, z));
                // A block already of this surface needs nothing drawn over it.
                if (cell == null || kind == SIDEWALK && cell.sidewalk() || kind == ASPHALT && !cell.sidewalk()) {
                    continue;
                }
                List<double[]> clipped = clip(quad, x, z);
                if (clipped.size() < 3 || Math.abs(area(clipped)) < 2.0E-4) {
                    continue;
                }
                cell.shapes.add(kind << 8 | clipped.size());
                for (double[] corner : clipped) {
                    cell.shapes.add((int) Math.round((corner[0] - x) * UNITS) << 16
                            | (int) Math.round((corner[1] - z) * UNITS));
                }
            }
        }
    }

    private static double[][] across(Sample sample, double near, double far) {
        return new double[][] {
                {sample.x - sample.dirZ * near, sample.z + sample.dirX * near},
                {sample.x - sample.dirZ * far, sample.z + sample.dirX * far}};
    }

    private static double[] mix(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
    }

    /** The part of a polygon inside the block at (x, z). */
    private static List<double[]> clip(double[][] polygon, int x, int z) {
        List<double[]> points = new ArrayList<>(List.of(polygon));
        for (int edge = 0; edge < 4 && !points.isEmpty(); edge++) {
            int axis = edge / 2;
            double limit = (axis == 0 ? x : z) + edge % 2;
            double sign = edge % 2 == 0 ? 1 : -1;
            List<double[]> kept = new ArrayList<>(points.size() + 1);
            for (int i = 0; i < points.size(); i++) {
                double[] from = points.get(i);
                double[] to = points.get((i + 1) % points.size());
                double inFrom = (from[axis] - limit) * sign;
                double inTo = (to[axis] - limit) * sign;
                if (inFrom >= 0) {
                    kept.add(from);
                }
                if (inFrom >= 0 != inTo >= 0) {
                    kept.add(mix(from, to, inFrom / (inFrom - inTo)));
                }
            }
            points = kept;
        }
        return points;
    }

    private static double area(List<double[]> points) {
        double twice = 0;
        for (int i = 0; i < points.size(); i++) {
            double[] a = points.get(i);
            double[] b = points.get((i + 1) % points.size());
            twice += a[0] * b[1] - b[0] * a[1];
        }
        return twice / 2;
    }
}
