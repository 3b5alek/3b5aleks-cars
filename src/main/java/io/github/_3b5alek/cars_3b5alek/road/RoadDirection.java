package io.github._3b5alek.cars_3b5alek.road;

/**
 * The eight directions a road can start or end in, numbered like the game's view angle: 0 south, 1 south-west,
 * 2 west and so on clockwise. Plain Java so it can be tested without the game.
 */
public final class RoadDirection {
    private RoadDirection() {
    }

    public static int fromYaw(double yaw) {
        return Math.floorMod((int) Math.round(yaw / 45.0), 8);
    }

    public static double x(int direction) {
        return -Math.sin(direction * Math.PI / 4);
    }

    public static double z(int direction) {
        return Math.cos(direction * Math.PI / 4);
    }

    /** The direction along an existing road that is closest to the way the player faces. */
    public static int along(double yawOfRoad, double playerYaw) {
        double difference = Math.floorMod(Math.round(playerYaw - yawOfRoad), 360L);
        return fromYaw(difference > 90 && difference < 270 ? yawOfRoad + 180 : yawOfRoad);
    }

    /** From the painted pieces' numbering (0 north, clockwise) to this one. */
    public static int fromPiece(int pieceDirection) {
        return Math.floorMod(pieceDirection + 4, 8);
    }

    /** Angle between two view angles, 0 to 180 degrees. */
    public static double between(double yaw, double other) {
        double difference = Math.floorMod(Math.round(yaw - other), 360L);
        return Math.min(difference, 360 - difference);
    }
}
