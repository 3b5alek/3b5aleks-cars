package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * How to lean the drawn car so its wheels meet a slope. Collision boxes cannot lean, so the car
 * itself stays level, resting on the highest ground under it; only the picture and the driver's
 * seat are tilted and lowered. No Minecraft classes, so tools/TiltCheck.java can test it.
 *
 * @param pitch radians, positive with the nose up
 * @param drop  how far the middle of the car is lowered, in blocks (zero or less)
 */
public record CarTilt(float pitch, float drop) {
    public static final CarTilt LEVEL = new CarTilt(0, 0);

    private static final double STEEPEST = Math.toRadians(32);
    private static final double LOWEST = -1.8;

    /**
     * @param frontAxle  distance of the front axle ahead of the car's middle, in blocks
     * @param rearAxle   the rear axle's, a negative number
     * @param frontGround height of the ground under the front axle, measured from the car's base
     * @param rearGround  the same under the rear axle
     */
    public static CarTilt over(double frontAxle, double rearAxle, double frontGround, double rearGround) {
        double slope = (frontGround - rearGround) / (frontAxle - rearAxle);
        double pitch = Math.clamp(Math.atan(slope), -STEEPEST, STEEPEST);
        double drop = Math.clamp(rearGround - rearAxle * slope, LOWEST, 0);
        return new CarTilt((float) pitch, (float) drop);
    }

    /** Moves part of the way to {@code target}, so quarter-block steps do not snap the car about. */
    public CarTilt towards(CarTilt target, float share) {
        return new CarTilt(pitch + (target.pitch - pitch) * share, drop + (target.drop - drop) * share);
    }

    /** Height change at a point this far ahead of the middle. */
    public double heightAt(double ahead) {
        return drop + ahead * Math.tan(pitch);
    }
}
