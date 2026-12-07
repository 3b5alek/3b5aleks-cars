import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadRaster;
import io.github._3b5alek.cars_3b5alek.road.RoadType;
import io.github._3b5alek.cars_3b5alek.road.StrokePath.Cell;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Builds roads that continue, branch and cross on a pretend flat world, checks the results and draws them.
 * It needs the project's runtime classpath. To print that, put this one line in a file cp.gradle:
 * allprojects { afterEvaluate { def sets = project.sourceSets; tasks.register('printCp') {
 *     def cp = sets.main.runtimeClasspath; doLast { println cp.asPath } } } }
 * then run: gradlew -I cp.gradle printCp --no-configuration-cache -q
 * Run: java -cp (that classpath) tools/RoadJunctionCheck.java picture.png
 */
public class RoadJunctionCheck {
    /** Directions as the tool numbers them: 0 south, 2 west, 4 north, 6 east, odd numbers diagonal. */
    static final int SOUTH = 0;
    static final int SOUTH_WEST = 1;
    static final int NORTH = 4;
    static final int EAST = 6;

    static final int SCALE = 10;
    static Graphics2D g;
    static int failures;

    static void check(boolean ok, String what) {
        if (!ok) {
            System.out.println("FAIL: " + what);
            failures++;
        }
    }

