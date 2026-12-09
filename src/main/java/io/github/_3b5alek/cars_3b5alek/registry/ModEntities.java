package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.craft.BoatEntity;
import io.github._3b5alek.cars_3b5alek.craft.BoatType;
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

    /** One entity type per boat; they differ only in their numbers. */
    public static final Map<BoatType, DeferredHolder<EntityType<?>, EntityType<BoatEntity>>> BOATS =
            new EnumMap<>(BoatType.class);

    static {
        for (BoatType boat : BoatType.values()) {
            BOATS.put(boat, ENTITIES.registerEntityType(boat.id, BoatEntity::new, MobCategory.MISC, builder -> builder
                    // Only the middle; the rest of the hull is the boat's own boxes.
                    .sized((float) (boat.side() * 1.4), (float) boat.rowHeight(boat.rows() - 1))
                    .noLootTable()
                    .clientTrackingRange(10)
                    .updateInterval(1)));
        }
    }

    private ModEntities() {
    }
}
