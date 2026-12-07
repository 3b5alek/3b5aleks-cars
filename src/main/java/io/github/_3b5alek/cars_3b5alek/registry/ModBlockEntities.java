package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.road.RoadCurveBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Block entities: extra data saved with one particular placed block. */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CarsMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RoadCurveBlockEntity>> ROAD_CURVE =
            BLOCK_ENTITIES.register("road_curve", () -> new BlockEntityType<>(RoadCurveBlockEntity::new,
                    ModBlocks.ASPHALT_CURVE.get(), ModBlocks.SIDEWALK_CURVE.get()));

    private ModBlockEntities() {
    }
}
