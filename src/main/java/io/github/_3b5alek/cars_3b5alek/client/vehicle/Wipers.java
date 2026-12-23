package io.github._3b5alek.cars_3b5alek.client.vehicle;

import java.util.Map;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;

/**
 * Two wiper blades that lie on a car's windscreen, whatever its shape. The screen is read from the car's glass:
 * how far forward it stands at each height. A blade is a line on that surface, turning about its foot at the
 * bottom edge. No Minecraft classes, so tools/WiperCheck.java can test it on every car.
 */
public final class Wipers {
    /** A screen lower or narrower than this, in sixteenths of a block, has no wipers: motorbikes. */
    private static final int LOWEST = 5;
    private static final int NARROWEST = 20;
    /** Where the feet are across the screen, and how long the blades are, as a share of its width. */
    private static final float[] FEET = {8 / 36.0F, 21 / 36.0F};
    private static final float LENGTH = 12 / 36.0F;
    /** The angle from upright when parked and at the far end, in radians. */
    private static final double PARKED = Math.toRadians(84);
    private static final double SWUNG = Math.toRadians(-14);
    /** How far the blade stands off the glass, so it clears the steps the glass is made of. */
    private static final float GAP = 0.7F;
    private static final int STEPS = 8;
    /** The most a frame stands in front of its glass. */
    private static final int FRAME = 2;
    /** Glass going back further than this from one height to the next is no longer the windscreen. */
    private static final int STEEPEST = 6;
    /** How far up from the bottom edge of the glass the feet are. */
    private static final float RAISED = 1.2F;

    /** Points up the middle of the screen, on its surface: height, depth, and the way from the bottom. */
    private final float[][] profile;
    private final float left;
    private final float width;
    private final float length;

    private Wipers(float[][] profile, float left, float width) {
        this.profile = profile;
        this.left = left;
        this.width = width;
        // Upright, a blade stays a little below the screen's top edge.
        this.length = Math.min(width * LENGTH, profile[profile.length - 1][2] * 0.92F - RAISED);
    }

    /** For a car of these cubes (see CarShape), of which these are glass, or null if it has no proper windscreen. */
    public static @Nullable Wipers of(Map<Integer, Integer> all, Map<Integer, Integer> glass, int centre) {
        // For each height, how far forward the glass comes near the middle of the car.
        TreeMap<Integer, Integer> front = new TreeMap<>();
        for (int key : glass.keySet()) {
            if (Math.abs(CarShape.x(key) + 0.5 - centre) <= 5) {
                front.merge(CarShape.y(key), CarShape.z(key), Math::min);
            }
        }
        if (front.isEmpty()) {
            return null;
        }
        int bottom = front.firstKey();
        int rows = 1;
        // Up to where the glass ends or juts forward again.
        while (front.containsKey(bottom + rows) && front.get(bottom + rows) >= front.get(bottom + rows - 1)
                && front.get(bottom + rows) - front.get(bottom + rows - 1) <= STEEPEST) {
            rows++;
        }
        int middle = bottom + rows / 2;
        int from = Integer.MAX_VALUE;
        int to = Integer.MIN_VALUE;
        for (int key : glass.keySet()) {
            if (CarShape.y(key) == middle && Math.abs(CarShape.z(key) - front.get(middle)) <= 2) {
                from = Math.min(from, CarShape.x(key));
                to = Math.max(to, CarShape.x(key) + 1);
            }
        }
        if (rows < LOWEST || to - from < NARROWEST) {
            return null;
        }
        // The screen's frame may stand a little in front of the glass, and the blades go over it.
        for (int row = 0; row < rows; row++) {
            for (int step = 0; step < FRAME && all.containsKey(CarShape.key(centre, bottom + row, front.get(bottom + row) - 1)); step++) {
                front.merge(bottom + row, -1, Integer::sum);
            }
        }
        float[][] profile = new float[rows + 1][];
        profile[0] = new float[] {bottom, front.get(bottom), 0};
        for (int row = 0; row < rows; row++) {
            // Leaning back, it is each cube's upper front edge that sticks out.
            float z = front.get(bottom + row);
            float[] below = profile[row];
            profile[row + 1] = new float[] {bottom + row + 1, z,
                    below[2] + (float) Math.hypot(1, z - below[1])};
        }
        return new Wipers(profile, from, to - from);
    }

    /** The surface this far up from the bottom edge: height, depth, and which way is out (height and depth again). */
    private float[] at(float way) {
        int row = 1;
        while (row < this.profile.length - 1 && this.profile[row][2] < way) {
            row++;
        }
        float[] a = this.profile[row - 1];
        float[] b = this.profile[row];
        float part = (way - a[2]) / Math.max(1.0E-3F, b[2] - a[2]);
        // The whole screen's lean, so that the blade does not wobble over its steps.
        float[] end = this.profile[this.profile.length - 1];
        float up = end[0] - this.profile[0][0];
        float back = end[1] - this.profile[0][1];
        float size = (float) Math.hypot(up, back);
        return new float[] {a[0] + (b[0] - a[0]) * part, a[1] + (b[1] - a[1]) * part, back / size, -up / size};
    }

    /**
     * One blade as points along its middle, from the foot to the tip: across, height, depth, and then the way out
     * of the glass (height and depth).
     *
     * @param swing 0 parked, 1 at the far end
     */
    public float[][] blade(int which, float swing) {
        double angle = PARKED + (SWUNG - PARKED) * swing;
        float foot = this.left + this.width * FEET[which];
        float[][] points = new float[STEPS + 1][];
        for (int i = 0; i <= STEPS; i++) {
            float along = this.length * i / STEPS;
            float[] at = at(RAISED + (float) Math.cos(angle) * along);
            points[i] = new float[] {foot + (float) Math.sin(angle) * along, at[0] + at[2] * GAP, at[1] + at[3] * GAP,
                    at[2], at[3]};
        }
        return points;
    }

    public static int count() {
        return FEET.length;
    }
}
