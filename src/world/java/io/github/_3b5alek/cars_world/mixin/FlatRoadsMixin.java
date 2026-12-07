package io.github._3b5alek.cars_world.mixin;

import io.github._3b5alek.cars_world.Highways;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives highways to flat worlds that have decorations switched off, such as Classic Flat.
 *
 * Vanilla then drops every feature, ours included, and offers no event to change that. So this
 * adds the highway back to the finished list. Flat worlds with water or nothing on top are left
 * alone, since a road there would lie on the bottom of the water.
 */
@Mixin(FlatLevelGeneratorSettings.class)
public abstract class FlatRoadsMixin {
    @Inject(method = "adjustGenerationSettings", at = @At("RETURN"), cancellable = true)
    private void cars_3b5alek_world$keepHighways(Holder<Biome> sourceBiome,
            CallbackInfoReturnable<BiomeGenerationSettings> result) {
        FlatLevelGeneratorSettings settings = (FlatLevelGeneratorSettings) (Object) this;
        List<BlockState> layers = settings.getLayers();
        if (!sourceBiome.equals(settings.getBiome()) || layers.isEmpty()) {
            return;
        }
        BlockState top = layers.getLast();
        if (top == null || !top.getFluidState().isEmpty()) {
            return;
        }
        // Taken from the biome itself, which is where the add-on's biome modifier put it.
        Holder<PlacedFeature> highway = sourceBiome.value().getGenerationSettings().features().stream()
                .flatMap(HolderSet::stream)
                .filter(feature -> feature.is(Highways.HIGHWAY))
                .findFirst().orElse(null);
        List<HolderSet<PlacedFeature>> steps = result.getReturnValue().features();
        if (highway == null || steps.stream().anyMatch(step -> step.contains(highway))) {
            return;
        }
        BiomeGenerationSettings.PlainBuilder with = new BiomeGenerationSettings.PlainBuilder();
        for (int step = 0; step < steps.size(); step++) {
            for (Holder<PlacedFeature> feature : steps.get(step)) {
                with.addFeature(step, feature);
            }
        }
        with.addFeature(GenerationStep.Decoration.TOP_LAYER_MODIFICATION, highway);
        result.setReturnValue(with.build());
    }
}
