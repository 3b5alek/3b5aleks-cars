package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** The fuel system's client side: the refinery screen, and oil and fuel drawn as tinted water. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class FuelClient {
    private FuelClient() {
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.FUEL_REFINERY.get(), FuelRefineryScreen::new);
        event.register(ModMenus.FLUID_PUMP.get(), FluidPumpScreen::new);
        event.register(ModMenus.FUEL_STATION.get(), FuelStationScreen::new);
    }

    @SubscribeEvent
    static void registerFluids(RegisterFluidModelsEvent event) {
        // Oil has its own thick, nearly black texture with a dull sheen; fuel is see-through amber.
        event.register(new FluidModel.Unbaked(
                new Material(Identifier.fromNamespaceAndPath("cars_3b5alek", "block/oil_still")),
                new Material(Identifier.fromNamespaceAndPath("cars_3b5alek", "block/oil_flow")),
                new Material(Identifier.withDefaultNamespace("block/water_overlay")), state -> 0xFFFFFFFF),
                ModFluids.OIL.get(), ModFluids.OIL_FLOWING.get());
        event.register(tinted(0xFFE8BE28), ModFluids.FUEL.get(), ModFluids.FUEL_FLOWING.get());
    }

    private static FluidModel.Unbaked tinted(int colour) {
        Material still = new Material(Identifier.withDefaultNamespace("block/water_still"));
        Material flowing = new Material(Identifier.withDefaultNamespace("block/water_flow"));
        Material overlay = new Material(Identifier.withDefaultNamespace("block/water_overlay"));
        return new FluidModel.Unbaked(still, flowing, overlay, state -> colour);
    }
}
