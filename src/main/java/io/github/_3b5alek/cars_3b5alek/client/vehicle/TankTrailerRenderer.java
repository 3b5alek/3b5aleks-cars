package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Draws the tank trailer from its voxel model (car_models/tank_trailer.json), turned the way it points. */
public class TankTrailerRenderer extends EntityRenderer<TankTrailerEntity, TankTrailerRenderer.State> {
    public static class State extends EntityRenderState {
        public float yRot;
    }

    public TankTrailerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.6F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TankTrailerEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        CarRenderer.submit(CarModels.garage("tank_trailer", "body"), TankTrailerEntity.WIDTH / 2.0F, 0,
                TankTrailerEntity.LENGTH / 2.0F, state.lightCoords, poseStack, collector);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    /** All of it, not just the small box in its middle, so it does not vanish at the screen's edge. */
    @Override
    protected AABB getBoundingBoxForCulling(TankTrailerEntity entity, float partialTicks) {
        return entity.reach().inflate(0.5);
    }
}
