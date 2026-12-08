import io.github._3b5alek.cars_3b5alek.garage.Assembly;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;

/** Checks the garage assembly rules; run with the compiled classes on the class path. */
public class AssemblyCheck {
    private static int failed;

    private static void expect(boolean ok, String what) {
        if (!ok) {
            System.out.println("FAILED: " + what);
            failed++;
        }
    }

    public static void main(String[] args) {
        Assembly car = new Assembly();
        expect(car.check(CarPartKind.ENGINE_1) == Assembly.Problem.FRAME_FIRST, "nothing before the frame");
        expect(car.add(CarPartKind.FRAME_COUPE), "frame goes in");
        expect(car.check(CarPartKind.FRAME_SEDAN) == Assembly.Problem.ALREADY_IN, "one frame");
        expect(car.check(CarPartKind.STORAGE_2) == Assembly.Problem.TOO_BIG, "coupe takes small storage only");
        // Free order: wheels before the engine.
        expect(car.add(CarPartKind.SPORTS_WHEEL), "first wheel");
        expect(car.check(CarPartKind.BASIC_WHEEL) == Assembly.Problem.WHEELS_DIFFER, "wheels must match");
        for (int i = 0; i < 3; i++) {
            expect(car.add(CarPartKind.SPORTS_WHEEL), "more wheels");
        }
        expect(car.check(CarPartKind.SPORTS_WHEEL) == Assembly.Problem.ALREADY_IN, "four wheels at most");
        for (CarPartKind part : new CarPartKind[] {CarPartKind.ENGINE_3, CarPartKind.GEARBOX_2, CarPartKind.FUEL_TANK,
                CarPartKind.CAR_SEATS, CarPartKind.LIGHT_PANELS_2, CarPartKind.CAR_GLASS}) {
            expect(car.add(part), "adds " + part);
        }
        expect(car.missing().equals(java.util.List.of(CarPartKind.Slot.LIGHTS)), "only lights missing: " + car.missing());
        expect(car.add(CarPartKind.CAR_LIGHTS) && car.missing().isEmpty(), "complete without extras");
        expect(car.add(CarPartKind.TURBO_1), "extras go in after the wheels");
        expect(car.build().equals(new CarBuild(CarBody.COUPE, 1, 3, 1, 0, 2, 0, 2)), "build is " + car.build());
        expect(car.removeLast() == CarPartKind.TURBO_1 && car.build().turbo() == 0, "last part comes back");
        while (car.removeLast() != null) {
            // take everything out
        }
        expect(car.isEmpty() && car.groups() == 0, "empty again");
        System.out.println(failed == 0 ? "OK: assembly rules" : failed + " problems");
        System.exit(failed == 0 ? 0 : 1);
    }
}
