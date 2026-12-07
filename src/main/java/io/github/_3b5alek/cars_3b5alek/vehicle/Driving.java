package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * The numbers behind arcade driving. Speeds are blocks per tick (20 ticks per second).
 * These are first guesses, meant to be tuned by feel.
 */
final class Driving {
    static final double TOP_SPEED_ROAD = 0.70;
    static final double TOP_SPEED_ELSEWHERE = 0.35;
    static final double TOP_SPEED_REVERSE = 0.15;
    static final double ACCELERATION = 0.012;
    static final double BRAKE = 0.040;
    static final double COAST = 0.006;
    /** How much sideways sliding survives each tick: lower grips harder. */
    static final double SLIDE_ROAD = 0.45;
    static final double SLIDE_ELSEWHERE = 0.70;
    static final float TURN_DEGREES = 4.5F;
    /** Below this speed the car turns less, and a standing car cannot turn. */
    static final double FULL_TURN_SPEED = 0.20;

    private Driving() {
    }

    /** The new forward speed (negative is backwards) after one tick of pedals. */
    static double speed(double speed, boolean forward, boolean backward, boolean fastRoad) {
        double top = fastRoad ? TOP_SPEED_ROAD : TOP_SPEED_ELSEWHERE;
        if (forward && !backward) {
            if (speed < 0) {
                return Math.min(0, speed + BRAKE);
            }
            // Too fast for this ground (just left the road): slow down gently.
            return speed > top ? Math.max(top, speed - COAST * 2) : Math.min(top, speed + ACCELERATION);
        }
        if (backward && !forward) {
            if (speed > 0) {
                return Math.max(0, speed - BRAKE);
            }
            return Math.max(-TOP_SPEED_REVERSE, speed - ACCELERATION);
        }
        return speed > 0 ? Math.max(0, speed - COAST) : Math.min(0, speed + COAST);
    }

    /** Degrees to turn this tick. Positive turns right; reversing mirrors it, like a real car. */
    static float turn(double speed, boolean left, boolean right) {
        int steer = (right ? 1 : 0) - (left ? 1 : 0);
        double share = Math.min(1, Math.abs(speed) / FULL_TURN_SPEED);
        return (float) (steer * TURN_DEGREES * share * Math.signum(speed));
    }
}
