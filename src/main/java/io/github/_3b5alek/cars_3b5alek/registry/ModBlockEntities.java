package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStationBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.FuelMachineBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.FuelTankBlockEntity;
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
                    () -> new BlockEntityType<>(GarageBlockEntity::new, ModBlocks.GARAGE_BENCH.get(),
                            ModBlocks.LARGE_GARAGE_BENCH.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelMachineBlockEntity>> FUEL_MACHINE =
            BLOCK_ENTITIES.register("fuel_machine",
                    () -> new BlockEntityType<>(FuelMachineBlockEntity::new, ModBlocks.FUEL_MACHINE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelTankBlockEntity>> FUEL_TANK =
            BLOCK_ENTITIES.register("fuel_storage",
                    () -> new BlockEntityType<>(FuelTankBlockEntity::new, ModBlocks.FUEL_TANK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelStationBlockEntity>> FUEL_STATION =
            BLOCK_ENTITIES.register("fuel_station",
                    () -> new BlockEntityType<>(FuelStationBlockEntity::new, ModBlocks.FUEL_STATION.get()));

    private ModBlockEntities() {
    }
}
