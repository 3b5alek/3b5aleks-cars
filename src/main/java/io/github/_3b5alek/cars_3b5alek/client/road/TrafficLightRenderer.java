package io.github._3b5alek.cars_3b5alek.client.road;

import io.github._3b5alek.cars_3b5alek.road.ColumnBlock;
import io.github._3b5alek.cars_3b5alek.road.TrafficLightBlockEntity;
import io.github._3b5alek.cars_3b5alek.road.TrafficPlan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The seconds to the next change, on both sides of the small box beside the lamps over the lane. */
public class TrafficLightRenderer implements BlockEntityRenderer<TrafficLightBlockEntity, TrafficLightRenderer.State> {
    /** The box's middle, as in tools/make-street-blocks.py: along the arm from the pole's middle, up, and half its width. */
    private static final float ALONG = (67.5F - 8) / 16.0F;
    private static final float UP = 82 / 16.0F;
    private static final float FACE = 1.55F / 16;
    /** One font pixel, in blocks. The figures are drawn taller than wide. */
    private static final float PIXEL = 1.05F / 16;
    private static final float TALL = 1.6F;
    private static final int FULL_BRIGHT = 0xF000F0;

    public static class State extends BlockEntityRenderState {
        public float yRot;
        public int seconds;
        public int argb;
    }

    public TrafficLightRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TrafficLightBlockEntity light, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(light, state, breakProgress);
        state.yRot = light.getBlockState().getValue(ColumnBlock.FACING).toYRot();
        state.seconds = seconds(light);
        if (state.seconds > 0) {
            state.argb = switch (light.plan().colour(light.road(), light.getLevel().getGameTime())) {
                case GREEN -> 0xFF3CE65A;
                case YELLOW -> 0xFFFFC828;
                default -> 0xFFFF3C32;
            };
        }
    }

    /** What the box shows, or 0 when it is dark: only lights that change by themselves can tell when they will. */
    public static int seconds(TrafficLightBlockEntity light) {
        if (light.held() || light.getLevel() == null || light.plan().mode() != TrafficPlan.Mode.AUTOMATIC) {
            return 0;
        }
        return Math.min(99, (light.plan().untilChange(light.road(), light.getLevel().getGameTime()) + 19) / 20);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.seconds <= 0) {
            return;
        }
        String figures = String.valueOf(state.seconds);
        Font font = Minecraft.getInstance().font;
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 0, 0.5F);
            // Along the arm, then turned to look up or down the road.
            poseStack.rotateDegrees(Axis.YP, -state.yRot);
            poseStack.translate(side * FACE, UP, ALONG);
            poseStack.rotateDegrees(Axis.YP, side * 90);
            poseStack.scale(PIXEL, -PIXEL * TALL, PIXEL);
            // The font leaves an empty column after each figure, and is seven pixels high.
            collector.submitText(poseStack, -(font.width(figures) - 1) / 2.0F, -3.5F,
                    Component.literal(figures).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, FULL_BRIGHT,
                    state.argb, 0, 0);
            poseStack.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(TrafficLightBlockEntity light) {
        return new AABB(light.getBlockPos()).inflate(5, 0, 5).expandTowards(0, 6, 0);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
