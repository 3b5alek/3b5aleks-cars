import io.github._3b5alek.cars_3b5alek.road.RoadShape;
import io.github._3b5alek.cars_3b5alek.road.StrokePath;
import io.github._3b5alek.cars_3b5alek.road.StrokePath.Cell;
import io.github._3b5alek.cars_3b5alek.road.StrokePath.Piece;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Checks the stroke tidying on thousands of random scribbles, and prints one sample path
 * as "x z shape quarterTurns" lines for the preview picture.
 */
public class StrokePathCheck {
    public static void main(String[] args) {
        Random random = new Random(1);
        for (int run = 0; run < 20000; run++) {
            List<Cell> raw = new ArrayList<>();
            int x = 0;
            int z = 0;
            for (int i = 0; i < 40; i++) {
                StrokePath.extend(raw, new Cell(x, z), 64);
                x += random.nextInt(5) - 2;
                z += random.nextInt(5) - 2;
            }
            check(StrokePath.tidy(raw), run);
        }
        System.out.println("OK 20000 random strokes");

        // Sample: north, a corner to the east, then back north with a one-block wobble.
        List<Cell> sample = new ArrayList<>();
        int[][] points = {{1, 14}, {1, 6}, {8, 6}, {8, 4}, {9, 3}, {8, 2}, {8, 0}};
        for (int[] p : points) {
            StrokePath.extend(sample, new Cell(p[0], p[1]), 64);
        }
        List<Cell> tidy = StrokePath.tidy(sample);
        List<Piece> pieces = StrokePath.pieces(tidy, 0);
        for (int i = 0; i < tidy.size(); i++) {
            System.out.println(tidy.get(i).x() + " " + tidy.get(i).z() + " "
                    + pieces.get(i).shape().getSerializedName() + " " + pieces.get(i).quarterTurns());
        }
    }

    private static void check(List<Cell> path, int run) {
        for (int i = 1; i < path.size(); i++) {
            Cell a = path.get(i - 1);
            Cell b = path.get(i);
            if (Math.max(Math.abs(a.x() - b.x()), Math.abs(a.z() - b.z())) != 1) {
                throw new AssertionError("gap in run " + run + ": " + path);
            }
        }
        List<Piece> pieces = StrokePath.pieces(path, 0);
        for (int i = 1; i < path.size() - 1; i++) {
            Piece piece = pieces.get(i);
            RoadShape shape = piece.shape();
            int first = (shape.firstEnd() + 2 * piece.quarterTurns()) % 8;
            int second = (shape.secondEnd() + 2 * piece.quarterTurns()) % 8;
            int back = direction(path.get(i), path.get(i - 1));
            int ahead = direction(path.get(i), path.get(i + 1));
            if (!((first == back && second == ahead) || (first == ahead && second == back))) {
                throw new AssertionError("line does not join its neighbours in run " + run + " at " + path.get(i)
                        + " back=" + back + " ahead=" + ahead + ": " + path);
            }
        }
    }

    private static int direction(Cell from, Cell to) {
        double angle = Math.toDegrees(Math.atan2(to.x() - from.x(), from.z() - to.z()));
        return (int) Math.floorMod(Math.round(angle / 45.0), 8L);
    }
}
