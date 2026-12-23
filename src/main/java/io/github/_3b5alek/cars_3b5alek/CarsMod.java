package io.github._3b5alek.cars_3b5alek;

import com.mojang.logging.LogUtils;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModCreativeTabs;
import io.github._3b5alek.cars_3b5alek.registry.ModSounds;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Entry point of the mod. NeoForge creates this class once while the game loads. */
@Mod(CarsMod.MODID)
public class CarsMod {
    /** Must match mod_id in gradle.properties. */
    public static final String MODID = "cars_3b5alek";

    public static final Logger LOGGER = LogUtils.getLogger();

    public CarsMod(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("3b5alek's Cars is loading");
        ModDataComponents.COMPONENTS.register(modEventBus);
        ModFluids.TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
    }
}
