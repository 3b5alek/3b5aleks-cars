package io.github._3b5alek.cars_3b5alek.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.road.RoadBuilder;
import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadRaster;
import io.github._3b5alek.cars_3b5alek.road.RoadSelection;
import io.github._3b5alek.cars_3b5alek.road.RoadToolItem;
import io.github._3b5alek.cars_3b5alek.road.StrokePath;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * The see-through shadow of the planned road. Before the second click it runs to the block being looked at;
 * afterwards it stays on the chosen end. Blue can be built, red cannot.
 */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class RoadPreview {
    private static final float LIFT = 0.06F;

    private static String cachedKey = "";
    private static List<Map.Entry<StrokePath.Cell, RoadRaster.Result>> cached = List.of();
    private static boolean cachedBuildable;

    private RoadPreview() {
    }

    @SubscribeEvent
    static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        ItemStack tool = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(tool.getItem() instanceof RoadToolItem)) {
            return;
        }
        RoadSelection selection = tool.get(ModDataComponents.ROAD_SELECTION.get());
        if (selection == null || selection.start().dimension() != minecraft.level.dimension()) {
            return;
        }
        RoadToolItem.Anchor start = new RoadToolItem.Anchor(selection.start().pos(), selection.startDirection());
        RoadToolItem.Anchor end;
        if (selection.end().isPresent()) {
            end = new RoadToolItem.Anchor(selection.end().get().pos(), selection.endDirection());
        } else if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            end = RoadToolItem.anchor(minecraft.level, hit.getBlockPos(), player.getYRot());
        } else {
            return;
        }
        String columns = RoadToolItem.settings(tool).columns();
        String key = Objects.toString(start) + end + columns;
        if (!key.equals(cachedKey)) {
            cachedKey = key;
            RoadCurve curve = RoadToolItem.curve(start, end, columns);
            cachedBuildable = curve.problem() == RoadCurve.Problem.NONE;
            // Planned against the roads already there, exactly as building would.
            try {
                cached = RoadBuilder.plan(minecraft.level, curve, curve.cells(), columns).entrySet().stream()
                        .filter(tile -> tile.getValue().added())
                        .toList();
            } catch (RuntimeException error) {
                // Drawing a preview must never take the game down. Logged once for this road.
                CarsMod.LOGGER.error("Could not preview the road {} to {}", start, end, error);
                cached = List.of();
            }
        }
        List<Map.Entry<StrokePath.Cell, RoadRaster.Result>> tiles = cached;
        if (tiles.isEmpty()) {
            return;
        }
        boolean buildable = cachedBuildable;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.debugQuads(),
                (pose, consumer) -> {
                    for (Map.Entry<StrokePath.Cell, RoadRaster.Result> tile : tiles) {
                        tile(pose, consumer, camera, tile.getKey(), tile.getValue().column(), buildable);
                    }
                });
    }

    /** One block of the planned road as a flat see-through square, drawn from both sides. */
    private static void tile(PoseStack.Pose pose, VertexConsumer consumer, Vec3 camera, StrokePath.Cell at,
            RoadRaster.Column column, boolean buildable) {
        int colour;
        if (!buildable) {
            colour = 0x70EB463C;
        } else if (column.line() != null) {
            colour = column.line().letter() == 'y' || column.line().letter() == 'Y' ? 0xA0FFD23C : 0xA0FFFFFF;
        } else {
            colour = column.kind() == RoadRaster.Kind.SIDEWALK ? 0x80C8C8C8 : 0x605AB4FF;
        }
        float y = (float) (column.quarters() / 4.0 - camera.y) + LIFT;
        float x = (float) (at.x() - camera.x) + 0.04F;
        float z = (float) (at.z() - camera.z) + 0.04F;
        float[][] corners = {{x, z}, {x, z + 0.92F}, {x + 0.92F, z + 0.92F}, {x + 0.92F, z}};
        for (int i = 0; i < 8; i++) {
            float[] corner = corners[i < 4 ? i : 7 - i];
            consumer.addVertex(pose, corner[0], y, corner[1]).setColor(
                    colour >> 16 & 0xFF, colour >> 8 & 0xFF, colour & 0xFF, colour >>> 24);
        }
    }
}
