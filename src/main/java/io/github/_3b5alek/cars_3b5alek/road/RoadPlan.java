package io.github._3b5alek.cars_3b5alek.road;

/**
 * The geometry of a straight road between two chosen blocks. It runs north-south or east-west, whichever is
 * closer, and climbs at most one quarter block per block. Plain Java so it can be tested without the game.
 *
 * @param forwardX direction of travel, x part
 * @param forwardZ direction of travel, z part
 * @param length number of blocks along the road, including both ends
 */
public record RoadPlan(int startX, int startY, int startZ, int endY, int forwardX, int forwardZ, int length) {
    public static final int MAX_LENGTH = 128;

    public static RoadPlan between(int x0, int y0, int z0, int x1, int y1, int z1) {
        int dx = x1 - x0;
        int dz = z1 - z0;
        boolean eastWest = Math.abs(dx) >= Math.abs(dz);
        int distance = eastWest ? dx : dz;
        int step = distance < 0 ? -1 : 1;
        return new RoadPlan(x0, y0, z0, y1, eastWest ? step : 0, eastWest ? 0 : step, Math.abs(distance) + 1);
    }

    /** Shortest road that can reach the end height. */
    public int lengthNeeded() {
        return Math.abs(this.endY - this.startY) * 4 + 1;
    }

    public boolean tooSteep() {
        return this.length < lengthNeeded();
    }

    public boolean tooLong() {
        return this.length > MAX_LENGTH;
    }

    /** Height of the road surface at this distance, in quarter blocks above y = 0. */
    public int surfaceQuarters(int along) {
        int start = (this.startY + 1) * 4;
        if (this.length == 1) {
            return start;
        }
        int rise = (this.endY - this.startY) * 4;
        return start + Math.floorDiv(2 * along * rise + (this.length - 1), 2 * (this.length - 1));
    }

    /** World x of a block: along the road, and sideways (positive is to the right of travel). */
    public int x(int along, int side) {
        return this.startX + this.forwardX * along - this.forwardZ * side;
    }

    public int z(int along, int side) {
        return this.startZ + this.forwardZ * along + this.forwardX * side;
    }
}
