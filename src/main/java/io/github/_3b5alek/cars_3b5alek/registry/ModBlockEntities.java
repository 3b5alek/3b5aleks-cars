package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.road.RoadSignBlockEntity;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStationBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.FluidPumpBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.StorageTankBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.FuelRefineryBlockEntity;
import io.github._3b5alek.cars_3b5alek.garage.GarageBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Block entities: the extra memory some blocks need, beyond their block state. */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CarsMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GarageBlockEntity>> GARAGE =
            BLOCK_ENTITIES.register("garage_bench",
                    () -> new BlockEntityType<>(GarageBlockEntity::new, ModBlocks.GARAGE_BENCH.get()));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<io.github._3b5alek.cars_3b5alek.garage.PaintShopBlockEntity>> PAINT_SHOP =
            BLOCK_ENTITIES.register("paint_shop", () -> new BlockEntityType<>(
                    io.github._3b5alek.cars_3b5alek.garage.PaintShopBlockEntity::new, ModBlocks.PAINT_SHOP.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidPumpBlockEntity>> FLUID_PUMP =
            BLOCK_ENTITIES.register("fluid_pump",
                    () -> new BlockEntityType<>(FluidPumpBlockEntity::new, ModBlocks.FLUID_PUMP.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelRefineryBlockEntity>> FUEL_REFINERY =
            BLOCK_ENTITIES.register("fuel_refinery",
                    () -> new BlockEntityType<>(FuelRefineryBlockEntity::new, ModBlocks.FUEL_REFINERY.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageTankBlockEntity>> STORAGE_TANK =
            BLOCK_ENTITIES.register("storage_tank",
                    () -> new BlockEntityType<>(StorageTankBlockEntity::new, ModBlocks.STORAGE_TANK.get(),
                            ModBlocks.TANK_VALVE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelStationBlockEntity>> FUEL_STATION =
            BLOCK_ENTITIES.register("fuel_station",
                    () -> new BlockEntityType<>(FuelStationBlockEntity::new, ModBlocks.FUEL_STATION.get()));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<io.github._3b5alek.cars_3b5alek.fuel.LoadingArmBlockEntity>> LOADING_ARM =
            BLOCK_ENTITIES.register("loading_arm", () -> new BlockEntityType<>(
                    io.github._3b5alek.cars_3b5alek.fuel.LoadingArmBlockEntity::new, ModBlocks.LOADING_ARM.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RoadSignBlockEntity>> ROAD_SIGN =
            BLOCK_ENTITIES.register("road_sign",
                    () -> new BlockEntityType<>(RoadSignBlockEntity::new, ModBlocks.ROAD_SIGN.get()));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<io.github._3b5alek.cars_3b5alek.road.TrafficLightBlockEntity>> TRAFFIC_LIGHT =
            BLOCK_ENTITIES.register("traffic_light", () -> new BlockEntityType<>(
                    io.github._3b5alek.cars_3b5alek.road.TrafficLightBlockEntity::new, ModBlocks.TRAFFIC_LIGHT.get()));
    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<io.github._3b5alek.cars_3b5alek.gate.BarrierBlockEntity>> BARRIER =
            BLOCK_ENTITIES.register("barrier", () -> new BlockEntityType<>(
                    io.github._3b5alek.cars_3b5alek.gate.BarrierBlockEntity::new, ModBlocks.BARRIER.get()));
    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<io.github._3b5alek.cars_3b5alek.gate.GarageDoorBlockEntity>> GARAGE_DOOR =
            BLOCK_ENTITIES.register("garage_door", () -> new BlockEntityType<>(
                    io.github._3b5alek.cars_3b5alek.gate.GarageDoorBlockEntity::new, ModBlocks.GARAGE_DOOR.get()));

    private ModBlockEntities() {
    }
}
