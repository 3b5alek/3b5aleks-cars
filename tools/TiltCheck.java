import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarTilt;

/** Checks that a tilted car's wheels end up on the ground, going up and down each road slope. */
public class TiltCheck {
    public static void main(String[] args) {
        int failed = 0;
        for (CarBody body : CarBody.values()) {
            double front = body.frontAxleAhead();
            double rear = body.rearAxleAhead();
            for (double slope : new double[] {0, 1 / 12.0, -1 / 12.0, 1 / 6.0, -1 / 6.0, 0.25, -0.25, 0.5, -0.5}) {
                // The car rests on the highest ground under it, which is at one end.
                double base = Math.abs(slope) * body.length / 32.0;
                CarTilt tilt = CarTilt.over(front, rear, front * slope - base, rear * slope - base);
                double frontGap = tilt.heightAt(front) - (front * slope - base);
                double rearGap = tilt.heightAt(rear) - (rear * slope - base);
                boolean rightWay = Math.signum(tilt.pitch()) == Math.signum(slope);
                if (Math.abs(frontGap) > 0.02 || Math.abs(rearGap) > 0.02 || !rightWay) {
                    System.out.printf("%s slope %.3f: wheels off by %.3f and %.3f%n", body, slope, frontGap, rearGap);
                    failed++;
                }
            }
        }
        System.out.println(failed == 0 ? "OK: wheels meet the ground on every slope" : failed + " problems");
        System.exit(failed == 0 ? 0 : 1);
    }
}
