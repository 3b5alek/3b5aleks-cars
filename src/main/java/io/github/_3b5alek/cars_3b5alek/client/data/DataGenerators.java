package io.github._3b5alek.cars_3b5alek.client.data;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Runs only during "gradlew runData". Client-only, so a dedicated server never loads it. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class DataGenerators {
    @SubscribeEvent
    static void gatherData(GatherDataEvent.Client event) {
        event.createProvider(output -> new ModModelProvider(output));
        event.createProvider(output -> new ModLanguageProvider(output));
    }

    private DataGenerators() {
    }
}
