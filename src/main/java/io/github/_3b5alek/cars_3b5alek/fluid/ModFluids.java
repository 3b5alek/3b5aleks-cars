package io.github._3b5alek.cars_3b5alek.fluid;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.SoundActions;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Oil and fuel: real fluids, with pools, flow and buckets like lava and water. */
public final class ModFluids {
    public static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CarsMod.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, CarsMod.MODID);

    public static final DeferredHolder<FluidType, FluidType> OIL_TYPE = TYPES.register("oil", () -> new LiquidType(
            FluidType.Properties.create().descriptionId("block." + CarsMod.MODID + ".oil").density(1100)
                    .viscosity(2500).canSwim(true).canDrown(true).canPushEntity(true).fallDistanceModifier(0F)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY), 0.7F));
    public static final DeferredHolder<FluidType, FluidType> FUEL_TYPE = TYPES.register("fuel", () -> new LiquidType(
            FluidType.Properties.create().descriptionId("block." + CarsMod.MODID + ".fuel").density(800)
                    .viscosity(800).canSwim(true).canDrown(true).canPushEntity(true).fallDistanceModifier(0F)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY), 1.0F));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> OIL =
            FLUIDS.register("oil", () -> new BaseFlowingFluid.Source(oil()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> OIL_FLOWING =
            FLUIDS.register("flowing_oil", () -> new BaseFlowingFluid.Flowing(oil()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> FUEL =
            FLUIDS.register("fuel", () -> new BaseFlowingFluid.Source(fuel()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FUEL_FLOWING =
            FLUIDS.register("flowing_fuel", () -> new BaseFlowingFluid.Flowing(fuel()));

    private static BaseFlowingFluid.Properties oil() {
        // Thick: it spreads only a little, like a slow lava.
        return new BaseFlowingFluid.Properties(OIL_TYPE, OIL, OIL_FLOWING).bucket(ModItems.OIL_BUCKET)
                .block(ModBlocks.OIL).slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(20);
    }

    private static BaseFlowingFluid.Properties fuel() {
        return new BaseFlowingFluid.Properties(FUEL_TYPE, FUEL, FUEL_FLOWING).bucket(ModItems.FUEL_BUCKET)
                .block(ModBlocks.FUEL).slopeFindDistance(3).levelDecreasePerBlock(1).tickRate(10);
    }

    private ModFluids() {
    }
}
