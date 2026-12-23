import io.github._3b5alek.cars_world.Area;
import io.github._3b5alek.cars_world.RoadNetwork;
import io.github._3b5alek.cars_world.Village;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Checks road planning against made-up hilly, watery terrain with made-up villages. Run it like the other checks,
 * with the built classes and the game on the classpath (see RoadJunctionCheck). An argument draws a map of one
 * world to that PNG file.
 */
public class HighwayCheck {
    static final int SEA = 63;

    static RoadNetwork.Terrain hills(long seed) {
        Random random = new Random(seed);
        double a = random.nextDouble() * 9, b = random.nextDouble() * 9;
        if (seed > 8) {
            // A high plateau with steep sides, so neighbouring junctions differ a lot in height.
            return (x, z) -> (int) Math.round(75 + 60 * Math.tanh(Math.sin(x / 400.0 + a) * 4));
        }
        if (seed > 5) {
            return (x, z) -> (int) Math.round(68 + 4 * Math.sin(x / 90.0 + a) * Math.cos(z / 120.0 + b));
        }
        return (x, z) -> (int) Math.round(70 + 28 * Math.sin(x / 140.0 + a) * Math.cos(z / 170.0 + b)
                + 12 * Math.sin((x + z) / 55.0));
    }

    /** About one village per 544 blocks each way: two crossing paths with houses along them. */
    static List<Village> villages(long seed, Area area) {
        List<Village> found = new ArrayList<>();
        for (int gx = Math.floorDiv(area.minX() - 144, 544); gx <= Math.floorDiv(area.maxX() + 144, 544); gx++) {
            for (int gz = Math.floorDiv(area.minZ() - 144, 544); gz <= Math.floorDiv(area.maxZ() + 144, 544); gz++) {
                Random random = new Random(seed * 31 + gx * 341873128712L + gz * 132897987541L);
                int x = gx * 544 + 80 + random.nextInt(380);
                int z = gz * 544 + 80 + random.nextInt(380);
                List<Area> paths = List.of(new Area(x - 60, z - 1, x + 60, z + 1),
                        new Area(x - 1, z - 50, x + 1, z + 50));
                List<Area> buildings = new ArrayList<>();
                for (int k = -45; k <= 45; k += 18) {
                    if (Math.abs(k) > 10) {
                        buildings.add(new Area(x + k - 4, z + 3, x + k + 4, z + 11));
                        buildings.add(new Area(x + 3, z + k - 4, x + 11, z + k + 4));
                    }
                }
                Village village = new Village(x, z, new Area(x - 60, z - 50, x + 60, z + 50), buildings, paths);
                if (village.bounds().intersects(area)) {
                    found.add(village);
                }
            }
        }
        return found;
    }

    static int failures;

    static void check(boolean ok, String what) {
        if (!ok && failures++ < 20) {
            System.out.println("FAIL " + what);
        }
    }

    static RoadNetwork network(long seed) {
        return new RoadNetwork(seed * 7919, SEA, hills(seed), area -> villages(seed, area));
    }

