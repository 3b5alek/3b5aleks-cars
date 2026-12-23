package io.github._3b5alek.cars_3b5alek.money;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every fuel station pump anyone has been near, built by a player or by the world, and how much fuel its tanks
 * had room for then. Pumps enter themselves; the job board sends fuel to them.
 */
public class FuelStops extends SavedData {
    /** Pumps this close together, in blocks, are one station. */
    public static final int SAME_STATION = 32;
    /** Smaller changes in room than this, in millibuckets, are not worth saving. */
    private static final int WORTH_NOTING = 2000;

    public record Stop(BlockPos pump, int room) {
        static final Codec<Stop> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pump").forGetter(Stop::pump),
                Codec.INT.fieldOf("room").forGetter(Stop::room)).apply(i, Stop::new));
    }

    private static final Codec<FuelStops> CODEC = Stop.CODEC.listOf().fieldOf("stops")
            .xmap(FuelStops::new, FuelStops::all).codec();
    private static final SavedDataType<FuelStops> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CarsMod.MODID, "fuel_stops"), () -> new FuelStops(List.of()), CODEC);

    private final Map<BlockPos, Integer> stops = new HashMap<>();

    private FuelStops(List<Stop> saved) {
        saved.forEach(stop -> this.stops.put(stop.pump, stop.room));
    }

    public static FuelStops get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    private List<Stop> all() {
        List<Stop> all = new ArrayList<>();
        this.stops.forEach((pump, room) -> all.add(new Stop(pump, room)));
        // In a fixed order, so the same day offers the same job.
        all.sort(java.util.Comparator.comparing(Stop::pump));
        return all;
    }

    /** A pump says it is there. */
    public void seen(BlockPos pump, int room) {
        Integer before = this.stops.get(pump);
        if (before == null || Math.abs(before - room) >= WORTH_NOTING) {
            this.stops.put(pump.immutable(), room);
            setDirty();
        }
    }

    public void gone(BlockPos pump) {
        if (this.stops.remove(pump) != null) {
            setDirty();
        }
    }

    /** One pump of each station between these distances (over the ground) that has at least this much room. */
    List<Stop> between(BlockPos from, int nearest, int furthest, int room) {
        List<Stop> found = new ArrayList<>();
        for (Stop stop : all()) {
            double distance = distance(from, stop.pump);
            if (stop.room >= room && distance >= nearest && distance <= furthest
                    && found.stream().allMatch(other -> distance(other.pump, stop.pump) > SAME_STATION)) {
                found.add(stop);
            }
        }
        return found;
    }

    /** Over the ground: height does not count. */
    static double distance(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }
}
