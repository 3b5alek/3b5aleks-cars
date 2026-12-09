package io.github._3b5alek.cars_3b5alek.craft;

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

/** Reads the boat part numbers whenever the server loads its data packs, including on /reload. */
@EventBusSubscriber(modid = CarsMod.MODID)
public final class BoatStatsLoader extends SimpleJsonResourceReloadListener<BoatStats> {
    private static final Identifier FILE = Identifier.fromNamespaceAndPath(CarsMod.MODID, "default");

    private static volatile BoatStats current = BoatStats.PLAIN;

    private BoatStatsLoader() {
        super(BoatStats.CODEC, FileToIdConverter.json("boat_stats"));
    }

    public static BoatStats current() {
        return current;
    }

    @SubscribeEvent
    static void addListener(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(CarsMod.MODID, "boat_stats"), new BoatStatsLoader());
    }

    @Override
    protected void apply(Map<Identifier, BoatStats> files, ResourceManager manager, ProfilerFiller profiler) {
        BoatStats loaded = files.get(FILE);
        if (loaded == null) {
            CarsMod.LOGGER.error("No usable boat_stats/default.json; boat parts make no difference");
        }
        current = loaded == null ? BoatStats.PLAIN : loaded;
    }
}
