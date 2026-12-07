// Checks the Road Tool geometry without starting the game.
// Run:  java -cp build/classes/java/main tools/RoadPlanCheck.java
import io.github._3b5alek.cars_3b5alek.road.RoadPlan;
import io.github._3b5alek.cars_3b5alek.road.RoadType;
import java.util.Random;

public class RoadPlanCheck {
    public static void main(String[] args) {
        Random random = new Random(5);
        int checked = 0;
        for (int i = 0; i < 20000; i++) {
            RoadPlan plan = RoadPlan.between(random.nextInt(41) - 20, random.nextInt(21) - 10, random.nextInt(41) - 20,
                    random.nextInt(201) - 100, random.nextInt(21) - 10, random.nextInt(201) - 100);
            if (plan.tooSteep()) {
                continue;
            }
            checked++;
            check(plan.surfaceQuarters(0) == (plan.startY() + 1) * 4, "start height " + plan);
            check(plan.length() == 1 || plan.surfaceQuarters(plan.length() - 1) == (plan.endY() + 1) * 4, "end height " + plan);
            for (int a = 1; a < plan.length(); a++) {
                check(Math.abs(plan.surfaceQuarters(a) - plan.surfaceQuarters(a - 1)) <= 1, "step too big " + plan);
            }
        }
        // Heading north, "right" must be east.
        RoadPlan north = RoadPlan.between(0, 64, 0, 0, 64, -5);
        check(north.x(0, 1) == 1 && north.z(0, 1) == 0, "right of north");
        for (RoadType type : RoadType.values()) {
            String columns = type.columns(9);
            int curbs = 0;
            for (int c = 0; c < columns.length(); c++) {
                curbs += Math.abs(RoadType.curbSide(columns, c));
            }
            System.out.println(type.id() + " width " + columns.length() + " curbs " + curbs);
        }
        System.out.println("OK, " + checked + " buildable plans checked");
    }

    static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }
}
