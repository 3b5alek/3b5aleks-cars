package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.client.vehicle.CarShape;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A car being put together: the parts in the order they went in. The frame goes first, the rest
 * in any order. No Minecraft classes, so tools/AssemblyCheck.java can test the rules.
 */
public final class Assembly {
    /** Why a part cannot go in. */
    public enum Problem {
        NONE, FRAME_FIRST, ALREADY_IN, TOO_BIG
    }

    private final List<CarPartKind> parts = new ArrayList<>();

    public List<CarPartKind> parts() {
        return List.copyOf(parts);
    }

    public boolean isEmpty() {
        return parts.isEmpty();
    }

    /**
     * Whether a part can be used on this car. A part for a place that already holds a different
     * one is fine: the two are swapped. Only the frame can never be swapped.
     */
    public Problem check(CarPartKind part) {
        if (parts.isEmpty()) {
            return part.slot == CarPartKind.Slot.FRAME ? Problem.NONE : Problem.FRAME_FIRST;
        }
        if (part.slot == CarPartKind.Slot.FRAME) {
            return Problem.ALREADY_IN;
        }
        if (part.slot == CarPartKind.Slot.STORAGE && part.value > body().maxStorage) {
            return Problem.TOO_BIG;
        }
        CarPartKind there = find(part.slot);
        boolean full = count(part.slot) >= capacity(part.slot);
        return there == part && full ? Problem.ALREADY_IN : Problem.NONE;
    }

    /**
     * How many of this item one use takes. All four wheels must be the same kind, so changing
     * the kind takes as many new wheels as there are old ones.
     */
    public int needed(CarPartKind part) {
        CarPartKind there = find(part.slot);
        return part.slot == CarPartKind.Slot.WHEEL && there != null && there != part ? count(part.slot) : 1;
    }

    /** Puts a part in. Returns what came out to make room, or null if it cannot go in. */
    public @Nullable List<CarPartKind> put(CarPartKind part) {
        if (check(part) != Problem.NONE) {
            return null;
        }
        CarPartKind there = find(part.slot);
        if (there == null || there == part) {
            parts.add(part);
            return List.of();
        }
        List<CarPartKind> out = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            // The new part takes the old one's place, so the order of taking back stays the same.
            if (parts.get(i).slot == part.slot) {
                out.add(parts.set(i, part));
            }
        }
        return out;
    }

    /**
     * Replaces everything in one place with {@code count} of a part, where the old one was in the
     * order. Null empties the place. The screen uses this; it checks the rules itself.
     */
    public void set(CarPartKind.Slot slot, @Nullable CarPartKind part, int count) {
        int at = 0;
        while (at < parts.size() && parts.get(at).slot != slot) {
            at++;
        }
        parts.removeIf(there -> there.slot == slot);
        if (part != null) {
            for (int i = 0; i < Math.min(count, capacity(slot)); i++) {
                parts.add(Math.min(at, parts.size()), part);
            }
        }
    }

    /** Fills an empty holder with everything a finished car is made of, extras last. */
    public void takeApart(CarBuild build) {
        parts.clear();
        parts.add(of(CarPartKind.Slot.FRAME, build.body().ordinal()));
        parts.add(of(CarPartKind.Slot.ENGINE, build.engine()));
        parts.add(of(CarPartKind.Slot.GEARBOX, build.gearbox()));
        parts.add(of(CarPartKind.Slot.TANK, build.tank() - 1));
        parts.add(CarPartKind.CAR_SEATS);
        parts.add(of(CarPartKind.Slot.PANELS, build.panels()));
        parts.add(CarPartKind.CAR_GLASS);
        parts.add(CarPartKind.CAR_LIGHTS);
        for (int wheel = 0; wheel < build.body().wheels; wheel++) {
            parts.add(of(CarPartKind.Slot.WHEEL, build.wheels()));
        }
        if (build.turbo() > 0) {
            parts.add(of(CarPartKind.Slot.TURBO, build.turbo()));
        }
        if (build.spoiler() > 0) {
            parts.add(of(CarPartKind.Slot.SPOILER, build.spoiler()));
        }
        if (build.storage() > 0) {
            parts.add(of(CarPartKind.Slot.STORAGE, build.storage()));
        }
    }

    private static CarPartKind of(CarPartKind.Slot slot, int value) {
        for (CarPartKind part : CarPartKind.values()) {
            if (part.slot == slot && part.value == value) {
                return part;
            }
        }
        throw new IllegalStateException("No part for " + slot + " " + value);
    }

    /** Takes back the part put in last, which can only be the frame once it is alone. */
    public @Nullable CarPartKind removeLast() {
        return parts.isEmpty() ? null : parts.removeLast();
    }

    public void clear() {
        parts.clear();
    }

    /** The needed places that are still empty. */
    public List<CarPartKind.Slot> missing() {
        List<CarPartKind.Slot> missing = new ArrayList<>();
        for (CarPartKind.Slot slot : CarPartKind.Slot.values()) {
            if (slot.needed && count(slot) < capacity(slot)) {
                missing.add(slot);
            }
        }
        return missing;
    }

    /** How many items a place takes on this body: bikes have two wheels. */
    public int capacity(CarPartKind.Slot slot) {
        return slot == CarPartKind.Slot.WHEEL ? body().wheels : slot.count;
    }

    public int count(CarPartKind.Slot slot) {
        return (int) parts.stream().filter(part -> part.slot == slot).count();
    }

    public @Nullable CarPartKind find(CarPartKind.Slot slot) {
        return parts.stream().filter(part -> part.slot == slot).findFirst().orElse(null);
    }

    private int value(CarPartKind.Slot slot, int otherwise) {
        CarPartKind part = find(slot);
        return part == null ? otherwise : part.value;
    }

    private CarBody body() {
        return CarBody.values()[value(CarPartKind.Slot.FRAME, 0)];
    }

    /** The car these parts make; places not filled yet take the basic choice. */
    public CarBuild build() {
        return new CarBuild(body(), value(CarPartKind.Slot.WHEEL, 0), value(CarPartKind.Slot.ENGINE, 1),
                value(CarPartKind.Slot.TURBO, 0), value(CarPartKind.Slot.SPOILER, 0),
                value(CarPartKind.Slot.PANELS, 0), value(CarPartKind.Slot.STORAGE, 0),
                value(CarPartKind.Slot.GEARBOX, 1), value(CarPartKind.Slot.TANK, 0) + 1);
    }

    /** Which of the model's part groups to draw on the holder. */
    public int groups() {
        int mask = 0;
        for (CarPartKind.Slot slot : CarPartKind.Slot.values()) {
            int count = count(slot);
            if (count == 0) {
                continue;
            }
            mask |= switch (slot) {
                case FRAME -> 1 << CarShape.FRAME;
                case ENGINE -> 1 << CarShape.ENGINE;
                case GEARBOX -> 1 << CarShape.GEARBOX;
                case TANK -> 1 << CarShape.TANK;
                case SEATS -> 1 << CarShape.SEATS;
                case PANELS -> 1 << CarShape.PANELS;
                case GLASS -> 1 << CarShape.GLASS;
                case LIGHTS -> 1 << CarShape.LIGHTS;
                // A third axle comes with the full set of wheels.
                case WHEEL -> ((1 << count) - 1) << CarShape.FIRST_WHEEL
                        | (count == capacity(slot) ? CarShape.THIRD_AXLE : 0);
                case TURBO -> 1 << CarShape.TURBO;
                case SPOILER -> 1 << CarShape.SPOILER;
                case STORAGE -> 1 << CarShape.STORAGE;
            };
        }
        return mask;
    }
}
