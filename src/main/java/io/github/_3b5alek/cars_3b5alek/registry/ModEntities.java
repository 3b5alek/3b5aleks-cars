package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CarsMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<CarEntity>> CAR = ENTITIES.registerEntityType(
            "car", CarEntity::new, MobCategory.MISC, builder -> builder
                    // Only the middle of the car; CarPart boxes cover the rest.
                    .sized(1.4F, 1.0F)
                    .passengerAttachments(0.55F)
                    .noLootTable()
                    .clientTrackingRange(10)
                    .updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerEntity>>
            TANK_TRAILER = ENTITIES.registerEntityType("tank_trailer",
                    io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerEntity::new, MobCategory.MISC, builder -> builder
                    // Only the middle; TrailerPart boxes cover the rest.
                    .sized(1.4F, 1.0F)
                    .noLootTable()
                    .clientTrackingRange(10)
                    .updateInterval(1));

    private ModEntities() {
    }
}
