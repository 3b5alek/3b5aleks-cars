package io.github._3b5alek.cars_world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Kinds of world generation this add-on adds. Where and when they run is set in data/.../worldgen. */
final class WorldGeneration {
    static final DeferredRegister<MapCodec<? extends Feature>> FEATURE_TYPES =
            DeferredRegister.create(Registries.FEATURE_TYPE, CarsWorldMod.MODID);

    static {
        FEATURE_TYPES.register("highway", () -> HighwayFeature.CODEC);
    }

    private WorldGeneration() {
    }
}