    public static void main(String[] args) throws Exception {
        int tunnels = 0, bridges = 0, highways = 0, villageStreets = 0, villagesSeen = 0;
        int[] lots = new int[3];
        long slowest = 0;
        int stations = 0;
        double driven = 0;
        double steepHighway = 0, steepStreet = 0;
        for (long seed = 1; seed <= 12; seed++) {
            currentSeed = seed;
            RoadNetwork network = network(seed);
            Map<Long, RoadNetwork.Column[]> seen = new HashMap<>();
            villagesSeen += villages(seed, new Area(-300, -300, 1500, 1500)).size();
            for (int i = 0; i <= 1; i++) {
                for (int j = 0; j <= 1; j++) {
                    for (boolean east : new boolean[] {true, false}) {
                        long before = System.nanoTime();
                        RoadNetwork.Highway highway = network.highway(i, j, east);
                        highway.branches();
                        RoadNetwork.Road road = highway.levelled();
                        var start = road.sample(0);
                        network.chunk((int) Math.floor(start.x()) >> 4, (int) Math.floor(start.z()) >> 4);
                        slowest = Math.max(slowest, System.nanoTime() - before);
                        highways++;
                        driven += road.length();
                        check(road.quarters(0) == highway.from().height() * 4
                                        && road.quarters(road.length()) == highway.to().height() * 4,
                                "end height, seed " + seed);
                        RoadNetwork.Mode last = RoadNetwork.Mode.GROUND;
                        for (double s = 0; s <= road.length(); s += 1) {
                            RoadNetwork.Mode mode = road.mode(s);
                            if (s >= 4) {
                                steepHighway = Math.max(steepHighway, Math.abs(road.quarters(s) - road.quarters(s - 4)) / 16.0);
                            }
                            if (mode != last) {
                                tunnels += mode == RoadNetwork.Mode.TUNNEL ? 1 : 0;
                                bridges += mode == RoadNetwork.Mode.BRIDGE ? 1 : 0;
                                last = mode;
                            }
                            var sample = road.sample(s);
                            for (int side : new int[] {-8, 0, 8}) {
                                int x = (int) Math.floor(sample.x() - sample.dirZ() * side);
                                int z = (int) Math.floor(sample.z() + sample.dirX() * side);
                                RoadNetwork.Column column = column(network, seen, x, z);
                                check(column != null && column.road(), "hole in highway at " + x + " " + z
                                        + " seed " + seed + " s " + Math.round(s) + "/" + Math.round(road.length())
                                        + " in village " + inVillage(seed, x, z));
                                if (column != null && column.road()) {
                                    check(Math.abs(column.quarters() - road.quarters(s)) <= 4,
                                            "highway height jump at " + x + " " + z + " seed " + seed + ": "
                                                    + column.quarters() + " / " + road.quarters(s));
                                }
                            }
                        }
                        for (RoadNetwork.Branch branch : highway.branches()) {
                            if (branch.village() != null) {
                                villageStreets++;
                            } else {
                                lots[branch.lotHalf() < 20 ? 0 : branch.lotHalf() < 40 ? 1 : 2]++;
                            }
                            RoadNetwork.Road street = branch.road();
                            if (branch.station() >= 0) {
                                stations++;
                                // Every column of the plan is there once, but for the few the street runs over.
                                java.util.Set<Integer> parts = new java.util.HashSet<>();
                                for (int x = branch.lotX() - 14; x <= branch.lotX() + 14; x++) {
                                    for (int z = branch.lotZ() - 14; z <= branch.lotZ() + 14; z++) {
                                        RoadNetwork.Column column = column(network, seen, x, z);
                                        if (column != null && column.station()) {
                                            check(column.yardFacing() == branch.station(), "station faces two ways");
                                            check(parts.add(column.yardB() * 100 + column.yardA()), "station column twice");
                                        }
                                    }
                                }
                                int missing = 0;
                                for (int a = 0; a < RoadNetwork.YARD; a++) {
                                    for (int b = 0; b < RoadNetwork.YARD; b++) {
                                        boolean there = parts.contains(b * 100 + a);
                                        missing += there ? 0 : 1;
                                        check(there || b < 4, "station lacks " + a + " " + b + ", seed " + seed);
                                    }
                                }
                                check(missing < 60, "street covers " + missing + " columns of a station");
                            }
                            check(Math.abs(street.quarters(0) - road.quarters(branch.at())) <= 1,
                                    "street starts at another height, seed " + seed + ": " + street.quarters(0)
                                            + " / " + road.quarters(branch.at()));
                            double step = 0;
                            for (double s = 4; s <= street.length(); s += 1) {
                                steepStreet = Math.max(steepStreet, Math.abs(street.quarters(s) - street.quarters(s - 4)) / 16.0);
                            }
                            for (double s = 0; s <= street.length(); s += 1) {
                                var sample = street.sample(s);
                                int x = (int) Math.floor(sample.x());
                                int z = (int) Math.floor(sample.z());
                                RoadNetwork.Column column = column(network, seen, x, z);
                                check(inVillage(seed, x, z) || column != null && column.road(),
                                        "hole in street at " + x + " " + z + " seed " + seed + " s " + s + " "
                                                + column);
                                if (s > 0) {
                                    step = Math.max(step, Math.abs(street.quarters(s) - street.quarters(s - 1)));
                                }
                            }
                            check(step <= 3, "street too steep, seed " + seed + ": " + step / 4);
                        }
                    }
                }
            }
            seen.forEach((key, columns) -> {
                for (int n = 0; columns != null && n < 256; n++) {
                    if (columns[n] != null) {
                        int x = (int) (key >> 32) * 16 + (n & 15);
                        int z = (int) (long) key * 16 + (n >> 4);
                        check(!inVillage(seedOf(network), x, z), "column inside a village piece at " + x + " " + z);
                    }
                }
            });
            // The same chunks again from a fresh network, visited in another order, must come out identical.
            if (seed % 3 == 1) {
                RoadNetwork again = network(seed);
                seen.keySet().stream().sorted((p, q) -> Long.compare(q * 31 % 1009, p * 31 % 1009)).forEach(key -> {
                    RoadNetwork.Column[] other = again.chunk((int) (key >> 32), (int) (long) key);
                    check(java.util.Arrays.equals(other, seen.get(key)), "chunk differs on second run");
                });
            }
        }
        System.out.println("highways " + highways + ", tunnels " + tunnels + ", bridges " + bridges
                + ", village streets " + villageStreets + " (villages about " + villagesSeen + "), lots small/mid/city "
                + lots[0] + "/" + lots[1] + "/" + lots[2] + ", slowest first chunk " + slowest / 1_000_000 + " ms");
        System.out.println("fuel stations " + stations + ", one every "
                + Math.round(driven / Math.max(1, stations)) + " blocks of highway");
        System.out.println("steepest highway 1 in " + Math.round(10 / steepHighway) / 10.0 + ", street 1 in "
                + Math.round(10 / steepStreet) / 10.0);
        System.out.println(failures == 0 ? "OK" : failures + " failures");
        if (args.length > 0) {
            draw(args[0], 6);
        }
        System.exit(failures == 0 ? 0 : 1);
    }

