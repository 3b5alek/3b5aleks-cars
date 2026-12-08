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
    /**
     * One garage drawing's grid: where the bench block's middle is on it, and where the middle of
     * the floor is. The large drawing is written by tools/export-vehicles.py with these numbers.
     */
    private record Floor(String model, int originX, int originZ, int middleX, int middleZ) {
    }

    private static final Floor SMALL = new Floor("garage", 50, 20, 18, 36);
    private static final Floor LARGE = new Floor("garage_large", 88, 56, 40, 72);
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
        state.large = garage.large();
    }

    @Override
    public void submit(GarageRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        Floor floor = state.large ? LARGE : SMALL;
        CarRenderer.submit(CarModels.garage(floor.model(), "base"), floor.originX(), 0, floor.originZ(),
                state.lightCoords, poseStack, collector);
        CarRenderer.submit(CarModels.garage(floor.model(), "stands"), floor.originX(), 0, floor.originZ(),
                state.lightCoords, poseStack, collector);
        if (state.build != null) {
            // The car's own grid starts at its nose; this centres it on the floor.
            int originZ = floor.originZ() - floor.middleZ() + state.build.body().length / 2;
            // Puts the car's middle line over the floor's.
            CarRenderer.submit(CarModels.partial(state.build, state.groups),
                    floor.originX() - floor.middleX() + state.build.body().centreX, RAISED, originZ,
                    state.lightCoords, poseStack, collector);
            // The mesh is drawn around ORIGIN_X, so the plate has to move there as well.
            poseStack.pushPose();
            poseStack.translate((floor.originX() - floor.middleX()) / 16.0F, 0, 0);
            CarRenderer.submitPlate(state.build, state.plate, originZ, RAISED, state.lightCoords, poseStack, collector);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    /** The floor reaches well past the bench's own block; without this it vanishes at screen edges. */
    @Override
    public AABB getRenderBoundingBox(GarageBlockEntity garage) {
        return new AABB(garage.getBlockPos()).inflate(11, 5, 11);
    }
}
