package io.github._3b5alek.cars_3b5alek.client.gate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarModels;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarRenderer;
import io.github._3b5alek.cars_3b5alek.gate.BarrierBlock;
import io.github._3b5alek.cars_3b5alek.gate.BarrierBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The red and white arm of a barrier (car_models/barrier_arm.json), swinging up from its box. */
public class BarrierRenderer implements BlockEntityRenderer<BarrierBlockEntity, BarrierRenderer.State> {
    /** The height of the pin the arm turns on, in sixteenths. */
    private static final float PIN = 14.5F;
    private static final float UP = 88;
    /** Where the block's middle is along the drawing. */
    private static final float MIDDLE = 108;

    public static class State extends BlockEntityRenderState {
        public float yRot;
        public float angle;
    }

    public BarrierRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BarrierBlockEntity barrier, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(barrier, state, breakProgress);
        state.yRot = barrier.getBlockState().getValue(BarrierBlock.FACING).toYRot();
        float raised = barrier.raised(partialTicks);
        // Starts and stops softly.
        state.angle = raised * raised * (3 - 2 * raised) * UP;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5, PIN / 16, 0.5);
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        poseStack.rotateDegrees(Axis.XP, -state.angle);
        CarRenderer.submit(CarModels.garage("barrier_arm", "body"), 8, -PIN, MIDDLE, state.lightCoords, poseStack, collector);
        poseStack.popPose();
    }

    /** The arm reaches six blocks, over the road or up. */
    @Override
    public AABB getRenderBoundingBox(BarrierBlockEntity barrier) {
        return new AABB(barrier.getBlockPos()).inflate(6.5, 0, 6.5).expandTowards(0, 6.5, 0);
    }
}
