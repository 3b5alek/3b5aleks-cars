package io.github._3b5alek.cars_3b5alek.registry;

import com.mojang.serialization.MapCodec;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.world.HighwayFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Kinds of world generation this mod adds. Where and when they run is set in data/.../worldgen. */
public final class ModWorldGen {
    public static final DeferredRegister<MapCodec<? extends Feature>> FEATURE_TYPES =
            DeferredRegister.create(Registries.FEATURE_TYPE, CarsMod.MODID);

    static {
        FEATURE_TYPES.register("highway", () -> HighwayFeature.CODEC);
    }

    private ModWorldGen() {
    }
}
