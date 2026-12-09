package io.github._3b5alek.cars_3b5alek.client.road;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import io.github._3b5alek.cars_3b5alek.road.RoadSignBlock;
import io.github._3b5alek.cars_3b5alek.road.RoadSignBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a sign's face from {@link SignLayout}: a grey back, the tinted shape, the symbol and the
 * text, each a hair in front of the last. A standing sign's face hangs on the top of its pole, in
 * the block above; a wall sign's face lies against the wall.
 */
public class RoadSignRenderer implements BlockEntityRenderer<RoadSignBlockEntity, RoadSignRenderState> {
    private static final int BACK = 0xFF8C9096;
    /** In face pixels: how far apart the layers stand, against flicker. */
    private static final float STEP = 0.12F;

    public RoadSignRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public RoadSignRenderState createRenderState() {
        return new RoadSignRenderState();
    }

    @Override
    public void extractRenderState(RoadSignBlockEntity sign, RoadSignRenderState state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(sign, state, breakProgress);
        state.design = sign.design();
        state.wall = sign.getBlockState().getValue(RoadSignBlock.PART) == RoadSignBlock.Part.WALL;
        state.yRot = RotationSegment.convertToDegrees(sign.getBlockState().getValue(RoadSignBlock.ROTATION));
        state.faceLight = state.wall || sign.getLevel() == null ? state.lightCoords
                : LightCoordsUtil.getLightCoords(sign.getLevel(), sign.getBlockPos().above());
    }

    @Override
    public void submit(RoadSignRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        SignLayout.Face face = SignLayout.of(state.design);
        float top = state.wall ? 0.5F + face.height() / 2.0F / SignLayout.UNIT : 1.0F + face.height() / (float) SignLayout.UNIT;
        // Just in front of the pole, or just off the wall.
        float plane = state.wall ? -0.5F + 0.07F : 1.2F / 16;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0, 0.5F);
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        poseStack.translate(-face.width() / 2.0F / SignLayout.UNIT, top, plane);
        float pixel = 1.0F / SignLayout.UNIT;
        poseStack.scale(pixel, -pixel, pixel);
        int light = state.faceLight;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(SignLayout.back(state.design.shape())),
                (pose, buffer) -> quad(pose, buffer, 0, 0, face.width(), face.height(), -STEP, BACK, 0, light, -1));
        float z = 0;
        for (SignLayout.Layer layer : face.layers()) {
            float depth = z;
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(layer.texture()),
                    (pose, buffer) -> quad(pose, buffer, layer.x(), layer.y(), layer.w(), layer.h(), depth, layer.argb(),
                            layer.turns(), light, 1));
            z += STEP;
        }
        Font font = Minecraft.getInstance().font;
        for (SignLayout.Line line : face.lines()) {
            poseStack.pushPose();
            poseStack.translate(line.x(), line.y(), z);
            poseStack.scale(line.scale(), line.scale(), line.scale());
            float x = line.centred() ? -font.width(line.text()) / 2.0F : 0;
            collector.submitText(poseStack, x, 0, Component.literal(line.text()).getVisualOrderText(), false,
                    Font.DisplayMode.POLYGON_OFFSET, light, line.argb(), 0, 0);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    /** One rectangle in face pixels (y down), its texture turned in quarter turns clockwise. */
    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float w, float h, float z,
            int argb, int turns, int light, int facing) {
        float[][] corners = {{x, y + h}, {x + w, y + h}, {x + w, y}, {x, y}};
        float[][] uvs = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
        for (int i = 0; i < 4; i++) {
            float[] uv = uvs[Math.floorMod(i - turns, 4)];
            buffer.addVertex(pose, corners[i][0], corners[i][1], z)
                    .setColor(argb)
                    .setUv(uv[0], uv[1])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, 0, 0, facing);
        }
    }

    /** Big boards reach well past the block. */
    @Override
    public AABB getRenderBoundingBox(RoadSignBlockEntity sign) {
        return new AABB(sign.getBlockPos()).inflate(2, 3, 2);
    }
}
