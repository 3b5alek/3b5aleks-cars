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
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The fuel system's client side: the refinery screen, and oil and fuel drawn as tinted water. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class FuelClient {
    private FuelClient() {
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.FUEL_REFINERY.get(), FuelRefineryScreen::new);
        event.register(ModMenus.FLUID_PUMP.get(), FluidPumpScreen::new);
        event.register(ModMenus.STORAGE_TANK.get(), StorageTankScreen::new);
        event.register(ModMenus.FUEL_STATION.get(), FuelStationScreen::new);
        event.register(ModMenus.LOADING_ARM.get(), LoadingArmScreen::new);
        event.register(ModMenus.TANK_TRAILER.get(), TankTrailerScreen::new);
    }

    @SubscribeEvent
    static void registerRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities.LOADING_ARM.get(),
                LoadingArmRenderer::new);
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

    /**
     * With your head in oil you see almost nothing: thick black fog a block and a half deep. Fuel is clearer,
     * an amber haze. Without these the game used water's long blue fog.
     */
    @SubscribeEvent
    static void registerFog(RegisterClientExtensionsEvent event) {
        event.registerFluidType(fog(0.03F, 0.025F, 0.035F, 1.5F), ModFluids.OIL_TYPE.get());
        event.registerFluidType(fog(0.55F, 0.40F, 0.08F, 6.0F), ModFluids.FUEL_TYPE.get());
    }

    private static IClientFluidTypeExtensions fog(float r, float g, float b, float distance) {
        return new IClientFluidTypeExtensions() {
            @Override
            public void modifyFogColor(net.minecraft.client.Camera camera, float partialTick,
                    net.minecraft.client.multiplayer.ClientLevel level, int renderDistance, float darkenWorldAmount,
                    org.joml.Vector4f colour) {
                colour.set(r, g, b, 1.0F);
            }

            @Override
            public void modifyFogRender(net.minecraft.client.Camera camera,
                    net.minecraft.client.renderer.fog.environment.@org.jspecify.annotations.Nullable FogEnvironment environment,
                    float renderDistance, float partialTick, net.minecraft.client.renderer.fog.FogData data) {
                data.environmentalStart = 0.0F;
                data.environmentalEnd = distance;
                data.renderDistanceStart = 0.0F;
                data.renderDistanceEnd = distance;
                data.skyEnd = distance;
                data.cloudEnd = distance;
            }
        };
    }

    private static FluidModel.Unbaked tinted(int colour) {
        Material still = new Material(Identifier.withDefaultNamespace("block/water_still"));
        Material flowing = new Material(Identifier.withDefaultNamespace("block/water_flow"));
        Material overlay = new Material(Identifier.withDefaultNamespace("block/water_overlay"));
        return new FluidModel.Unbaked(still, flowing, overlay, state -> colour);
    }
}
