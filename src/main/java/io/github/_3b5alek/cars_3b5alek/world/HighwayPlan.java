package io.github._3b5alek.cars_3b5alek.world;

import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadRaster;
import io.github._3b5alek.cars_3b5alek.road.RoadType;
import io.github._3b5alek.cars_3b5alek.road.StrokePath;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the highways of one world run. The world is made one chunk at a time and in no fixed order, so everything
 * here depends only on the world seed and the shape the terrain will have, never on blocks already placed: any
 * two chunks then agree about the road that crosses both. No Minecraft calls, so it can be tested without the
 * game.
 *
 * <p>The network is a loose grid. Junctions ("nodes") lie about {@link #SPACING} blocks apart, each moved a bit
 * at random, and every node is joined to its east and south neighbour by a gentle S-shaped highway.
 */
public final class HighwayPlan {
    /** Average distance between junctions. With the jitter, neighbours are 500 to 700 blocks apart. */
    public static final int SPACING = 600;
    private static final int JITTER = 50;

    public static final String COLUMNS = RoadType.HIGHWAY.columns(RoadType.HIGHWAY.defaultWidth());
    private static final int HALF = COLUMNS.length() / 2;
    /** How far beyond the road the ground is shaped, so cuttings and embankments have sloped sides. */
    public static final int SIDE = 9;
    private static final int REACH = HALF + SIDE + 2;

    private static final double STATION = 4;
    /** Highways climb or drop one block per this many blocks, unless two junctions force it to be steeper. */
    private static final double RUN_PER_BLOCK = 12;
    /** This far from a junction the road is level, so the roads meet at one height. */
    private static final double LEVEL_AT_NODE = 28;
    private static final int TUNNEL_COVER = 12;
    private static final int BRIDGE_DROP = 9;
    private static final int SHORTEST_STRETCH = 4;

    /** The shape the terrain will have: the first free height above solid ground, ignoring water. */
    public interface Terrain {
        int height(int x, int z);
    }

    public enum Mode {
        GROUND, TUNNEL, BRIDGE
    }

    /** @param height first free height above the road at this junction */
    public record Node(int x, int z, int height) {
    }

    /**
     * What the highway does to one column of the world.
     *
     * @param road true on the road itself, false on the strip beside it
     * @param quarters height of the road surface here, in quarter blocks above y = 0
     * @param edge for columns beside the road, how many blocks from its edge (1 or more)
     * @param s distance along the highway
     * @param across distance from the centre line
     */
    public record Column(boolean road, int quarters, int edge, Mode mode, RoadRaster.Line line, double s,
            double across) {
    }

    private record Key(int i, int j, boolean east) {
    }

    private final long seed;
    private final int seaLevel;
    private final Terrain terrain;
    private final Map<Long, Node> nodes = new ConcurrentHashMap<>();
    private final Map<Key, Segment> segments = new ConcurrentHashMap<>();

    public HighwayPlan(long seed, int seaLevel, Terrain terrain) {
        this.seed = seed;
        this.seaLevel = seaLevel;
        this.terrain = terrain;
    }

    public static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** A number from -JITTER to JITTER that is always the same for this world and node. */
    private int jitter(int i, int j, int axis) {
        long h = this.seed ^ i * 0x9E3779B97F4A7C15L ^ j * 0xC2B2AE3D27D4EB4FL ^ (axis + 1) * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (int) Math.floorMod(h, (long) (2 * JITTER + 1)) - JITTER;
    }

    private int nodeX(int i, int j) {
        return i * SPACING + SPACING / 2 + jitter(i, j, 0);
    }

    private int nodeZ(int i, int j) {
        return j * SPACING + SPACING / 2 + jitter(i, j, 1);
    }

    public Node node(int i, int j) {
        return this.nodes.computeIfAbsent(key(i, j), k -> {
            int x = nodeX(i, j);
            int z = nodeZ(i, j);
            double sum = this.terrain.height(x, z) + this.terrain.height(x - 48, z) + this.terrain.height(x + 48, z)
                    + this.terrain.height(x, z - 48) + this.terrain.height(x, z + 48);
            return new Node(x, z, Math.max(this.seaLevel + 4, (int) Math.round(sum / 5)));
        });
    }

    /** The highway leaving node (i, j) eastwards or southwards. */
    public Segment segment(int i, int j, boolean east) {
        Key key = new Key(i, j, east);
        Segment known = this.segments.get(key);
        if (known != null) {
            return known;
        }
        // Far-away highways are forgotten now and then; they are worked out again the same if needed.
        if (this.segments.size() > 96) {
            this.segments.clear();
        }
        return this.segments.computeIfAbsent(key, k -> new Segment(node(i, j), node(east ? i + 1 : i, east ? j : j + 1),
                east));
    }

    /** What the highways do in one chunk: 256 entries indexed by z * 16 + x, or null if none comes near. */
    public Column[] chunk(int chunkX, int chunkZ) {
        int minX = chunkX << 4;
        int minZ = chunkZ << 4;
        Column[] columns = null;
        int ci = Math.floorDiv(minX, SPACING);
        int cj = Math.floorDiv(minZ, SPACING);
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                for (boolean east : new boolean[] {true, false}) {
                    // The cheap test first: where the two ends are says where the whole highway can be.
                    int x0 = nodeX(i, j);
                    int z0 = nodeZ(i, j);
                    int x1 = nodeX(east ? i + 1 : i, east ? j : j + 1);
                    int z1 = nodeZ(east ? i + 1 : i, east ? j : j + 1);
                    if (Math.max(x0, x1) + REACH < minX || Math.min(x0, x1) - REACH > minX + 15
                            || Math.max(z0, z1) + REACH < minZ || Math.min(z0, z1) - REACH > minZ + 15) {
                        continue;
                    }
                    Column[] part = segment(i, j, east).chunks().get(key(chunkX, chunkZ));
                    if (part == null) {
                        continue;
                    }
                    if (columns == null) {
                        columns = new Column[256];
                    }
                    for (int n = 0; n < 256; n++) {
                        if (part[n] != null && (columns[n] == null || stronger(part[n], columns[n]))) {
                            columns[n] = part[n];
                        }
                    }
                }
            }
        }
        return columns;
    }

    /** Where highways meet, road beats roadside and the nearer roadside wins. */
    private static boolean stronger(Column a, Column b) {
        return a.road() != b.road() ? a.road() : !a.road() && a.edge() < b.edge();
    }

    /** One highway between two neighbouring nodes. */
    public final class Segment {
        private final Node from;
        private final Node to;
        private final RoadCurve curve;
        private final List<RoadCurve.Sample> samples = new ArrayList<>();
        private final double length;
        private final double spacing;
        private final double[] heights;
        private final Mode[] modes;
        private volatile Map<Long, Column[]> chunks;

        private Segment(Node from, Node to, boolean east) {
            this.from = from;
            this.to = to;
            // A curve that leaves and arrives exactly along its axis, so junctions are square.
            double reach = (east ? to.x - from.x : to.z - from.z) / 3.0;
            double ax = east ? 1 : 0;
            double az = east ? 0 : 1;
            double[] bx = {from.x + 0.5, from.x + 0.5 + ax * reach, to.x + 0.5 - ax * reach, to.x + 0.5};
            double[] bz = {from.z + 0.5, from.z + 0.5 + az * reach, to.z + 0.5 - az * reach, to.z + 0.5};

            int fine = 4096;
            double[] reached = new double[fine + 1];
            for (int i = 1; i <= fine; i++) {
                reached[i] = reached[i - 1] + Math.hypot(at(bx, (double) i / fine) - at(bx, (double) (i - 1) / fine),
                        at(bz, (double) i / fine) - at(bz, (double) (i - 1) / fine));
            }
            this.length = reached[fine];

            this.samples.add(new RoadCurve.Sample(bx[0] - ax * 0.5, bz[0] - az * 0.5, ax, az, -0.5));
            int count = (int) Math.ceil(this.length / 0.25);
            int i = 0;
            for (int n = 0; n <= count; n++) {
                double s = this.length * n / count;
                while (i < fine - 1 && reached[i + 1] < s) {
                    i++;
                }
                double span = reached[i + 1] - reached[i];
                double t = (i + (span > 0 ? (s - reached[i]) / span : 0)) / fine;
                double vx = slope(bx, t);
                double vz = slope(bz, t);
                double speed = Math.hypot(vx, vz);
                this.samples.add(new RoadCurve.Sample(at(bx, t), at(bz, t), vx / speed, vz / speed, s));
            }
            this.samples.add(new RoadCurve.Sample(bx[3] + ax * 0.5, bz[3] + az * 0.5, ax, az, this.length + 0.5));
            this.curve = RoadCurve.along(this.samples, this.length, COLUMNS);

            int stations = (int) Math.ceil(this.length / STATION);
            this.spacing = this.length / stations;
            double[] ground = ground(stations);
            this.heights = profile(ground);
            this.modes = modes(ground, this.heights);
        }

        public double length() {
            return this.length;
        }

        public Node from() {
            return this.from;
        }

        public Node to() {
            return this.to;
        }

        /** The centre of the road at this distance. */
        public RoadCurve.Sample sample(double s) {
            int index = 1 + (int) Math.round(Math.max(0, Math.min(this.length, s)) / this.length
                    * (this.samples.size() - 3));
            return this.samples.get(index);
        }

        /** Height of the road surface in quarter blocks above y = 0. */
        public int quarters(double s) {
            double place = Math.max(0, Math.min(this.heights.length - 1, s / this.spacing));
            int low = Math.min(this.heights.length - 2, (int) place);
            double share = place - low;
            return (int) Math.floor((this.heights[low] * (1 - share) + this.heights[low + 1] * share) * 4 + 0.5);
        }

        public Mode mode(double s) {
            return this.modes[(int) Math.max(0, Math.min(this.modes.length - 1, Math.round(s / this.spacing)))];
        }

        /** Terrain height under the centre line at every station, read every other station. */
        private double[] ground(int stations) {
            double[] ground = new double[stations + 1];
            for (int n = 0; n <= stations; n += 2) {
                RoadCurve.Sample sample = sample(n * this.spacing);
                ground[n] = HighwayPlan.this.terrain.height((int) Math.floor(sample.x()), (int) Math.floor(sample.z()));
            }
            if (stations % 2 != 0) {
                ground[stations] = this.to.height;
            }
            for (int n = 1; n < stations; n += 2) {
                ground[n] = (ground[n - 1] + ground[n + 1]) / 2;
            }
            return ground;
        }

        /** The road follows the terrain loosely: smoothed, above the sea, and never steeper than the limit. */
        private double[] profile(double[] ground) {
            int last = ground.length - 1;
            double climb = Math.abs(this.to.height - this.from.height);
            double room = this.length - 2 * (LEVEL_AT_NODE + this.spacing);
            double run = climb * RUN_PER_BLOCK > room ? room / climb : RUN_PER_BLOCK;
            double step = this.spacing / run;
            double[] heights = new double[last + 1];
            for (int n = 0; n <= last; n++) {
                double sum = 0;
                for (int k = -6; k <= 6; k++) {
                    sum += ground[Math.max(0, Math.min(last, n + k))];
                }
                double s = n * this.spacing;
                double wanted = Math.max(HighwayPlan.this.seaLevel + 4, sum / 13);
                if (s <= LEVEL_AT_NODE) {
                    wanted = this.from.height;
                } else if (this.length - s <= LEVEL_AT_NODE) {
                    wanted = this.to.height;
                }
                // Stay within reach of both junctions.
                double fromStart = Math.max(0, s - LEVEL_AT_NODE) / run;
                double fromEnd = Math.max(0, this.length - s - LEVEL_AT_NODE) / run;
                double lowest = Math.max(this.from.height - fromStart, this.to.height - fromEnd);
                double highest = Math.min(this.from.height + fromStart, this.to.height + fromEnd);
                heights[n] = Math.max(lowest, Math.min(highest, wanted));
            }
            heights[0] = this.from.height;
            for (int n = 1; n <= last; n++) {
                heights[n] = Math.max(heights[n - 1] - step, Math.min(heights[n - 1] + step, heights[n]));
            }
            heights[last] = this.to.height;
            for (int n = last - 1; n >= 0; n--) {
                heights[n] = Math.max(heights[n + 1] - step, Math.min(heights[n + 1] + step, heights[n]));
            }
            return heights;
        }

        /** Deep under a hill is a tunnel, high above the ground or water is a bridge. No very short ones. */
        private Mode[] modes(double[] ground, double[] heights) {
            Mode[] modes = new Mode[ground.length];
            for (int n = 0; n < ground.length; n++) {
                double s = n * this.spacing;
                double over = heights[n] - ground[n];
                boolean water = ground[n] < HighwayPlan.this.seaLevel;
                if (s <= LEVEL_AT_NODE || this.length - s <= LEVEL_AT_NODE) {
                    modes[n] = Mode.GROUND;
                } else if (-over >= TUNNEL_COVER) {
                    modes[n] = Mode.TUNNEL;
                } else if (over >= BRIDGE_DROP || water && over >= 3) {
                    modes[n] = Mode.BRIDGE;
                } else {
                    modes[n] = Mode.GROUND;
                }
            }
            int start = 0;
            for (int n = 1; n <= modes.length; n++) {
                if (n == modes.length || modes[n] != modes[start]) {
                    if (modes[start] != Mode.GROUND && n - start < SHORTEST_STRETCH) {
                        for (int k = start; k < n; k++) {
                            modes[k] = Mode.GROUND;
                        }
                    }
                    start = n;
                }
            }
            return modes;
        }

        /** Every column this highway touches, grouped by chunk. Worked out once, when first needed. */
        public Map<Long, Column[]> chunks() {
            Map<Long, Column[]> known = this.chunks;
            if (known == null) {
                synchronized (this) {
                    known = this.chunks;
                    if (known == null) {
                        known = raster();
                        this.chunks = known;
                    }
                }
            }
            return known;
        }

        private Map<Long, Column[]> raster() {
            Map<StrokePath.Cell, RoadRaster.Line> lines = RoadRaster.lines(this.curve, COLUMNS);
            Map<StrokePath.Cell, Double> road = new LinkedHashMap<>();
            for (RoadCurve.Cell cell : this.curve.cells()) {
                road.put(new StrokePath.Cell(cell.x(), cell.z()), cell.s());
            }
            for (StrokePath.Cell at : lines.keySet()) {
                if (!road.containsKey(at)) {
                    road.put(at, this.curve.distanceNear(at.x() + 0.5, at.z() + 0.5));
                }
            }

            // Distance to the centre line for the road and the strip beside it: {distance, s}.
            Map<StrokePath.Cell, double[]> near = new HashMap<>();
            for (int n = 1; n < this.samples.size() - 1; n += 4) {
                RoadCurve.Sample sample = this.samples.get(n);
                int cx = (int) Math.floor(sample.x());
                int cz = (int) Math.floor(sample.z());
                for (int x = cx - REACH; x <= cx + REACH; x++) {
                    for (int z = cz - REACH; z <= cz + REACH; z++) {
                        double distance = Math.hypot(x + 0.5 - sample.x(), z + 0.5 - sample.z());
                        if (distance > HALF + 0.5 + SIDE) {
                            continue;
                        }
                        double[] best = near.computeIfAbsent(new StrokePath.Cell(x, z),
                                k -> new double[] {Double.MAX_VALUE, 0});
                        if (distance < best[0]) {
                            best[0] = distance;
                            best[1] = sample.s();
                        }
                    }
                }
            }
            road.forEach((at, s) -> near.computeIfAbsent(at, k -> new double[] {HALF, s}));

            Map<Long, Column[]> chunks = new HashMap<>();
            near.forEach((at, found) -> {
                Double along = road.get(at);
                double s = along != null ? along : found[1];
                // Past a junction only that junction's other highways shape the sides.
                if (along == null && (s <= 0.5 || s >= this.length - 0.5)) {
                    return;
                }
                boolean junction = inside(this.from, at) || inside(this.to, at);
                int edge = along != null ? 0 : Math.max(1, (int) Math.round(found[0] - HALF));
                Column column = new Column(along != null, quarters(s), edge, mode(s),
                        along != null && !junction ? lines.get(at) : null, s, found[0]);
                chunks.computeIfAbsent(key(at.x() >> 4, at.z() >> 4), k -> new Column[256])
                        [(at.z() & 15) * 16 + (at.x() & 15)] = column;
            });
            return chunks;
        }
    }

    private static boolean inside(Node node, StrokePath.Cell at) {
        return Math.abs(at.x() - node.x) <= HALF && Math.abs(at.z() - node.z) <= HALF;
    }

    private static double at(double[] p, double t) {
        double u = 1 - t;
        return u * u * u * p[0] + 3 * u * u * t * p[1] + 3 * u * t * t * p[2] + t * t * t * p[3];
    }

    private static double slope(double[] p, double t) {
        double u = 1 - t;
        return 3 * u * u * (p[1] - p[0]) + 6 * u * t * (p[2] - p[1]) + 3 * t * t * (p[3] - p[2]);
    }
}
