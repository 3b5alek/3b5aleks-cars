package io.github._3b5alek.cars_world;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Entry point of the world generation add-on. It needs 3b5alek's Cars for the road blocks;
 * the car mod does not know this add-on exists.
 */
@Mod(CarsWorldMod.MODID)
public class CarsWorldMod {
    /** Must match world_mod_id in gradle.properties. */
    public static final String MODID = "cars_3b5alek_world";

    public CarsWorldMod(IEventBus modEventBus) {
        WorldGeneration.FEATURE_TYPES.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Highways::registerCommand);
        NeoForge.EVENT_BUS.addListener(Highways::forget);
    }
}
