package io.github._3b5alek.cars_3b5alek.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadSelection;
import io.github._3b5alek.cars_3b5alek.road.RoadToolItem;
import java.util.List;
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
    private static RoadCurve cached;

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
            end = RoadToolItem.anchor(minecraft.level, hit.getBlockPos(), player);
        } else {
            return;
        }
        String columns = RoadToolItem.settings(tool).columns();
        String key = Objects.toString(start) + end + columns;
        if (!key.equals(cachedKey)) {
            cachedKey = key;
            cached = RoadToolItem.curve(start, end, columns);
        }
        RoadCurve curve = cached;
        List<RoadCurve.Sample> samples = curve.samples();
        if (samples.isEmpty()) {
            return;
        }
        boolean buildable = curve.problem() == RoadCurve.Problem.NONE;
        int red = buildable ? 90 : 235;
        int green = buildable ? 180 : 70;
        int blue = buildable ? 255 : 60;
        double left = curve.offsetAt(0);
        double right = curve.offsetAt(columns.length());
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poses = event.getPoseStack();
        event.getSubmitNodeCollector().submitCustomGeometry(poses, RenderTypes.debugQuads(), (pose, consumer) -> {
            for (int i = 0; i + 1 < samples.size(); i++) {
                RoadCurve.Sample a = samples.get(i);
                RoadCurve.Sample b = samples.get(i + 1);
                float ya = (float) (curve.surfaceQuarters(a.s()) / 4.0 - camera.y) + LIFT;
                float yb = (float) (curve.surfaceQuarters(b.s()) / 4.0 - camera.y) + LIFT;
                // The whole surface faintly, then both edges and the middle more strongly.
                strip(pose, consumer, camera, a, b, ya, yb, left, right, red, green, blue, 70);
                strip(pose, consumer, camera, a, b, ya + 0.01F, yb + 0.01F, left, left + 0.2, red, green, blue, 220);
                strip(pose, consumer, camera, a, b, ya + 0.01F, yb + 0.01F, right - 0.2, right, red, green, blue, 220);
                strip(pose, consumer, camera, a, b, ya + 0.01F, yb + 0.01F, -0.06, 0.06, 255, 255, 255, 150);
            }
        });
    }

    /** One piece of a band running along the road, drawn from both sides. */
    private static void strip(PoseStack.Pose pose, VertexConsumer consumer, Vec3 camera, RoadCurve.Sample a,
            RoadCurve.Sample b, float ya, float yb, double from, double to, int red, int green, int blue, int alpha) {
        float[][] corners = {
                corner(camera, a, ya, from), corner(camera, a, ya, to),
                corner(camera, b, yb, to), corner(camera, b, yb, from)};
        for (int i = 0; i < 4; i++) {
            consumer.addVertex(pose, corners[i][0], corners[i][1], corners[i][2]).setColor(red, green, blue, alpha);
        }
        for (int i = 3; i >= 0; i--) {
            consumer.addVertex(pose, corners[i][0], corners[i][1], corners[i][2]).setColor(red, green, blue, alpha);
        }
    }

    private static float[] corner(Vec3 camera, RoadCurve.Sample sample, float y, double offset) {
        return new float[] {
                (float) (sample.x() - sample.dirZ() * offset - camera.x), y,
                (float) (sample.z() + sample.dirX() * offset - camera.z)};
    }
}
