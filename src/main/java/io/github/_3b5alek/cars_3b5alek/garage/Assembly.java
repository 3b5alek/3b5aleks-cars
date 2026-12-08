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
        NONE, FRAME_FIRST, ALREADY_IN, WHEELS_DIFFER, TOO_BIG
    }

    private final List<CarPartKind> parts = new ArrayList<>();

    public List<CarPartKind> parts() {
        return List.copyOf(parts);
    }

    public boolean isEmpty() {
        return parts.isEmpty();
    }

    public Problem check(CarPartKind part) {
        if (parts.isEmpty()) {
            return part.slot == CarPartKind.Slot.FRAME ? Problem.NONE : Problem.FRAME_FIRST;
        }
        if (count(part.slot) >= part.slot.count) {
            return Problem.ALREADY_IN;
        }
        if (part.slot == CarPartKind.Slot.WHEEL) {
            CarPartKind first = find(CarPartKind.Slot.WHEEL);
            if (first != null && first != part) {
                return Problem.WHEELS_DIFFER;
            }
        }
        if (part.slot == CarPartKind.Slot.STORAGE && part.value > body().maxStorage) {
            return Problem.TOO_BIG;
        }
        return Problem.NONE;
    }

    public boolean add(CarPartKind part) {
        if (check(part) != Problem.NONE) {
            return false;
        }
        parts.add(part);
        return true;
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
            if (slot.needed && count(slot) < slot.count) {
                missing.add(slot);
            }
        }
        return missing;
    }

    public int count(CarPartKind.Slot slot) {
        return (int) parts.stream().filter(part -> part.slot == slot).count();
    }

    private @Nullable CarPartKind find(CarPartKind.Slot slot) {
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
                value(CarPartKind.Slot.GEARBOX, 1));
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
                case WHEEL -> ((1 << count) - 1) << CarShape.FIRST_WHEEL;
                case TURBO -> 1 << CarShape.TURBO;
                case SPOILER -> 1 << CarShape.SPOILER;
                case STORAGE -> 1 << CarShape.STORAGE;
            };
        }
        return mask;
    }
}
