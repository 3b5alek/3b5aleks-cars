package io.github._3b5alek.cars_3b5alek.fluid;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Offers each machine's fluid handler on the faces that are really ports; pipes connect to exactly those. */
@EventBusSubscriber(modid = CarsMod.MODID)
public final class FluidCapabilities {
    private FluidCapabilities() {
    }

    @SubscribeEvent
    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.FLUID_PUMP.get(),
                (pump, side) -> pump.handler(side));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.FUEL_REFINERY.get(),
                (refinery, side) -> refinery.handler(side));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.STORAGE_TANK.get(),
                (tank, side) -> tank.handler(side));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.FUEL_STATION.get(),
                (station, side) -> station.handler(side));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.LOADING_ARM.get(),
                (arm, side) -> arm.handler(side));
    }
}
