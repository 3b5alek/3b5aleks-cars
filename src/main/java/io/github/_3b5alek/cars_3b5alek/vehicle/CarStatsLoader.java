package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/** Reads the part numbers whenever the server loads its data packs, including on /reload. */
@EventBusSubscriber(modid = CarsMod.MODID)
public final class CarStatsLoader extends SimpleJsonResourceReloadListener<CarStats> {
    private static final Identifier FILE = Identifier.fromNamespaceAndPath(CarsMod.MODID, "default");

    private static volatile CarStats current = CarStats.PLAIN;

    private CarStatsLoader() {
        super(CarStats.CODEC, FileToIdConverter.json("car_stats"));
    }

    public static CarStats current() {
        return current;
    }

    @SubscribeEvent
    static void addListener(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_stats"), new CarStatsLoader());
    }

    @Override
    protected void apply(Map<Identifier, CarStats> files, ResourceManager manager, ProfilerFiller profiler) {
        CarStats loaded = files.get(FILE);
        if (loaded == null) {
            CarsMod.LOGGER.error("No usable car_stats/default.json; all car parts drive the same");
        }
        current = loaded == null ? CarStats.PLAIN : loaded;
    }
}
