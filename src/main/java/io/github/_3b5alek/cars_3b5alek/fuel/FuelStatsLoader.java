package io.github._3b5alek.cars_3b5alek.fuel;

import java.util.Map;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/** Reads the fuel numbers whenever the server loads its data packs. */
@EventBusSubscriber(modid = CarsMod.MODID)
public final class FuelStatsLoader extends SimpleJsonResourceReloadListener<FuelStats> {
    private static final Identifier FILE = Identifier.fromNamespaceAndPath(CarsMod.MODID, "default");

    private static volatile FuelStats current = FuelStats.PLAIN;

    private FuelStatsLoader() {
        super(FuelStats.CODEC, FileToIdConverter.json("car_fuel"));
    }

    public static FuelStats current() {
        return current;
    }

    @SubscribeEvent
    static void addListener(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_fuel"), new FuelStatsLoader());
    }

    @Override
    protected void apply(Map<Identifier, FuelStats> files, ResourceManager manager, ProfilerFiller profiler) {
        FuelStats loaded = files.get(FILE);
        if (loaded == null) {
            CarsMod.LOGGER.error("No usable car_fuel/default.json; using built-in fuel numbers");
        }
        current = loaded == null ? FuelStats.PLAIN : loaded;
    }
}
