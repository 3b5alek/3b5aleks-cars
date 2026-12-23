package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * Arcade driving. The numbers a car's parts can change come from its Tuning (see CarStats);
 * the rest are the same for every car. Speeds are blocks per tick.
 */
final class Driving {
    static final double BRAKE = 0.080;
    static final double COAST = 0.012;
    static final float TURN_DEGREES = 4.5F;
    /** Below this speed the car turns less, and a standing car cannot turn. */
    static final double FULL_TURN_SPEED = 0.20;

    private Driving() {
    }

    /** The new forward speed (negative is backwards) after one tick of pedals. */
    static double speed(CarStats.Tuning car, double speed, boolean forward, boolean backward, boolean brake,
            boolean fastRoad) {
        double braking = BRAKE * car.grip();
        if (brake) {
            // The brake only slows down: it never starts the car in reverse.
            return speed > 0 ? Math.max(0, speed - braking * 2) : Math.min(0, speed + braking * 2);
        }
        double top = fastRoad ? car.roadSpeed() : car.otherSpeed();
        if (forward && !backward) {
            if (speed < 0) {
                return Math.min(0, speed + braking);
            }
            // Too fast for this ground (just left the road): slow down gently.
            return speed > top ? Math.max(top, speed - COAST * 2) : Math.min(top, speed + car.acceleration());
        }
        if (backward && !forward) {
            if (speed > 0) {
                return Math.max(0, speed - braking);
            }
            return Math.max(-car.reverseSpeed(), speed - car.acceleration());
        }
        return speed > 0 ? Math.max(0, speed - COAST) : Math.min(0, speed + COAST);
    }

    /** How much of the sideways sliding survives this tick. A spoiler only helps at speed. */
    static double slide(CarStats.Tuning car, double speed, boolean fastRoad) {
        double slide = fastRoad ? car.roadSlide() : car.otherSlide();
        return Math.abs(speed) > car.spoilerFromSpeed() ? slide * car.spoilerSlide() : slide;
    }

    /** Degrees to turn this tick. Positive turns right; reversing mirrors it, like a real car. */
    static float turn(CarStats.Tuning car, double speed, boolean left, boolean right) {
        int steer = (right ? 1 : 0) - (left ? 1 : 0);
        double share = Math.min(1, Math.abs(speed) / FULL_TURN_SPEED);
        // Little grip makes the turns wider, but the car always answers to the wheel.
        return (float) (steer * TURN_DEGREES * (0.4 + 0.6 * car.grip()) * share * Math.signum(speed));
    }
}
