package io.github._3b5alek.cars_3b5alek.client;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import java.util.List;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/** After the game has loaded its models, wraps those of the curved road blocks so they draw their slices. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class CurveRoadModels {
    private CurveRoadModels() {
    }

    @SubscribeEvent
    static void onModelsBaked(ModelEvent.ModifyBakingResult event) {
        Material.Baked[] textures = new Material.Baked[RoadCurve.CURB + 1];
        String[] names = new String[textures.length];
        names[RoadCurve.ASPHALT] = "asphalt";
        names[RoadCurve.SIDEWALK] = "sidewalk";
        names[RoadCurve.YELLOW] = "road_paint_yellow";
        names[RoadCurve.WHITE] = "road_paint_white";
        names[RoadCurve.CURB] = "curb";
        for (int kind = 0; kind < textures.length; kind++) {
            Identifier texture = Identifier.fromNamespaceAndPath(CarsMod.MODID, "block/" + names[kind]);
            textures[kind] = event.getMaterialBaker().get(new Material(texture), () -> "curved road");
        }
        for (Block block : List.of(ModBlocks.ASPHALT_CURVE.get(), ModBlocks.SIDEWALK_CURVE.get())) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                BlockStateModel base = event.getBakingResult().blockStateModels().get(state);
                if (base != null) {
                    event.getBakingResult().blockStateModels().put(state, new CurveRoadModel(base, textures));
                }
            }
        }
    }
}
