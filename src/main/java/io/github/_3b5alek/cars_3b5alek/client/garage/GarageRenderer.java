package io.github._3b5alek.cars_3b5alek.client.garage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarModels;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarRenderer;
import io.github._3b5alek.cars_3b5alek.garage.GarageBlockEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the bench, the floor beside it, and the car as far as it has been put together. */
public class GarageRenderer implements BlockEntityRenderer<GarageBlockEntity, GarageRenderState> {
    /** Where the bench block's middle is on the garage drawing's grid. */
    private static final int ORIGIN_X = 50;
    private static final int ORIGIN_Z = 20;
    /** The drawing's floor is 5 blocks long with its middle here. */
    private static final int FLOOR_MIDDLE_Z = 36;
    /** The car waits this far up, on the stands and the floor. */
    private static final int RAISED = 4;

    public GarageRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public GarageRenderState createRenderState() {
        return new GarageRenderState();
    }

    @Override
    public void extractRenderState(GarageBlockEntity garage, GarageRenderState state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(garage, state, breakProgress);
        state.yRot = garage.carYaw();
        state.build = garage.assembly().isEmpty() ? null : garage.assembly().build();
        state.groups = garage.assembly().groups();
        state.plate = garage.extras().plate();
    }

    @Override
    public void submit(GarageRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        CarRenderer.submit(CarModels.garage("base"), ORIGIN_X, 0, ORIGIN_Z, state.lightCoords, poseStack, collector);
        CarRenderer.submit(CarModels.garage("stands"), ORIGIN_X, 0, ORIGIN_Z, state.lightCoords, poseStack, collector);
        if (state.build != null) {
            // The car's own grid starts at its nose; this centres it on the floor.
            int originZ = ORIGIN_Z - FLOOR_MIDDLE_Z + state.build.body().length / 2;
            CarRenderer.submit(CarModels.partial(state.build, state.groups), ORIGIN_X, RAISED, originZ,
                    state.lightCoords, poseStack, collector);
            // The mesh is drawn around ORIGIN_X, so the plate has to move there as well.
            poseStack.pushPose();
            poseStack.translate((ORIGIN_X - CarBody.CENTRE_X) / 16.0F, 0, 0);
            CarRenderer.submitPlate(state.build, state.plate, originZ, RAISED, state.lightCoords, poseStack, collector);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    /** The floor reaches well past the bench's own block; without this it vanishes at screen edges. */
    @Override
    public AABB getRenderBoundingBox(GarageBlockEntity garage) {
        return new AABB(garage.getBlockPos()).inflate(6, 3, 6);
    }
}