    public static void main(String[] args) throws Exception {
        BufferedImage image = new BufferedImage(1260, 1440, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        g.setColor(new Color(93, 128, 168));
        g.fillRect(0, 0, 1260, 1440);
        g.setFont(new Font("Consolas", Font.PLAIN, 15));

        Map<Cell, RoadRaster.Column> world = new LinkedHashMap<>();
        build(world, RoadType.STREET, 0, 0, EAST, 14, 0, EAST);
        build(world, RoadType.STREET, 14, 0, EAST, 32, 18, SOUTH);
        check(line(world, 14, 0) == 'y' && line(world, 15, 0) == 'y' && line(world, 13, 0) == 'y', "continue: join");
        draw(world, 0, 0, "Straight, then a curve continuing it");

        world = new LinkedHashMap<>();
        build(world, RoadType.STREET, 0, 8, EAST, 36, 8, EAST);
        build(world, RoadType.STREET, 18, 10, SOUTH, 18, 28, SOUTH);
        check(line(world, 18, 8) == 'y', "side: main road keeps its line past the branch");
        check(kind(world, 18, 13) == RoadRaster.Kind.ASPHALT, "side: mouth is open");
        check(line(world, 18, 20) == 'y', "side: new road is painted");
        check(kind(world, 22, 11) == RoadRaster.Kind.ASPHALT, "side: main road untouched");
        draw(world, 420, 0, "Side road at a right angle");

        world = new LinkedHashMap<>();
        build(world, RoadType.STREET, 0, 8, EAST, 36, 8, EAST);
        build(world, RoadType.STREET, 22, 10, SOUTH_WEST, 6, 26, SOUTH_WEST);
        check(line(world, 5, 8) == 'y' && line(world, 33, 8) == 'y', "45: main lines either side");
        check(line(world, 14, 18) == 'y', "45: side road is painted");
        check(kind(world, 19, 13) == RoadRaster.Kind.ASPHALT, "45: mouth is open");
        draw(world, 840, 0, "Side road at 45 degrees");

        world = new LinkedHashMap<>();
        build(world, RoadType.STREET, 0, 15, EAST, 34, 15, EAST);
        build(world, RoadType.STREET, 17, 0, SOUTH, 17, 30, SOUTH);
        for (int x = 14; x <= 20; x++) {
            for (int z = 12; z <= 18; z++) {
                check(kind(world, x, z) == RoadRaster.Kind.ASPHALT && line(world, x, z) == 0,
                        "crossroads: clean middle at " + x + "," + z);
            }
        }
        check(line(world, 5, 15) == 'y' && line(world, 17, 5) == 'y', "crossroads: lines outside the middle");
        draw(world, 0, 480, "Crossroads");

        world = new LinkedHashMap<>();
        build(world, RoadType.HIGHWAY, 0, 12, EAST, 38, 12, EAST);
        build(world, RoadType.STREET, 19, 20, SOUTH, 19, 36, SOUTH);
        check(line(world, 19, 12) == 'Y', "highway: centre line kept past a street branch");
        draw(world, 420, 480, "Street leaving a highway");

        world = new LinkedHashMap<>();
        build(world, RoadType.STREET, 0, 0, EAST, 8, 0, EAST);
        build(world, RoadType.STREET, 8, 0, EAST, 22, 14, SOUTH_WEST + 7);
        build(world, RoadType.STREET, 22, 14, SOUTH, 28, 34, SOUTH);
        draw(world, 840, 480, "Chain: straight, curve, S-bend");

        world = new LinkedHashMap<>();
        build(world, RoadType.HIGHWAY, 0, 0, EAST, 30, 30, SOUTH);
        draw(world, 0, 960, "Highway, quarter turn");

        world = new LinkedHashMap<>();
        build(world, RoadType.SMALL_HIGHWAY, 0, 0, SOUTH_WEST + 6, 28, 28, SOUTH_WEST + 6);
        draw(world, 420, 960, "Small highway at 45 degrees");

        paintedBlocksAreKept();
        g.dispose();
        ImageIO.write(image, "png", new File(args[0]));
        System.out.println(failures == 0 ? "OK: junction scenarios" : failures + " failures");
    }

    /** On random roads, every block the line painter chose must end up painted. */
    static void paintedBlocksAreKept() {
        Random random = new Random(2);
        int roads = 0;
        for (int attempt = 0; attempt < 4000 && roads < 400; attempt++) {
            RoadType type = RoadType.values()[random.nextInt(4)];
            String columns = type.columns(2 + random.nextInt(5));
            int d0 = random.nextInt(8);
            RoadCurve curve = RoadCurve.between(0, 64, 0, d0, random.nextInt(121) - 60, 64,
                    random.nextInt(121) - 60, Math.floorMod(d0 + random.nextInt(5) - 2, 8), columns);
            if (curve.problem() != RoadCurve.Problem.NONE) {
                continue;
            }
            roads++;
            Map<Cell, RoadRaster.Result> result =
                    RoadRaster.merge(curve, curve.cells(), columns, Map.of(), false, false);
            for (Cell at : RoadRaster.lines(curve, columns).keySet()) {
                RoadRaster.Result column = result.get(at);
                check(column != null && column.column().line() != null, "lost line block on " + type);
            }
        }
        System.out.println("painted blocks checked on " + roads + " random roads");
    }

    static void build(Map<Cell, RoadRaster.Column> world, RoadType type, int x0, int z0, int d0, int x1, int z1,
            int d1) {
        String columns = type.columns(type.defaultWidth());
        RoadCurve curve = RoadCurve.between(x0, 64, z0, d0, x1, 64, z1, d1 % 8, columns);
        check(curve.problem() == RoadCurve.Problem.NONE, type + " " + curve.problem());
        List<RoadCurve.Cell> cells = curve.cells();
        Map<Cell, RoadRaster.Column> old = new LinkedHashMap<>();
        for (Cell at : RoadRaster.region(cells).keySet()) {
            if (world.containsKey(at)) {
                old.put(at, world.get(at));
            }
        }
        Map<Cell, RoadRaster.Result> result = RoadRaster.merge(curve, cells, columns, old,
                carriesOn(world, curve, 2), carriesOn(world, curve, curve.length() - 2));
        result.forEach((at, column) -> world.put(at, column.column()));
        // No sliver of sidewalk may be left between two stretches of asphalt.
        world.forEach((at, column) -> {
            if (column.kind() == RoadRaster.Kind.SIDEWALK) {
                int sides = sides(world, at.x(), at.z());
                check((sides & 5) != 5 && (sides & 10) != 10 && Integer.bitCount(sides) < 3,
                        "sliver at " + at.x() + "," + at.z());
            }
        });
    }

    static boolean carriesOn(Map<Cell, RoadRaster.Column> world, RoadCurve curve, double wanted) {
        for (RoadCurve.Sample sample : curve.samples()) {
            if (sample.s() >= wanted) {
                return !world.containsKey(new Cell((int) Math.floor(sample.x()), (int) Math.floor(sample.z())));
            }
        }
        return false;
    }

    static int sides(Map<Cell, RoadRaster.Column> world, int x, int z) {
        int sides = 0;
        int[][] around = {{0, -1, 1}, {1, 0, 2}, {0, 1, 4}, {-1, 0, 8}};
        for (int[] side : around) {
            if (kind(world, x + side[0], z + side[1]) == RoadRaster.Kind.ASPHALT) {
                sides |= side[2];
            }
        }
        return sides;
    }

    static RoadRaster.Kind kind(Map<Cell, RoadRaster.Column> world, int x, int z) {
        RoadRaster.Column column = world.get(new Cell(x, z));
        return column == null ? null : column.kind();
    }

    static char line(Map<Cell, RoadRaster.Column> world, int x, int z) {
        RoadRaster.Column column = world.get(new Cell(x, z));
        return column == null || column.line() == null ? 0 : column.line().letter();
    }

    static void draw(Map<Cell, RoadRaster.Column> world, int left, int top, String title) {
        g.setColor(Color.WHITE);
        g.drawString(title, left + 12, top + 24);
        int minX = world.keySet().stream().mapToInt(Cell::x).min().orElse(0);
        int minZ = world.keySet().stream().mapToInt(Cell::z).min().orElse(0);
        int maxX = world.keySet().stream().mapToInt(Cell::x).max().orElse(0);
        int maxZ = world.keySet().stream().mapToInt(Cell::z).max().orElse(0);
        int scale = Math.min(SCALE, Math.min(396 / (maxX - minX + 1), 430 / (maxZ - minZ + 1)));
        world.forEach((at, column) -> {
            g.setColor(column.kind() == RoadRaster.Kind.SIDEWALK ? new Color(160, 160, 156) : new Color(50, 51, 54));
            g.fillRect(left + 12 + (at.x() - minX) * scale, top + 36 + (at.z() - minZ) * scale, scale, scale);
        });
        world.forEach((at, column) -> {
            int x = left + 12 + (at.x() - minX) * scale;
            int z = top + 36 + (at.z() - minZ) * scale;
            if (column.kind() == RoadRaster.Kind.SIDEWALK) {
                curb(x, z, scale, sides(world, at.x(), at.z()));
            } else if (column.line() != null) {
                paint(x, z, scale, column.line());
            }
        });
    }

    static void curb(int x, int z, int scale, int sides) {
        g.setColor(new Color(225, 225, 215));
        g.setStroke(new BasicStroke(Math.max(2, scale / 4f)));
        int far = scale - 1;
        switch (sides) {
            case 1 -> g.drawLine(x, z + 1, x + far, z + 1);
            case 2 -> g.drawLine(x + far, z, x + far, z + far);
            case 4 -> g.drawLine(x, z + far, x + far, z + far);
            case 8 -> g.drawLine(x + 1, z, x + 1, z + far);
            // Two neighbouring sides: the cut corner.
            case 3, 12 -> g.drawLine(x, z, x + far, z + far);
            case 6, 9 -> g.drawLine(x, z + far, x + far, z);
            default -> {
            }
        }
    }

    static void paint(int x, int z, int scale, RoadRaster.Line line) {
        g.setColor(line.letter() == 'y' || line.letter() == 'Y' ? new Color(229, 181, 41) : new Color(218, 219, 214));
        g.setStroke(new BasicStroke(Math.max(1.5f, scale / 8f)));
        int half = scale / 2;
        for (int end : new int[] {line.shape().firstEnd(), line.shape().secondEnd()}) {
            double angle = (end + 2 * line.quarterTurns()) * Math.PI / 4;
            double reach = line.letter() == 'y' || line.letter() == 'd' ? 0.65 : 1;
            g.drawLine(x + half, z + half, x + half + (int) Math.round(Math.signum(Math.round(Math.sin(angle) * 2))
                    * half * reach), z + half - (int) Math.round(Math.signum(Math.round(Math.cos(angle) * 2))
                    * half * reach));
        }
    }
}
