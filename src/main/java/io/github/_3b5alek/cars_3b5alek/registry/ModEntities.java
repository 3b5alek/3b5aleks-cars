package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.craft.BoatEntity;
import io.github._3b5alek.cars_3b5alek.craft.PlaneEntity;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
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

    public static final DeferredHolder<EntityType<?>, EntityType<BoatEntity>> SPEEDBOAT = ENTITIES.registerEntityType(
            "speedboat", BoatEntity::new, MobCategory.MISC, builder -> builder
                    .sized(2.0F, 0.9F)
                    .noLootTable()
                    .clientTrackingRange(10)
                    .updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<PlaneEntity>> PLANE = ENTITIES.registerEntityType(
            "plane", PlaneEntity::new, MobCategory.MISC, builder -> builder
                    // The fuselage; the wings and tail can pass through things.
                    .sized(1.4F, 2.0F)
                    .noLootTable()
                    .clientTrackingRange(10)
                    .updateInterval(1));

    private ModEntities() {
    }
}
