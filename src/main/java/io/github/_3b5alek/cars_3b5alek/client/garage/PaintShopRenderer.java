package io.github._3b5alek.cars_3b5alek.client.garage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarModels;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarRenderer;
import io.github._3b5alek.cars_3b5alek.garage.BenchBlock;
import io.github._3b5alek.cars_3b5alek.garage.PaintShopBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the spray bench and the floor beside it (car_models/paint_shop.json). The car is a real one. */
public class PaintShopRenderer implements BlockEntityRenderer<PaintShopBlockEntity, PaintShopRenderer.State> {
    public static class State extends BlockEntityRenderState {
        float yRot;
    }

    /** Where the bench block's middle is on the drawing's grid, the same as the garage's. */
    private static final int ORIGIN_X = 50;
    private static final int ORIGIN_Z = 20;

    public PaintShopRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PaintShopBlockEntity shop, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(shop, state, breakProgress);
        state.yRot = BenchBlock.carYaw(shop.getBlockState());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        CarRenderer.submit(CarModels.garage("paint_shop", "base"), ORIGIN_X, 0, ORIGIN_Z, state.lightCoords, poseStack,
                collector);
        poseStack.popPose();
    }

    /** The floor reaches well past the bench's own block; without this it vanishes at screen edges. */
    @Override
    public AABB getRenderBoundingBox(PaintShopBlockEntity shop) {
        return new AABB(shop.getBlockPos()).inflate(6, 2, 6);
    }
}
