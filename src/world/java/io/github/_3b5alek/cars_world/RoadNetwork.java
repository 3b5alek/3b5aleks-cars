package io.github._3b5alek.cars_world;

import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadRaster;
import io.github._3b5alek.cars_3b5alek.road.RoadType;
import io.github._3b5alek.cars_3b5alek.road.StrokePath;
import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Where the highways, streets and building lots of one world are. The world is made one chunk at a time and in no
 * fixed order, so everything here depends only on the world seed and on what the terrain and villages will be,
 * never on blocks already placed: any two chunks then agree. No Minecraft calls, so it can be tested without the
 * game.
 *
 * <p>Highways form a loose grid. Junctions ("nodes") lie about {@link #SPACING} blocks apart and each is joined to
 * its east and south neighbour. A highway bends around villages. Streets branch off it: to nearby villages, and to
 * flat lots for building.
 */
public final class RoadNetwork {
    /** Average distance between junctions. */
    public static final int SPACING = 600;
    private static final int JITTER = 50;

    /** Length of one bridge arch with its pier. */
    public static final int ARCH = 24;

    public static final String HIGHWAY = RoadType.HIGHWAY.columns(RoadType.HIGHWAY.defaultWidth());
    private static final int HALF = HIGHWAY.length() / 2;
    /** How far beside a road the ground is shaped, so cuttings and embankments have sloped sides. */
    private static final int SIDE = 9;
    private static final int STREET_SIDE = 6;

    private static final double STATION = 4;
    private static final double HIGHWAY_RUN = 12;
    private static final double STREET_RUN = 6;
    private static final double LEVEL_AT_NODE = 40;
    private static final int TUNNEL_COVER = 12;
    private static final int BRIDGE_DROP = 9;
    private static final int SHORTEST_STRETCH = 4;
    /** Room left between a highway's centre line and a village. */
    private static final int VILLAGE_MARGIN = HALF + SIDE + 8;
    /** Villages this near a highway get a street to it. */
    private static final int VILLAGE_RANGE = 300;
    /** No highway, with its streets and lots, reaches further than this from the box around its two ends. */
    private static final int REACH = 580;
    /** A junction keeps its two roads clear of villages this close along them. */
    private static final int NODE_CLEAR = 170;

    /** The shape the terrain will have: the first free height above solid ground, ignoring water. */
    public interface Terrain {
        int height(int x, int z);
    }

    public enum Mode {
        GROUND, TUNNEL, BRIDGE
    }

    public enum Kind {
        ASPHALT, SIDEWALK, VERGE, LOT
    }

    /** @param height first free height above the road at this junction */
    public record Node(int x, int z, int height) {
    }

    /**
     * What the network does to one column of the world.
     *
     * @param quarters height of the surface in quarter blocks above y = 0
     * @param edge for a verge, how many blocks from the road or lot (1 or more)
     * @param curbSides for a sidewalk, the sides facing asphalt, as in {@link RoadRaster}
     * @param s distance along the road
     * @param across distance from the centre line
     * @param portal part of a tunnel mouth
     * @param rank which claim wins where two meet
     * @param yard for a lot with a fuel station, which column of its plan this is, else -1: see {@link #yard}
     */
    public record Column(Kind kind, int quarters, int edge, Mode mode, RoadRaster.Line line, int curbSides, double s,
            double across, boolean portal, boolean highway, int rank, int arch, int yard) {
        public boolean road() {
            return this.kind == Kind.ASPHALT || this.kind == Kind.SIDEWALK;
        }

        public boolean station() {
            return this.yard >= 0;
        }

        /** Blocks to the right in the station's plan, for someone driving in. */
        public int yardA() {
            return this.yard % YARD;
        }

        /** Blocks away from the street in the station's plan. */
        public int yardB() {
            return this.yard / YARD % YARD;
        }

        /** The way one drives in: 0 south, 1 west, 2 north, 3 east, as Minecraft counts them. */
        public int yardFacing() {
            return this.yard / (YARD * YARD);
        }
    }

    /** Side of the square a fuel station stands on. It fits a small lot with its rounded corners. */
    public static final int YARD = 24;
    /** How many highways, in percent, get a fuel station if there is a place for one. */
    private static final int STATIONS = 60;
    /** Half the size of a station's lot, the same as a small building lot. */
    private static final int YARD_LOT = 16;

    /**
     * A street leaving a highway.
     *
     * @param station the way one drives into the fuel station on its lot, as in {@link Column#yardFacing}; -1 for none
     */
    public record Branch(double at, Road road, int lotX, int lotZ, int lotHalf, Village village, int station) {
    }

    private record Key(int i, int j, boolean east) {
    }

    private final long seed;
    private final int seaLevel;
    private final Terrain terrain;
    private final Function<Area, List<Village>> villages;
    private final Map<Long, Node> nodes = new ConcurrentHashMap<>();
    private final Map<Key, Highway> highways = new ConcurrentHashMap<>();
    private final Map<Long, Optional<Column[]>> chunks = new ConcurrentHashMap<>();

    public RoadNetwork(long seed, int seaLevel, Terrain terrain, Function<Area, List<Village>> villages) {
        this.seed = seed;
        this.seaLevel = seaLevel;
        this.terrain = terrain;
        this.villages = villages;
    }

    public static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** A number from 0 to bound - 1 that is always the same for this world and these four values. */
    private int random(int i, int j, int what, int bound) {
        long h = this.seed ^ i * 0x9E3779B97F4A7C15L ^ j * 0xC2B2AE3D27D4EB4FL ^ (what + 1) * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (int) Math.floorMod(h, (long) bound);
    }

    private List<Village> villagesIn(Area area) {
        List<Village> found = new ArrayList<>(this.villages.apply(area));
        found.sort(Comparator.<Village>comparingInt(Village::x).thenComparingInt(Village::z));
        return found;
    }

    private int plainX(int i, int j) {
        return i * SPACING + SPACING / 2 + random(i, j, 0, 2 * JITTER + 1) - JITTER;
    }

    private int plainZ(int i, int j) {
        return j * SPACING + SPACING / 2 + random(i, j, 1, 2 * JITTER + 1) - JITTER;
    }

    public Node node(int i, int j) {
        Node known = this.nodes.get(key(i, j));
        if (known != null) {
            return known;
        }
        int x = plainX(i, j);
        int z = plainZ(i, j);
        // A village close to a junction moves the junction aside, so that neither road through it has to swerve
        // sharply right next to it.
        for (Village village : villagesIn(new Area(x, z, x, z).grow(340))) {
            Area box = village.bounds();
            int westward = x - (box.minX() - VILLAGE_MARGIN - 4);
            int eastward = box.maxX() + VILLAGE_MARGIN + 4 - x;
            int northward = z - (box.minZ() - VILLAGE_MARGIN - 4);
            int southward = box.maxZ() + VILLAGE_MARGIN + 4 - z;
            boolean besideX = westward > 0 && eastward > 0;
            boolean besideZ = northward > 0 && southward > 0;
            boolean nearAlongZ = z > box.minZ() - NODE_CLEAR && z < box.maxZ() + NODE_CLEAR;
            boolean nearAlongX = x > box.minX() - NODE_CLEAR && x < box.maxX() + NODE_CLEAR;
            if (besideX && nearAlongZ) {
                x += westward < eastward ? -westward : eastward;
            }
            if (besideZ && nearAlongX) {
                z += northward < southward ? -northward : southward;
            }
        }
        double sum = this.terrain.height(x, z) + this.terrain.height(x - 48, z) + this.terrain.height(x + 48, z)
                + this.terrain.height(x, z - 48) + this.terrain.height(x, z + 48);
        Node node = new Node(x, z, Math.max(this.seaLevel + 4, (int) Math.round(sum / 5)));
        this.nodes.put(key(i, j), node);
        return node;
    }

    /** The highway leaving node (i, j) eastwards or southwards. */
    public Highway highway(int i, int j, boolean east) {
        Key key = new Key(i, j, east);
        Highway known = this.highways.get(key);
        if (known != null) {
            return known;
        }
        // Far-away highways are forgotten now and then; they are worked out again the same if needed. Not
        // computeIfAbsent: working one out can ask for others.
        if (this.highways.size() > 600) {
            this.highways.clear();
        }
        Highway made = new Highway(key);
        Highway first = this.highways.putIfAbsent(key, made);
        return first != null ? first : made;
    }

    /** What the network does in one chunk: 256 entries indexed by z * 16 + x, or null if nothing comes near. */
    public Column[] chunk(int chunkX, int chunkZ) {
        long chunk = key(chunkX, chunkZ);
        Optional<Column[]> known = this.chunks.get(chunk);
        if (known != null) {
            return known.orElse(null);
        }
        Area area = new Area(chunkX << 4, chunkZ << 4, (chunkX << 4) + 15, (chunkZ << 4) + 15);
        Column[] columns = null;
        int ci = Math.floorDiv(area.minX(), SPACING);
        int cj = Math.floorDiv(area.minZ(), SPACING);
        for (int i = ci - 2; i <= ci + 1; i++) {
            for (int j = cj - 2; j <= cj + 1; j++) {
                for (boolean east : new boolean[] {true, false}) {
                    // The cheap test first: where the two ends are says where the whole highway can be.
                    int x0 = plainX(i, j);
                    int z0 = plainZ(i, j);
                    int x1 = plainX(east ? i + 1 : i, east ? j : j + 1);
                    int z1 = plainZ(east ? i + 1 : i, east ? j : j + 1);
                    Area possible = new Area(Math.min(x0, x1), Math.min(z0, z1), Math.max(x0, x1), Math.max(z0, z1))
                            .grow(REACH);
                    if (!possible.intersects(area)) {
                        continue;
                    }
                    Highway highway = highway(i, j, east);
                    if (!highway.extent().intersects(area)) {
                        continue;
                    }
                    Column[] part = highway.raster().get(chunk);
                    if (part == null) {
                        continue;
                    }
                    if (columns == null) {
                        columns = new Column[256];
                    }
                    for (int n = 0; n < 256; n++) {
                        if (part[n] != null && stronger(part[n], columns[n])) {
                            columns[n] = part[n];
                        }
                    }
                }
            }
        }
        if (this.chunks.size() > 4096) {
            this.chunks.clear();
        }
        this.chunks.put(chunk, Optional.ofNullable(columns));
        return columns;
    }

    /** Whether a replaces b. The same answer whichever of the two was found first. */
    private static boolean stronger(Column a, Column b) {
        if (b == null) {
            return true;
        }
        if (a.rank != b.rank) {
            return a.rank > b.rank;
        }
        if (a.edge != b.edge) {
            return a.edge < b.edge;
        }
        return a.quarters != b.quarters ? a.quarters < b.quarters : a.across < b.across;
    }

    /** A centre line with a height at every point. */
    public final class Road {
        private final String columns;
        private final List<RoadCurve.Sample> samples = new ArrayList<>();
        private final RoadCurve curve;
        private final double length;
        private double spacing;
        private double[] heights;
        /** The most the height may change between two samples, as set by {@link #shape}. */
        private double step = Double.MAX_VALUE;
        private Mode[] modes;
        private double[] ground;

        /** @param points the centre line from end to end, close together */
        private Road(List<double[]> points, String columns) {
            this.columns = columns;
            double[] reached = new double[points.size()];
            for (int i = 1; i < points.size(); i++) {
                reached[i] = reached[i - 1] + Math.hypot(points.get(i)[0] - points.get(i - 1)[0],
                        points.get(i)[1] - points.get(i - 1)[1]);
            }
            this.length = reached[reached.length - 1];
            int count = Math.max(1, (int) Math.ceil(this.length / 0.25));
            int i = 0;
            for (int n = 0; n <= count; n++) {
                double s = this.length * n / count;
                while (i < points.size() - 2 && reached[i + 1] < s) {
                    i++;
                }
                double[] a = points.get(i);
                double[] b = points.get(i + 1);
                double span = reached[i + 1] - reached[i];
                double share = span > 0 ? (s - reached[i]) / span : 0;
                double dx = (b[0] - a[0]) / span;
                double dz = (b[1] - a[1]) / span;
                RoadCurve.Sample sample = new RoadCurve.Sample(a[0] + (b[0] - a[0]) * share,
                        a[1] + (b[1] - a[1]) * share, dx, dz, s);
                if (n == 0) {
                    this.samples.add(new RoadCurve.Sample(sample.x() - dx * 0.5, sample.z() - dz * 0.5, dx, dz, -0.5));
                }
                this.samples.add(sample);
                if (n == count) {
                    this.samples.add(new RoadCurve.Sample(sample.x() + dx * 0.5, sample.z() + dz * 0.5, dx, dz,
                            this.length + 0.5));
                }
            }
            this.curve = RoadCurve.along(this.samples, this.length, columns);
            int stations = Math.max(2, (int) Math.ceil(this.length / STATION));
            this.spacing = this.length / stations;
        }

        public double length() {
            return this.length;
        }

        public String columns() {
            return this.columns;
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

        /** The nearest point of the centre line: {distance from it, distance along the road}. */
        private double[] nearest(double x, double z) {
            double best = Double.MAX_VALUE;
            double along = 0;
            for (int i = 0; i < this.samples.size(); i += 16) {
                RoadCurve.Sample sample = this.samples.get(i);
                double distance = Math.hypot(sample.x() - x, sample.z() - z);
                if (distance < best) {
                    best = distance;
                    along = sample.s();
                }
            }
            return new double[] {best, Math.max(0, along)};
        }

        /** Terrain height under the centre line at every station, read every other station. */
        private double[] ground() {
            int last = (int) Math.round(this.length / this.spacing);
            double[] ground = new double[last + 1];
            for (int n = 0; n <= last; n += 2) {
                ground[n] = height(n * this.spacing);
            }
            if (last % 2 != 0) {
                ground[last] = height(this.length);
            }
            for (int n = 1; n < last; n += 2) {
                ground[n] = (ground[n - 1] + ground[n + 1]) / 2;
            }
            return ground;
        }

        private int height(double s) {
            RoadCurve.Sample sample = sample(s);
            return RoadNetwork.this.terrain.height((int) Math.floor(sample.x()), (int) Math.floor(sample.z()));
        }

        /**
         * Sets the heights: the terrain smoothed, level at both ends, and no steeper than one block per
         * {@code run} unless the two ends are too far apart in height for that.
         */
        private void shape(double[] ground, double from, double to, double fromLevel, double toLevel, double run,
                int smooth, int lowestAllowed) {
            int last = ground.length - 1;
            double climb = Math.abs(to - from);
            double room = Math.max(1, this.length - fromLevel - toLevel - 2 * this.spacing);
            double steepness = climb * run > room ? room / climb : run;
            double step = this.spacing / steepness;
            this.step = step;
            double[] heights = new double[last + 1];
            for (int n = 0; n <= last; n++) {
                double sum = 0;
                for (int k = -smooth; k <= smooth; k++) {
                    sum += ground[Math.max(0, Math.min(last, n + k))];
                }
                double s = n * this.spacing;
                double wanted = Math.max(lowestAllowed, sum / (2 * smooth + 1));
                if (s <= fromLevel) {
                    wanted = from;
                } else if (this.length - s <= toLevel) {
                    wanted = to;
                }
                // Stay within reach of both ends.
                double fromStart = Math.max(0, s - fromLevel) / steepness;
                double fromEnd = Math.max(0, this.length - s - toLevel) / steepness;
                double low = Math.max(from - fromStart, to - fromEnd);
                double high = Math.min(from + fromStart, to + fromEnd);
                heights[n] = Math.max(low, Math.min(high, wanted));
            }
            heights[0] = from;
            for (int n = 1; n <= last; n++) {
                heights[n] = Math.max(heights[n - 1] - step, Math.min(heights[n - 1] + step, heights[n]));
            }
            heights[last] = to;
            for (int n = last - 1; n >= 0; n--) {
                heights[n] = Math.max(heights[n + 1] - step, Math.min(heights[n + 1] + step, heights[n]));
            }
            this.heights = heights;
        }

        /** Makes a short stretch level, for a street to meet it, and eases the road back into its slope. */
        private void level(double at) {
            int low = Math.max(1, (int) Math.floor((at - 8) / this.spacing));
            int high = Math.min(this.heights.length - 2, (int) Math.ceil((at + 8) / this.spacing));
            double height = quarters(at) / 4.0;
            double before = height - this.heights[low];
            double after = height - this.heights[high];
            int fade = (int) Math.ceil(28 / this.spacing);
            for (int n = Math.max(1, low - fade); n < low; n++) {
                this.heights[n] += before * (1 - (double) (low - n) / (fade + 1));
            }
            for (int n = high + 1; n <= Math.min(this.heights.length - 2, high + fade); n++) {
                this.heights[n] += after * (1 - (double) (n - high) / (fade + 1));
            }
            for (int n = low; n <= high; n++) {
                this.heights[n] = height;
            }
            // The fade can be too short for a big change: walk out from the level stretch and keep every
            // stretch within the road's slope. The two ends stay where they are, as other roads meet them there.
            for (int n = high + 1; n <= this.heights.length - 2; n++) {
                double kept = Math.max(this.heights[n - 1] - this.step, Math.min(this.heights[n - 1] + this.step,
                        this.heights[n]));
                if (kept == this.heights[n]) {
                    break;
                }
                this.heights[n] = kept;
            }
            for (int n = low - 1; n >= 1; n--) {
                double kept = Math.max(this.heights[n + 1] - this.step, Math.min(this.heights[n + 1] + this.step,
                        this.heights[n]));
                if (kept == this.heights[n]) {
                    break;
                }
                this.heights[n] = kept;
            }
        }

        /** Deep under a hill is a tunnel, high above the ground or water is a bridge. No very short ones. */
        private void decide(double[] ground, double fromLevel, double toLevel, boolean tunnels) {
            Mode[] modes = new Mode[ground.length];
            for (int n = 0; n < ground.length; n++) {
                double s = n * this.spacing;
                double over = this.heights[n] - ground[n];
                boolean water = ground[n] < RoadNetwork.this.seaLevel;
                if (s <= fromLevel || this.length - s <= toLevel) {
                    modes[n] = Mode.GROUND;
                } else if (tunnels && -over >= TUNNEL_COVER) {
                    modes[n] = Mode.TUNNEL;
                } else if (over >= BRIDGE_DROP || water && over >= 2) {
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
            this.modes = modes;
            this.ground = ground;
        }

        /**
         * How far a bridge arch may hang below the deck here: the least room over land or water anywhere in the
         * same span, so that both ends of an arch agree.
         */
        private int arch(double s) {
            double first = Math.floor(s / ARCH) * ARCH;
            double room = Double.MAX_VALUE;
            for (double at = first; at <= first + ARCH; at += this.spacing) {
                int n = (int) Math.max(0, Math.min(this.heights.length - 1, Math.round(at / this.spacing)));
                if (this.modes[n] == Mode.BRIDGE) {
                    room = Math.min(room, this.heights[n] - Math.max(this.ground[n], RoadNetwork.this.seaLevel));
                }
            }
            return room == Double.MAX_VALUE ? 0 : (int) Math.max(0, Math.min(6, room - 3));
        }

        private boolean nearTunnelMouth(double s) {
            return mode(s) == Mode.TUNNEL && (mode(s - 4) != Mode.TUNNEL || mode(s + 4) != Mode.TUNNEL);
        }
    }

    /** One highway between two neighbouring nodes, with the streets that leave it. */
    public final class Highway {
        private final Key key;
        private final Node from;
        private final Node to;
        private final Road road;
        private List<Branch> branches;
        private Road levelled;
        private Area extent;
        private final Object drawing = new Object();
        /** Kept only while there is memory to spare. */
        private SoftReference<Map<Long, Column[]>> drawn = new SoftReference<>(null);

        private Highway(Key key) {
            this.key = key;
            this.from = node(key.i, key.j);
            this.to = node(key.east ? key.i + 1 : key.i, key.east ? key.j : key.j + 1);
            this.road = new Road(route(), HIGHWAY);
            double[] ground = this.road.ground();
            this.road.shape(ground, this.from.height, this.to.height, LEVEL_AT_NODE, LEVEL_AT_NODE, HIGHWAY_RUN, 6,
                    RoadNetwork.this.seaLevel + 4);
            this.road.decide(ground, LEVEL_AT_NODE, LEVEL_AT_NODE, true);
        }

        public Node from() {
            return this.from;
        }

        public Node to() {
            return this.to;
        }

        /** The highway itself. Its heights near streets are those of {@link #levelled}. */
        public Road road() {
            return this.road;
        }

        /**
         * A gentle S from node to node, leaving and arriving along its axis, pushed sideways around any village in
         * the way. "u" runs along the axis, "v" across it.
         */
        private List<double[]> route() {
            boolean east = this.key.east;
            double u0 = (east ? this.from.x : this.from.z) + 0.5;
            double u1 = (east ? this.to.x : this.to.z) + 0.5;
            double v0 = (east ? this.from.z : this.from.x) + 0.5;
            double v1 = (east ? this.to.z : this.to.x) + 0.5;
            int count = Math.max(2, (int) Math.ceil(u1 - u0) * 2);
            double[] u = new double[count + 1];
            double[] v = new double[count + 1];
            for (int n = 0; n <= count; n++) {
                double t = (double) n / count;
                u[n] = u0 + (u1 - u0) * t;
                v[n] = v0 + (v1 - v0) * smooth(t);
            }
            Area around = new Area(Math.min(this.from.x, this.to.x), Math.min(this.from.z, this.to.z),
                    Math.max(this.from.x, this.to.x), Math.max(this.from.z, this.to.z)).grow(170);
            for (Village village : villagesIn(around)) {
                Area box = village.bounds();
                double start = (east ? box.minX() : box.minZ()) - VILLAGE_MARGIN;
                double end = (east ? box.maxX() : box.maxZ()) + 1 + VILLAGE_MARGIN;
                double low = (east ? box.minZ() : box.minX()) - VILLAGE_MARGIN;
                double high = (east ? box.maxZ() : box.maxX()) + 1 + VILLAGE_MARGIN;
                double least = Double.MAX_VALUE;
                double most = -Double.MAX_VALUE;
                for (int n = 0; n <= count; n++) {
                    if (u[n] >= start && u[n] <= end) {
                        least = Math.min(least, v[n]);
                        most = Math.max(most, v[n]);
                    }
                }
                if (least > most || most <= low || least >= high) {
                    continue;
                }
                double down = low - most;
                double up = high - least;
                double shift = -down < up ? down : up;
                double before = Math.max(30, Math.min(220, start - u0 - 24));
                double after = Math.max(30, Math.min(220, u1 - 24 - end));
                for (int n = 0; n <= count; n++) {
                    double weight = u[n] < start ? smooth(1 - (start - u[n]) / before)
                            : u[n] > end ? smooth(1 - (u[n] - end) / after) : 1;
                    // The ends stay put.
                    weight *= smooth(Math.min(1, Math.min(u[n] - u0, u1 - u[n]) / 30));
                    v[n] += shift * weight;
                }
            }
            List<double[]> points = new ArrayList<>(count + 1);
            for (int n = 0; n <= count; n++) {
                points.add(east ? new double[] {u[n], v[n]} : new double[] {v[n], u[n]});
            }
            return points;
        }

        /** The streets off this highway, planned when first needed. */
        public synchronized List<Branch> branches() {
            if (this.branches == null) {
                plan();
            }
            return this.branches;
        }

        private Map<Long, Column[]> raster() {
            synchronized (this.drawing) {
                Map<Long, Column[]> known = this.drawn.get();
                if (known == null) {
                    known = draw();
                    this.drawn = new SoftReference<>(known);
                }
                return known;
            }
        }

        public synchronized Road levelled() {
            branches();
            return this.levelled;
        }

        private synchronized Area extent() {
            branches();
            return this.extent;
        }

        private void plan() {
            Road flat = new Road(route(), HIGHWAY);
            double[] ground = flat.ground();
            flat.shape(ground, this.from.height, this.to.height, LEVEL_AT_NODE, LEVEL_AT_NODE, HIGHWAY_RUN, 6,
                    RoadNetwork.this.seaLevel + 4);
            flat.modes = this.road.modes;
            flat.ground = ground;

            List<Branch> branches = new ArrayList<>();
            villageStreets(flat, branches);
            lotStreets(flat, branches);
            fuelStation(flat, branches);

            Area extent = null;
            for (RoadCurve.Sample sample : flat.samples) {
                Area point = new Area((int) sample.x(), (int) sample.z(), (int) sample.x(), (int) sample.z());
                extent = extent == null ? point : extent.include(point);
            }
            extent = extent.grow(HALF + SIDE + 3);
            for (Branch branch : branches) {
                for (RoadCurve.Sample sample : branch.road.samples) {
                    extent = extent.include(new Area((int) sample.x(), (int) sample.z(), (int) sample.x(),
                            (int) sample.z()).grow(12));
                }
                if (branch.lotHalf > 0) {
                    extent = extent.include(new Area(branch.lotX, branch.lotZ, branch.lotX, branch.lotZ)
                            .grow(branch.lotHalf + STREET_SIDE + 8));
                }
            }
            this.extent = extent;
            this.levelled = flat;
            this.branches = branches;
        }

        /** Whether this is the highway nearest to a village, and so the one that connects it. */
        private boolean serves(Village village) {
            double mine = this.road.nearest(village.x(), village.z())[0];
            if (mine > VILLAGE_RANGE) {
                return false;
            }
            int ci = Math.floorDiv(village.x(), SPACING);
            int cj = Math.floorDiv(village.z(), SPACING);
            for (int i = ci - 1; i <= ci + 1; i++) {
                for (int j = cj - 1; j <= cj + 1; j++) {
                    for (boolean east : new boolean[] {true, false}) {
                        Key other = new Key(i, j, east);
                        if (other.equals(this.key)) {
                            continue;
                        }
                        double theirs = highway(i, j, east).road.nearest(village.x(), village.z())[0];
                        if (theirs < mine || theirs == mine && other.toString().compareTo(this.key.toString()) < 0) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }

        private void villageStreets(Road flat, List<Branch> branches) {
            Area around = new Area(Math.min(this.from.x, this.to.x), Math.min(this.from.z, this.to.z),
                    Math.max(this.from.x, this.to.x), Math.max(this.from.z, this.to.z)).grow(VILLAGE_RANGE + 100);
            for (Village village : villagesIn(around)) {
                if (village.paths().isEmpty() || !serves(village)) {
                    continue;
                }
                double nearest = flat.nearest(village.x(), village.z())[1];
                // The closest spot beside the village where the highway runs on the ground.
                for (int offset = 0; offset <= 200; offset += 8) {
                    Road street = null;
                    double at = 0;
                    for (int sign : new int[] {1, -1}) {
                        at = nearest + sign * offset;
                        if (street == null && fits(flat, at)) {
                            street = toVillage(flat, at, village);
                        }
                        if (street != null) {
                            break;
                        }
                    }
                    if (street != null) {
                        flat.level(at);
                        branches.add(new Branch(at, street, 0, 0, 0, village, -1));
                        break;
                    }
                }
            }
        }

        /** Whether a street can leave the highway here. */
        private boolean fits(Road flat, double at) {
            if (at < 50 || at > flat.length - 50) {
                return false;
            }
            // Clear of bridges, and of tunnel mouths with their wider frames.
            for (double s = at - 24; s <= at + 24; s += 4) {
                if (flat.mode(s) != Mode.GROUND) {
                    return false;
                }
            }
            return true;
        }

        private Road toVillage(Road flat, double at, Village village) {
            RoadCurve.Sample start = flat.sample(at);
            List<double[]> ends = new ArrayList<>();
            for (Area path : village.paths()) {
                // The path itself runs down the middle of its piece.
                boolean eastWest = path.maxX() - path.minX() >= path.maxZ() - path.minZ();
                double x = eastWest ? Math.max(path.minX() + 0.5, Math.min(path.maxX() + 0.5, start.x()))
                        : (path.minX() + path.maxX() + 1) / 2.0;
                double z = eastWest ? (path.minZ() + path.maxZ() + 1) / 2.0
                        : Math.max(path.minZ() + 0.5, Math.min(path.maxZ() + 0.5, start.z()));
                double distance = Math.hypot(x - start.x(), z - start.z());
                // Short end pieces are mostly grass, so real stretches of path come first.
                boolean stub = Math.max(path.maxX() - path.minX(), path.maxZ() - path.minZ()) < 9;
                ends.add(new double[] {x, z, distance, distance + (stub ? 1000 : 0)});
            }
            ends.sort(Comparator.<double[]>comparingDouble(e -> e[3]).thenComparingDouble(e -> e[0])
                    .thenComparingDouble(e -> e[1]));
            String columns = RoadType.STREET.columns(RoadType.STREET.defaultWidth());
            for (double[] end : ends.subList(0, Math.min(32, ends.size()))) {
                if (end[2] < HALF + 18 || end[2] > VILLAGE_RANGE + 60) {
                    continue;
                }
                // Leave the highway square on, and enter the village along its grid.
                double side = Math.signum((end[0] - start.x()) * -start.dirZ() + (end[1] - start.z()) * start.dirX());
                double nx = -start.dirZ() * side;
                double nz = start.dirX() * side;
                double tx = village.x() - end[0];
                double tz = village.z() - end[1];
                boolean alongX = Math.abs(tx) > Math.abs(tz);
                double dx = alongX ? Math.signum(tx) : 0;
                double dz = alongX ? 0 : Math.signum(tz);
                if (dx * (end[0] - start.x()) + dz * (end[1] - start.z()) <= 0) {
                    dx = (end[0] - start.x()) / end[2];
                    dz = (end[1] - start.z()) / end[2];
                }
                Road street = new Road(leave(start.x(), start.z(), nx, nz, end[0], end[1], dx, dz), columns);
                if (touchesBuildings(street, village) || meetsHighwayAgain(flat, street)) {
                    continue;
                }
                double fromHeight = flat.quarters(at) / 4.0;
                double toHeight = Math.max(RoadNetwork.this.seaLevel,
                        RoadNetwork.this.terrain.height((int) Math.floor(end[0]), (int) Math.floor(end[1])));
                // Too big a climb for so short a street: try another way in.
                if (Math.abs(toHeight - fromHeight) * 4 > street.length - HALF - 20) {
                    continue;
                }
                double[] ground = street.ground();
                street.shape(ground, fromHeight, toHeight, HALF + 6, 4, STREET_RUN, 2, RoadNetwork.this.seaLevel + 1);
                street.decide(ground, HALF + 6, 4, false);
                return street;
            }
            return null;
        }

        /** A street may leave its highway once; it must not run back into it or into another one. */
        private boolean meetsHighwayAgain(Road flat, Road street) {
            for (double s = HALF + 14; s <= street.length; s += 6) {
                RoadCurve.Sample sample = street.sample(s);
                int x = (int) Math.floor(sample.x());
                int z = (int) Math.floor(sample.z());
                if (flat.nearest(x, z)[0] < HALF + 6 || nearOtherHighway(x, z, HALF + 8)) {
                    return true;
                }
            }
            return false;
        }

        private boolean touchesBuildings(Road street, Village village) {
            int half = street.columns.length() / 2 + 1;
            for (double s = 0; s <= street.length; s += 2) {
                RoadCurve.Sample sample = street.sample(s);
                for (Area building : village.buildings()) {
                    if (building.grow(half).contains(sample.x(), sample.z())) {
                        return true;
                    }
                }
            }
            return false;
        }

        /** Now and then a street to one side, or a crossroads, each ending in a flat lot to build on. */
        private void lotStreets(Road flat, List<Branch> branches) {
            for (int slot = 0; slot < 2; slot++) {
                int salt = 10 + slot * 20 + (this.key.east ? 0 : 100);
                int i = this.key.i;
                int j = this.key.j;
                if (random(i, j, salt, 100) >= 75) {
                    continue;
                }
                double at = flat.length * (slot == 0 ? 0.3 : 0.7) + random(i, j, salt + 1, 81) - 40;
                boolean close = false;
                for (Branch branch : branches) {
                    close |= Math.abs(branch.at - at) < 70;
                }
                if (close || !fits(flat, at)) {
                    continue;
                }
                int sides = random(i, j, salt + 2, 100);
                boolean levelledHere = false;
                for (int side : sides < 35 ? new int[] {1, -1} : new int[] {sides % 2 == 0 ? 1 : -1}) {
                    int size = random(i, j, salt + 3 + side, 100);
                    // Mostly plots for a house or two, some for a hamlet, now and then room for a city.
                    int half = size < 52 ? 16 : size < 86 ? 32 : 72;
                    Branch branch = toLot(flat, at, side, half, random(i, j, salt + 6 + side, 49) - 24,
                            36 + random(i, j, salt + 9 + side, 40));
                    if (branch != null) {
                        if (!levelledHere) {
                            flat.level(at);
                            levelledHere = true;
                        }
                        branches.add(branch);
                    }
                }
            }
        }

        /**
         * A fuel station on a small lot of its own, at the first place that suits. Only where the highway is level
         * already: it was planned without the station in worlds from before there were any, and must stay as it was
         * for new land to meet the old.
         */
        private void fuelStation(Road flat, List<Branch> branches) {
            int salt = this.key.east ? 300 : 400;
            int i = this.key.i;
            int j = this.key.j;
            if (random(i, j, salt, 100) >= STATIONS) {
                return;
            }
            int first = random(i, j, salt + 1, 1000);
            int places = (int) (flat.length / 12);
            for (int n = 0; n < places; n++) {
                double at = (first + n) % places * 12.0;
                boolean suits = fits(flat, at);
                for (double s = at - 8; suits && s <= at + 8; s += 4) {
                    suits = Math.abs(flat.quarters(s) - flat.quarters(at)) <= 1;
                }
                for (Branch branch : branches) {
                    suits &= Math.abs(branch.at - at) >= 50;
                }
                for (int side = 1; suits && side >= -1; side -= 2) {
                    Branch lot = toLot(flat, at, side, YARD_LOT, 0, 40);
                    if (lot == null || meetsBranch(lot, branches)) {
                        continue;
                    }
                    double nx = lot.lotX - flat.sample(at).x();
                    double nz = lot.lotZ - flat.sample(at).z();
                    int facing = Math.abs(nx) > Math.abs(nz) ? nx > 0 ? 3 : 1 : nz > 0 ? 0 : 2;
                    branches.add(new Branch(at, lot.road, lot.lotX, lot.lotZ, lot.lotHalf, null, facing));
                    return;
                }
            }
        }

        /** Whether a new lot or its street would touch another street or lot of this highway. */
        private boolean meetsBranch(Branch lot, List<Branch> branches) {
            for (Branch branch : branches) {
                double apart = Math.hypot(branch.lotX - lot.lotX, branch.lotZ - lot.lotZ);
                if (branch.lotHalf > 0 && apart < (branch.lotHalf + lot.lotHalf) * 1.3 + 2 * STREET_SIDE
                        || branch.road.nearest(lot.lotX, lot.lotZ)[0] < lot.lotHalf * 1.3 + 14) {
                    return true;
                }
            }
            return false;
        }

        private Branch toLot(Road flat, double at, int side, int half, int drift, int distance) {
            RoadCurve.Sample start = flat.sample(at);
            double nx = -start.dirZ() * side;
            double nz = start.dirX() * side;
            double endX = start.x() + nx * distance + start.dirX() * drift;
            double endZ = start.z() + nz * distance + start.dirZ() * drift;
            int centreX = (int) Math.floor(endX + nx * (half - 4));
            int centreZ = (int) Math.floor(endZ + nz * (half - 4));

            // Not on water, not on a mountain side, not on a village or another highway.
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            int wet = 0;
            double sum = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int height = RoadNetwork.this.terrain.height(centreX + dx * half * 3 / 4,
                            centreZ + dz * half * 3 / 4);
                    low = Math.min(low, height);
                    high = Math.max(high, height);
                    wet += height < RoadNetwork.this.seaLevel ? 1 : 0;
                    sum += height;
                }
            }
            if (wet > 1 || high - low > (half < 20 ? 12 : half < 40 ? 18 : 26)) {
                return null;
            }
            Area lot = new Area(centreX, centreZ, centreX, centreZ).grow(half + STREET_SIDE + 8);
            Area street = lot.include(new Area((int) start.x(), (int) start.z(), (int) start.x(), (int) start.z()));
            if (!villagesIn(street.grow(24)).isEmpty() || nearOtherHighway(centreX, centreZ, half * 1.45 + HALF + 20)
                    || flat.nearest(centreX, centreZ)[0] < half + HALF + SIDE + 4) {
                return null;
            }
            String columns = half < 20 ? RoadType.SMALL_STREET.columns(RoadType.SMALL_STREET.defaultWidth())
                    : half < 40 ? RoadType.STREET.columns(RoadType.STREET.defaultWidth())
                            : RoadType.SMALL_HIGHWAY.columns(RoadType.SMALL_HIGHWAY.defaultWidth());
            Road road = new Road(leave(start.x(), start.z(), nx, nz, endX, endZ, nx, nz), columns);
            double fromHeight = flat.quarters(at) / 4.0;
            double reach = Math.max(0, road.length - HALF - 22) / STREET_RUN;
            int height = (int) Math.round(Math.max(RoadNetwork.this.seaLevel + 1,
                    Math.max(fromHeight - reach, Math.min(fromHeight + reach, sum / 9))));
            double[] ground = road.ground();
            road.shape(ground, fromHeight, height, HALF + 6, 6, STREET_RUN, 2, RoadNetwork.this.seaLevel + 1);
            road.decide(ground, HALF + 6, 6, false);
            return new Branch(at, road, centreX, centreZ, half, null, -1);
        }

        private boolean nearOtherHighway(int x, int z, double distance) {
            int ci = Math.floorDiv(x, SPACING);
            int cj = Math.floorDiv(z, SPACING);
            for (int i = ci - 1; i <= ci + 1; i++) {
                for (int j = cj - 1; j <= cj + 1; j++) {
                    for (boolean east : new boolean[] {true, false}) {
                        if (!new Key(i, j, east).equals(this.key)
                                && highway(i, j, east).road.nearest(x, z)[0] < distance) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        /** Every column this highway and its streets claim, grouped by chunk. */
        private Map<Long, Column[]> draw() {
            Map<Long, Column> drawn = new HashMap<>();
            List<Branch> branches = branches();
            drawRoad(drawn, this.levelled, true, SIDE);
            for (Branch branch : branches) {
                drawRoad(drawn, branch.road, false, STREET_SIDE);
                if (branch.lotHalf > 0) {
                    drawLot(drawn, branch);
                }
            }

            // Nothing is ever placed inside a village's buildings. Its paths are where streets join.
            List<Area> keep = new ArrayList<>();
            for (Village village : villagesIn(this.extent)) {
                keep.addAll(village.buildings());
            }
            Map<Long, Column[]> chunks = new HashMap<>();
            drawn.forEach((at, column) -> {
                int x = (int) (at >> 32);
                int z = (int) (long) at;
                for (Area area : keep) {
                    if (x >= area.minX() && x <= area.maxX() && z >= area.minZ() && z <= area.maxZ()) {
                        return;
                    }
                }
                chunks.computeIfAbsent(key(x >> 4, z >> 4), k -> new Column[256])[(z & 15) * 16 + (x & 15)] = column;
            });
            return chunks;
        }

        private void claim(Map<Long, Column> drawn, int x, int z, Column column) {
            long at = key(x, z);
            if (stronger(column, drawn.get(at))) {
                drawn.put(at, column);
            }
        }

        private void drawRoad(Map<Long, Column> drawn, Road road, boolean highway, int side) {
            int half = road.columns.length() / 2;
            Map<StrokePath.Cell, RoadRaster.Line> lines = RoadRaster.lines(road.curve, road.columns);
            Map<StrokePath.Cell, RoadCurve.Cell> surface = new LinkedHashMap<>();
            for (RoadCurve.Cell cell : road.curve.cells()) {
                surface.put(new StrokePath.Cell(cell.x(), cell.z()), cell);
            }
            lines.forEach((at, line) -> {
                if (!surface.containsKey(at)) {
                    double s = road.curve.distanceNear(at.x() + 0.5, at.z() + 0.5);
                    surface.put(at, new RoadCurve.Cell(at.x(), at.z(), 0, line.letter(), s));
                }
            });

            // Distance to the centre line for the road and the strip beside it: {distance, s}.
            Map<StrokePath.Cell, double[]> near = new HashMap<>();
            int reach = half + side + 2;
            for (int n = 1; n < road.samples.size() - 1; n += 4) {
                RoadCurve.Sample sample = road.samples.get(n);
                int cx = (int) Math.floor(sample.x());
                int cz = (int) Math.floor(sample.z());
                for (int x = cx - reach; x <= cx + reach; x++) {
                    for (int z = cz - reach; z <= cz + reach; z++) {
                        double distance = Math.hypot(x + 0.5 - sample.x(), z + 0.5 - sample.z());
                        if (distance > half + 0.5 + side) {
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

            surface.forEach((at, cell) -> {
                boolean sidewalk = cell.letter() == 's' && !lines.containsKey(at);
                int curbs = 0;
                if (sidewalk) {
                    int[][] around = {{0, -1, RoadRaster.NORTH}, {1, 0, RoadRaster.EAST}, {0, 1, RoadRaster.SOUTH},
                            {-1, 0, RoadRaster.WEST}};
                    for (int[] step : around) {
                        RoadCurve.Cell next = surface.get(new StrokePath.Cell(at.x() + step[0], at.z() + step[1]));
                        if (next != null && next.letter() != 's') {
                            curbs |= step[2];
                        }
                    }
                }
                // Highway paint stops where highways cross.
                boolean crossing = highway && (inside(this.from, at) || inside(this.to, at));
                double[] found = near.get(at);
                claim(drawn, at.x(), at.z(), new Column(sidewalk ? Kind.SIDEWALK : Kind.ASPHALT,
                        road.quarters(cell.s()), 0, road.mode(cell.s()), crossing ? null : lines.get(at), curbs,
                        cell.s(), found == null ? half : found[0], highway && road.nearTunnelMouth(cell.s()), highway,
                        highway ? 60 : 40, road.arch(cell.s()), -1));
            });

            near.forEach((at, found) -> {
                double s = found[1];
                // Past an end, only what continues there shapes the sides.
                if (surface.containsKey(at) || s <= 0.5 || s >= road.length - 0.5) {
                    return;
                }
                Mode mode = road.mode(s);
                int edge = Math.max(1, (int) Math.round(found[0] - half));
                boolean mouth = highway && road.nearTunnelMouth(s);
                boolean wall = mode != Mode.GROUND && edge <= (mouth ? 3 : 1);
                if (mode != Mode.GROUND && !wall) {
                    return;
                }
                claim(drawn, at.x(), at.z(), new Column(Kind.VERGE, road.quarters(s), edge, mode, null, 0, s,
                        found[0], mouth, highway, wall ? highway ? 50 : 35 : highway ? 20 : 10, road.arch(s), -1));
            });
        }

        /** A flat rounded square with a gently ragged edge, and slopes around it. */
        private void drawLot(Map<Long, Column> drawn, Branch branch) {
            int half = branch.lotHalf;
            int quarters = branch.road.quarters(branch.road.length);
            double phase = Math.floorMod(branch.lotX * 31 + branch.lotZ, 628) / 100.0;
            for (int x = branch.lotX - half - STREET_SIDE - 6; x <= branch.lotX + half + STREET_SIDE + 6; x++) {
                for (int z = branch.lotZ - half - STREET_SIDE - 6; z <= branch.lotZ + half + STREET_SIDE + 6; z++) {
                    double dx = x - branch.lotX;
                    double dz = z - branch.lotZ;
                    double angle = Math.atan2(dz, dx);
                    double size = half * (1 + 0.06 * Math.sin(3 * angle + phase) + 0.04 * Math.sin(7 * angle - phase));
                    // Roundness between a circle and a square.
                    double reach = Math.sqrt(Math.sqrt(dx * dx * dx * dx + dz * dz * dz * dz));
                    int edge = (int) Math.ceil(reach - size);
                    if (edge <= 0) {
                        claim(drawn, x, z, new Column(Kind.LOT, quarters, 0, Mode.GROUND, null, 0, 0, 0, false, false,
                                30, 0, yard(branch, x, z)));
                    } else if (edge <= STREET_SIDE) {
                        claim(drawn, x, z, new Column(Kind.VERGE, quarters, edge, Mode.GROUND, null, 0, 0, 0, false,
                                false, 10, 0, -1));
                    }
                }
            }
        }
    }

    /** Which column of the fuel station's plan stands here, packed as {@link Column} reads it; -1 for none. */
    private static int yard(Branch branch, int x, int z) {
        if (branch.station < 0) {
            return -1;
        }
        int[] in = new int[][] {{0, 1}, {-1, 0}, {0, -1}, {1, 0}}[branch.station];
        int dx = x - branch.lotX;
        int dz = z - branch.lotZ;
        // Right of (x, z) is (-z, x).
        int a = dx * -in[1] + dz * in[0] + YARD / 2;
        int b = dx * in[0] + dz * in[1] + YARD / 2;
        return a < 0 || b < 0 || a >= YARD || b >= YARD ? -1 : (branch.station * YARD + b) * YARD + a;
    }

    private static boolean inside(Node node, StrokePath.Cell at) {
        return Math.abs(at.x() - node.x) <= HALF && Math.abs(at.z() - node.z) <= HALF;
    }

    private static double smooth(double t) {
        double held = Math.max(0, Math.min(1, t));
        return held * held * (3 - 2 * held);
    }

    /** Points along a curve that leaves and arrives in the given directions. */
    private static List<double[]> leave(double x, double z, double nx, double nz, double x1, double z1, double dx1,
            double dz1) {
        // Straight out past the highway's edge first, so the junction is square; then the curve.
        double lead = HALF + 8;
        List<double[]> points = new ArrayList<>();
        for (int n = 0; n < lead * 2; n++) {
            points.add(new double[] {x + nx * n / 2.0, z + nz * n / 2.0});
        }
        points.addAll(bezier(x + nx * lead, z + nz * lead, nx, nz, x1, z1, dx1, dz1));
        return points;
    }

    private static List<double[]> bezier(double x0, double z0, double dx0, double dz0, double x1, double z1,
            double dx1, double dz1) {
        double handle = Math.hypot(x1 - x0, z1 - z0) / 3;
        double[] bx = {x0, x0 + dx0 * handle, x1 - dx1 * handle, x1};
        double[] bz = {z0, z0 + dz0 * handle, z1 - dz1 * handle, z1};
        int count = Math.max(8, (int) Math.ceil(handle * 8));
        List<double[]> points = new ArrayList<>(count + 1);
        for (int n = 0; n <= count; n++) {
            double t = (double) n / count;
            double u = 1 - t;
            points.add(new double[] {
                    u * u * u * bx[0] + 3 * u * u * t * bx[1] + 3 * u * t * t * bx[2] + t * t * t * bx[3],
                    u * u * u * bz[0] + 3 * u * u * t * bz[1] + 3 * u * t * t * bz[2] + t * t * t * bz[3]});
        }
        return points;
    }
}