    private static long currentSeed;

    static long seedOf(RoadNetwork network) {
        return currentSeed;
    }

    static boolean inVillage(long seed, int x, int z) {
        for (Village village : villages(seed, new Area(x, z, x, z))) {
            for (Area area : village.buildings()) {
                if (area.contains(x + 0.5, z + 0.5)) {
                    return true;
                }
            }
        }
        return false;
    }

    static RoadNetwork.Column column(RoadNetwork network, Map<Long, RoadNetwork.Column[]> seen, int x, int z) {
        long key = RoadNetwork.key(x >> 4, z >> 4);
        if (!seen.containsKey(key)) {
            seen.put(key, network.chunk(x >> 4, z >> 4));
        }
        RoadNetwork.Column[] chunk = seen.get(key);
        return chunk == null ? null : chunk[(z & 15) * 16 + (x & 15)];
    }

    /** A map seen from above, one pixel for two blocks. */
    static void draw(String file, long seed) throws Exception {
        RoadNetwork network = network(seed);
        int size = 900, from = -200;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        RoadNetwork.Terrain terrain = hills(seed);
        for (int px = 0; px < size; px++) {
            for (int pz = 0; pz < size; pz++) {
                int x = from + px * 2, z = from + pz * 2;
                int height = terrain.height(x, z);
                int colour = height < SEA ? 0x4070c0 : 0x5a8c46 + Math.min(60, height - SEA) * 0x010101;
                RoadNetwork.Column[] chunk = network.chunk(x >> 4, z >> 4);
                RoadNetwork.Column column = chunk == null ? null : chunk[(z & 15) * 16 + (x & 15)];
                if (column != null) {
                    colour = switch (column.kind()) {
                        case ASPHALT -> column.mode() == RoadNetwork.Mode.TUNNEL ? 0xb040b0
                                : column.mode() == RoadNetwork.Mode.BRIDGE ? 0xd08030 : 0x303034;
                        case SIDEWALK -> 0xbbbbbb;
                        case LOT -> column.station() ? 0xff4040 : 0xe0d080;
                        case VERGE -> 0x8aa860;
                    };
                }
                if (inVillage(seed, x, z)) {
                    colour = 0xc03030;
                }
                image.setRGB(px, pz, colour);
            }
        }
        ImageIO.write(image, "png", new File(file));
    }
}
