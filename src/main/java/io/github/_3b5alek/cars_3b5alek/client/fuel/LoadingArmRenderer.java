package io.github._3b5alek.cars_3b5alek.client.fuel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarModels;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarRenderer;
import io.github._3b5alek.cars_3b5alek.fuel.LoadingArmBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.MachineBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The loading arm above its block: the post, the arm out over the trailer and the hose (car_models/loading_arm.json). */
public class LoadingArmRenderer implements BlockEntityRenderer<LoadingArmBlockEntity, LoadingArmRenderer.State> {
    public static class State extends BlockEntityRenderState {
        public float yRot;
    }

    public LoadingArmRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LoadingArmBlockEntity arm, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(arm, state, breakProgress);
        float front = arm.getBlockState().getValue(MachineBlock.FACING).toYRot();
        state.yRot = arm.getLevel() == null ? front : LoadingArmBlockEntity.aim(arm.getLevel(), arm.getBlockPos(), front);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        CarRenderer.submit(CarModels.garage("loading_arm", "body"), 8, 0, 8, state.lightCoords, poseStack, collector);
        poseStack.popPose();
    }

    /** The arm reaches well out of the block and up. */
    @Override
    public AABB getRenderBoundingBox(LoadingArmBlockEntity arm) {
        return new AABB(arm.getBlockPos()).inflate(3.0, 0, 3.0).expandTowards(0, 4, 0);
    }
}
