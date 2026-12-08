package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * Where the car's solid boxes are. Minecraft's collision boxes cannot turn, so a long car is
 * covered by small square ones, two across and five along, that move round as it steers.
 * Square boxes stick out a little (about a fifth of a block) when the car points diagonally.
 */
public final class CarFootprint {
    public static final int ACROSS = 2;
    public static final int ALONG = 5;
    public static final int BOXES = ACROSS * ALONG;
    /** Width and depth of each box in blocks: half the width of a car. */
    public static final double SIDE = 1.05;

    private CarFootprint() {
    }

    /** The row of a box, 0 at the nose. */
    public static int row(int box) {
        return box / ACROSS;
    }

    /** Where box number {@code box} is from the middle of the car, as {x, z}, for a car turned {@code yRot} degrees. */
    public static double[] offset(CarBody body, int box, float yRot) {
        double across = (box % ACROSS == 0 ? 0.5 : -0.5) * SIDE;
        double along = body.length / 32.0 - SIDE / 2 - row(box) * (body.length / 16.0 - SIDE) / (ALONG - 1);
        double angle = Math.toRadians(yRot);
        return new double[] {
            across * Math.cos(angle) - along * Math.sin(angle),
            along * Math.cos(angle) + across * Math.sin(angle)
        };
    }

    /** How tall a box is, in blocks: as tall as that fifth of the car. */
    public static double height(CarBuild build, int box) {
        return (build.body().rowHeight(row(box)) + build.lift()) / 16.0;
    }
}
