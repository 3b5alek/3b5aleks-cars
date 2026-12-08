package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * Where the car's solid boxes are. Minecraft's collision boxes cannot turn, so a long car is
 * covered by small square ones, two across and three to eight along, that move round as it steers.
 * Square boxes stick out a little (about a fifth of a block) when the car points diagonally.
 *
 * <p>Every car entity has the same number of box entities, as their ids follow the car's. A body
 * that needs fewer rows lets the spare ones lie on top of its last row.
 */
public final class CarFootprint {
    public static final int ACROSS = 2;
    public static final int MOST_ALONG = 8;
    public static final int BOXES = ACROSS * MOST_ALONG;

    private CarFootprint() {
    }

    /** Width and depth of each box in blocks: a little under half the width of the vehicle. */
    public static double side(CarBody body) {
        return body.width * 1.05 / 36;
    }

    /** The row of a box, 0 at the nose. */
    public static int row(CarBody body, int box) {
        return Math.min(box / ACROSS, body.rows() - 1);
    }

    /** Where box number {@code box} is from the middle of the car, as {x, z}, for a car turned {@code yRot} degrees. */
    public static double[] offset(CarBody body, int box, float yRot) {
        double side = side(body);
        double across = (box % ACROSS == 0 ? 0.5 : -0.5) * side;
        double along = body.length / 32.0 - side / 2 - row(body, box) * (body.length / 16.0 - side) / (body.rows() - 1);
        double angle = Math.toRadians(yRot);
        return new double[] {
            across * Math.cos(angle) - along * Math.sin(angle),
            along * Math.cos(angle) + across * Math.sin(angle)
        };
    }

    /** How tall a box is, in blocks: as tall as that fifth of the car. */
    public static double height(CarBuild build, int box) {
        return (build.body().rowHeight(row(build.body(), box)) + build.lift()) / 16.0;
    }
}
