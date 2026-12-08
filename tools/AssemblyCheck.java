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
        expect(car.put(CarPartKind.FRAME_COUPE) != null, "frame goes in");
        expect(car.check(CarPartKind.FRAME_SEDAN) == Assembly.Problem.ALREADY_IN, "one frame");
        expect(car.check(CarPartKind.STORAGE_2) == Assembly.Problem.TOO_BIG, "coupe takes small storage only");
        // Free order: wheels before the engine.
        expect(car.put(CarPartKind.SPORTS_WHEEL) != null, "first wheel");
        for (int i = 0; i < 3; i++) {
            expect(car.put(CarPartKind.SPORTS_WHEEL) != null, "more wheels");
        }
        expect(car.needed(CarPartKind.BASIC_WHEEL) == 4, "changing wheels takes four");
        expect(car.put(CarPartKind.BASIC_WHEEL).size() == 4 && car.count(CarPartKind.Slot.WHEEL) == 4, "wheels swapped");
        expect(car.put(CarPartKind.SPORTS_WHEEL).size() == 4, "and swapped back");
        expect(car.check(CarPartKind.SPORTS_WHEEL) == Assembly.Problem.ALREADY_IN, "four wheels at most");
        for (CarPartKind part : new CarPartKind[] {CarPartKind.ENGINE_3, CarPartKind.GEARBOX_2, CarPartKind.FUEL_TANK,
                CarPartKind.CAR_SEATS, CarPartKind.LIGHT_PANELS_2, CarPartKind.CAR_GLASS}) {
            expect(car.put(part) != null, "adds " + part);
        }
        expect(car.missing().equals(java.util.List.of(CarPartKind.Slot.LIGHTS)), "only lights missing: " + car.missing());
        expect(car.put(CarPartKind.CAR_LIGHTS) != null && car.missing().isEmpty(), "complete without extras");
        expect(car.put(CarPartKind.TURBO_1) != null, "extras go in after the wheels");
        expect(car.check(CarPartKind.FRAME_SEDAN) == Assembly.Problem.ALREADY_IN, "the frame never swaps");
        expect(car.check(CarPartKind.ENGINE_3) == Assembly.Problem.ALREADY_IN, "the same engine again");
        expect(car.put(CarPartKind.ENGINE_1).equals(java.util.List.of(CarPartKind.ENGINE_3)), "engine swapped out");
        car.put(CarPartKind.ENGINE_3);
        expect(car.build().equals(new CarBuild(CarBody.COUPE, 1, 3, 1, 0, 2, 0, 2)), "build is " + car.build());
        expect(car.removeLast() == CarPartKind.TURBO_1 && car.build().turbo() == 0, "last part comes back");
        while (car.removeLast() != null) {
            // take everything out
        }
        expect(car.isEmpty() && car.groups() == 0, "empty again");
        // The screen's way in: replace one place, keeping where it sits in the order.
        car.takeApart(CarBuild.basic(CarBody.SEDAN));
        int size = car.parts().size();
        car.set(CarPartKind.Slot.ENGINE, CarPartKind.ENGINE_3, 1);
        expect(car.parts().get(1) == CarPartKind.ENGINE_3 && car.parts().size() == size, "engine replaced in place");
        car.set(CarPartKind.Slot.WHEEL, CarPartKind.SPORTS_WHEEL, 9);
        expect(car.count(CarPartKind.Slot.WHEEL) == 4 && car.build().wheels() == 1, "never more than four wheels");
        car.set(CarPartKind.Slot.ENGINE, null, 0);
        expect(car.missing().equals(java.util.List.of(CarPartKind.Slot.ENGINE)), "engine taken out");
        car.set(CarPartKind.Slot.ENGINE, CarPartKind.ENGINE_2, 1);
        expect(car.missing().isEmpty() && car.parts().get(0) == CarPartKind.FRAME_SEDAN, "frame still first");
        car.clear();
        // Every car that can exist must come apart and go back together as itself.
        int builds = 0;
        for (CarBody body : CarBody.values()) {
            // A prime step still visits every mix of parts across the bodies, in reasonable time.
            for (int packed = 0; packed < 1 << 16; packed += body.ordinal() < 5 ? 1 : 97) {
                CarBuild build = CarBuild.unpack(body.ordinal() & 15 | packed << 4 | body.ordinal() >> 4 << 20);
                expect(build.body() == body, "body number of " + body);
                car.takeApart(build);
                Assembly again = new Assembly();
                car.parts().forEach(again::put);
                expect(car.missing().isEmpty() && car.build().equals(build) && again.build().equals(build)
                        && again.parts().equals(car.parts()), "round trip of " + build);
                builds++;
                if (failed > 5) {
                    System.exit(1);
                }
            }
        }
        System.out.println("Took apart and rebuilt " + builds + " cars");
        System.out.println(failed == 0 ? "OK: assembly rules" : failed + " problems");
        System.exit(failed == 0 ? 0 : 1);
    }
}
