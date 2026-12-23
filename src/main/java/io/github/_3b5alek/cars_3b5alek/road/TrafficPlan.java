package io.github._3b5alek.cars_3b5alek.road;

/**
 * What the lights of one crossing do, worked out from the world's age alone, so the server and every player
 * agree without being told each change. No Minecraft classes, so tools/TrafficCheck.java can test it.
 *
 * <p>Whatever is changed, a road that has green gets yellow and then everyone red before the new plan begins.
 *
 * @param northSouth how long the road running north and south has green, in ticks
 * @param eastWest   the same for the road running east and west
 * @param hand       by hand: the road that has green
 * @param start      when the plan begins; before that the crossing is being cleared
 * @param clearing   the road that still had green when the plan was made, and first gets yellow
 * @param first      the road that automatic begins with
 */
public record TrafficPlan(Mode mode, int northSouth, int eastWest, Road hand, long start, Road clearing, Road first) {
    public enum Mode {
        AUTOMATIC, BY_HAND, BLINK, OFF
    }

    /** One of the two roads of a crossing, or none of them. */
    public enum Road {
        NONE, NORTH_SOUTH, EAST_WEST;

        Road other() {
            return this == NORTH_SOUTH ? EAST_WEST : NORTH_SOUTH;
        }
    }

    public enum Colour {
        RED, YELLOW, GREEN, BLINK, OFF
    }

    public static final int YELLOW = 50;
    /** Everyone red, so that the crossing can clear. */
    public static final int CLEAR = 30;
    public static final int SHORTEST = 3 * 20;
    public static final int LONGEST = 60 * 20;
    /** Never: the colour stays until someone changes the plan. */
    public static final int NEVER = -1;

    /** What every light does until someone changes it: ten seconds each, by the world's clock. */
    public static final TrafficPlan DEFAULT =
            new TrafficPlan(Mode.AUTOMATIC, 200, 200, Road.NONE, 0, Road.NONE, Road.EAST_WEST);

    public TrafficPlan {
        northSouth = Math.clamp(northSouth, SHORTEST, LONGEST);
        eastWest = Math.clamp(eastWest, SHORTEST, LONGEST);
        if (first == Road.NONE) {
            first = Road.EAST_WEST;
        }
    }

    public int green(Road road) {
        return road == Road.NORTH_SOUTH ? northSouth : eastWest;
    }

    /** The plan with these settings, made at this moment: it begins once the crossing is clear. */
    public TrafficPlan change(Mode mode, int northSouth, int eastWest, Road hand, long now) {
        if (mode == Mode.BY_HAND && hand != Road.NONE && colour(hand, now) == Colour.GREEN) {
            // It has green already and keeps it.
            return new TrafficPlan(mode, northSouth, eastWest, hand, now, Road.NONE, hand);
        }
        Road moving = moving(now);
        long start = now + CLEAR + (moving == Road.NONE ? 0 : YELLOW);
        return new TrafficPlan(mode, northSouth, eastWest, hand, start, moving, moving == Road.NONE ? first : moving.other());
    }

    /** The road that may drive now, on green or yellow. */
    public Road moving(long now) {
        for (Road road : new Road[] {Road.NORTH_SOUTH, Road.EAST_WEST}) {
            Colour colour = colour(road, now);
            if (colour == Colour.GREEN || colour == Colour.YELLOW) {
                return road;
            }
        }
        return Road.NONE;
    }

    public Colour colour(Road road, long now) {
        if (mode == Mode.BLINK) {
            return Colour.BLINK;
        }
        if (mode == Mode.OFF) {
            return Colour.OFF;
        }
        if (now < start) {
            return road == clearing && now < start - CLEAR ? Colour.YELLOW : Colour.RED;
        }
        if (mode == Mode.BY_HAND) {
            return road == hand ? Colour.GREEN : Colour.RED;
        }
        long moment = moment(road, now);
        return moment < green(road) ? Colour.GREEN : moment < green(road) + YELLOW ? Colour.YELLOW : Colour.RED;
    }

    private int cycle() {
        return northSouth + eastWest + 2 * (YELLOW + CLEAR);
    }

    /** When a road's first green begins. */
    private long begins(Road road) {
        return start + (road == first ? 0 : green(first) + YELLOW + CLEAR);
    }

    /** How far into its own round a road is; its green comes first. */
    private long moment(Road road, long now) {
        return Math.floorMod(now - begins(road), (long) cycle());
    }

    /** Ticks until this road's colour changes, or NEVER. */
    public int untilChange(Road road, long now) {
        if (mode == Mode.BLINK || mode == Mode.OFF) {
            return NEVER;
        }
        if (now < start && road == clearing && now < start - CLEAR) {
            return (int) (start - CLEAR - now);
        }
        if (mode == Mode.BY_HAND) {
            return now < start && road == hand ? (int) (start - now) : NEVER;
        }
        if (now < start) {
            return (int) (begins(road) - now);
        }
        long moment = moment(road, now);
        int green = green(road);
        return (int) ((moment < green ? green : moment < green + YELLOW ? green + YELLOW : cycle()) - moment);
    }
}
