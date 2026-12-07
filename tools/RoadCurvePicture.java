import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadType;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Draws, from above, exactly the shapes the curve blocks would draw, so the geometry can be checked without
 * the game. Run: java -cp build/classes/java/main tools/RoadCurvePicture.java design/drafts/curve-built-preview.png
 */
public class RoadCurvePicture {
    static final int PIXELS = 12;
    static final Color[] COLOURS = {new Color(50, 51, 54), new Color(160, 160, 156), new Color(229, 181, 41),
            new Color(218, 219, 214), new Color(212, 212, 204)};

    public static void main(String[] args) throws Exception {
        BufferedImage image = new BufferedImage(980, 520, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(93, 128, 168));
        g.fillRect(0, 0, 980, 520);
        g.setFont(new Font("Consolas", Font.PLAIN, 15));
        // Both turn from heading east to heading south.
        draw(g, 20, "Street, quarter turn", RoadType.STREET, 34);
        draw(g, 500, "Highway, quarter turn", RoadType.HIGHWAY, 24);
        g.dispose();
        ImageIO.write(image, "png", new File(args[0]));
    }

    static void draw(Graphics2D g, int left, String title, RoadType type, int size) {
        String columns = type.columns(type.defaultWidth());
        RoadCurve curve = RoadCurve.between(0, 64, 0, 6, size, 64, size, 0, columns);
        if (curve.problem() != RoadCurve.Problem.NONE) {
            throw new AssertionError(curve.problem());
        }
        g.setColor(Color.WHITE);
        g.drawString(title, left, 24);
        int scale = Math.min(PIXELS, 460 / (size + columns.length() / 2 + 2));
        int originX = left + scale;
        int originZ = 40 + (columns.length() / 2 + 1) * scale;
        for (RoadCurve.Cell cell : curve.cells()) {
            int x = originX + cell.x() * scale;
            int z = originZ + cell.z() * scale;
            g.setColor(COLOURS[cell.sidewalk() ? RoadCurve.SIDEWALK : RoadCurve.ASPHALT]);
            g.fillRect(x, z, scale, scale);
            int[] shapes = cell.shapes();
            for (int i = 0; i < shapes.length;) {
                int kind = shapes[i] >> 8;
                int corners = shapes[i++] & 0xFF;
                Polygon polygon = new Polygon();
                for (int c = 0; c < corners; c++, i++) {
                    polygon.addPoint(x + Math.round((shapes[i] >> 16) * scale / 256f),
                            z + Math.round((shapes[i] & 0xFFFF) * scale / 256f));
                }
                g.setColor(COLOURS[kind]);
                g.fillPolygon(polygon);
            }
        }
    }
}
