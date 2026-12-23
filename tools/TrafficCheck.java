import io.github._3b5alek.cars_3b5alek.road.TrafficPlan;
import io.github._3b5alek.cars_3b5alek.road.TrafficPlan.Colour;
import io.github._3b5alek.cars_3b5alek.road.TrafficPlan.Mode;
import io.github._3b5alek.cars_3b5alek.road.TrafficPlan.Road;
import java.util.Random;

/** Changes crossings at random moments and checks that two roads never drive at once, and that nobody skips yellow. */
public class TrafficCheck {
    static final Road[] ROADS = {Road.NORTH_SOUTH, Road.EAST_WEST};

    /** The lights as they were before they had settings: 10 s green, 2.5 s yellow, 1.5 s all red. */
    static Colour before(Road road, long time) {
        long moment = Math.floorMod(time + (road == Road.EAST_WEST ? 0 : 280), 560L);
        return moment < 200 ? Colour.GREEN : moment < 250 ? Colour.YELLOW : Colour.RED;
    }

    static void fail(String what) {
        throw new AssertionError(what);
    }

    public static void main(String[] args) {
        for (long time = 0; time < 3000; time++) {
            for (Road road : ROADS) {
                if (TrafficPlan.DEFAULT.colour(road, time) != before(road, time)) {
                    fail("untouched lights changed at " + time);
                }
            }
        }
        Random random = new Random(7);
        long changes = 0;
        for (int crossing = 0; crossing < 3000; crossing++) {
            TrafficPlan plan = TrafficPlan.DEFAULT;
            long now = random.nextInt(100000);
            Colour[] was = {plan.colour(ROADS[0], now), plan.colour(ROADS[1], now)};
            long[] since = {now - 1000, now - 1000};
            // When the other road was last allowed to drive.
            long[] drove = {now - 1000, now - 1000};
            boolean ordinary = true;
            for (int tick = 0; tick < 3000; tick++, now++) {
                if (random.nextInt(crossing % 2 == 0 ? 40 : 700) == 0) {
                    Mode mode = Mode.values()[random.nextInt(4)];
                    plan = plan.change(mode, random.nextInt(1500), random.nextInt(1500), Road.values()[random.nextInt(3)], now);
                    changes++;
                }
                boolean normal = plan.mode() == Mode.AUTOMATIC || plan.mode() == Mode.BY_HAND;
                int driving = 0;
                for (int i = 0; i < 2; i++) {
                    Colour colour = plan.colour(ROADS[i], now);
                    int until = plan.untilChange(ROADS[i], now);
                    if (until == 0 || until > 0 && (plan.colour(ROADS[i], now + until) == colour
                            || plan.colour(ROADS[i], now + until - 1) != colour)) {
                        fail("wrong countdown " + until + " at " + now + " " + ROADS[i] + " " + plan);
                    }
                    if (normal && (colour == Colour.BLINK || colour == Colour.OFF)) {
                        fail("dark while working");
                    }
                    if (colour != was[i]) {
                        if (normal && ordinary && was[i] == Colour.GREEN && colour != Colour.YELLOW) {
                            fail("green to " + colour + " at " + now + " " + plan);
                        }
                        if (normal && ordinary && was[i] == Colour.YELLOW && (colour != Colour.RED || now - since[i] < TrafficPlan.YELLOW)) {
                            fail("short yellow at " + now + " " + plan);
                        }
                        if (normal && colour == Colour.GREEN && now - drove[1 - i] <= TrafficPlan.CLEAR) {
                            fail("green " + (now - drove[1 - i]) + " after the other road at " + now + " " + plan);
                        }
                        was[i] = colour;
                        since[i] = now;
                    }
                    if (colour == Colour.GREEN || colour == Colour.YELLOW) {
                        driving++;
                    }
                }
                for (int i = 0; i < 2; i++) {
                    if (was[i] != Colour.RED) {
                        drove[i] = now;
                    }
                }
                if (driving > 1) {
                    fail("both roads drive at " + now + " " + plan);
                }
                ordinary = normal;
            }
        }
        System.out.println("OK: " + changes + " changes on 3000 crossings");
    }
}
