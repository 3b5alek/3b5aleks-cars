package io.github._3b5alek.cars_3b5alek.client.craft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarModels;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarRenderer;
import io.github._3b5alek.cars_3b5alek.craft.CraftEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/** Draws a boat or plane from its model file, turned to its heading. */
public class CraftRenderer extends EntityRenderer<CraftEntity, CraftRenderer.State> {
    public static class State extends EntityRenderState {
        float yRot;
    }

    private final String model;
    /** The grid point drawn at the entity's position: the middle across and along. */
    private final float middleX;
    private final float middleZ;

    public CraftRenderer(EntityRendererProvider.Context context, String model, float middleX, float middleZ) {
        super(context);
        this.model = model;
        this.middleX = middleX;
        this.middleZ = middleZ;
        this.shadowRadius = 1.3F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        CarRenderer.submit(CarModels.craft(model), middleX, 0, middleZ, state.lightCoords, poseStack, collector);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    /** Much bigger than the box it collides with; without this it vanishes at screen edges. */
    @Override
    protected AABB getBoundingBoxForCulling(CraftEntity entity, float partialTicks) {
        return super.getBoundingBoxForCulling(entity, partialTicks).inflate(3.5, 1.8, 3.5);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CraftEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
    }
}
