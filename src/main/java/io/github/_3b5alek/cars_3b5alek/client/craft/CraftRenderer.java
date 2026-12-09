package io.github._3b5alek.cars_3b5alek.client.craft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarModels;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarRenderer;
import io.github._3b5alek.cars_3b5alek.craft.BoatBuild;
import io.github._3b5alek.cars_3b5alek.craft.BoatEntity;
import io.github._3b5alek.cars_3b5alek.craft.BoatType;
import io.github._3b5alek.cars_3b5alek.craft.CraftEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/** Draws a boat from its model file, turned to its heading. */
public class CraftRenderer extends EntityRenderer<CraftEntity, CraftRenderer.State> {
    public static class State extends EntityRenderState {
        float yRot;
        int engine;
        int plating;
    }

    private final BoatType boat;

    public CraftRenderer(EntityRendererProvider.Context context, BoatType boat) {
        super(context);
        this.boat = boat;
        this.shadowRadius = (float) boat.side();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        // The drawing's middle goes where the entity is.
        CarRenderer.submit(CarModels.craft(boat.id), boat.middleX, 0, boat.middleZ, state.lightCoords, poseStack,
                collector);
        // Upgrades that show: a bigger outboard or two, and a band of armour round the hull.
        if (state.engine > 1 || state.engine == 1 && boat.outboards()) {
            overlay("_engine" + state.engine, state, poseStack, collector);
        }
        if (state.plating > 0) {
            overlay("_plating" + state.plating, state, poseStack, collector);
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private void overlay(String suffix, State state, PoseStack poseStack, SubmitNodeCollector collector) {
        CarRenderer.submit(CarModels.craft(boat.id + suffix), boat.middleX, 0, boat.middleZ, state.lightCoords,
                poseStack, collector);
    }

    /** Much bigger than the box it collides with; without this it vanishes at screen edges. */
    @Override
    protected AABB getBoundingBoxForCulling(CraftEntity entity, float partialTicks) {
        return super.getBoundingBoxForCulling(entity, partialTicks).inflate(boat.reach, 4, boat.reach);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CraftEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        if (entity instanceof BoatEntity found) {
            BoatBuild build = found.getBuild();
            state.engine = boat.rowed() ? 0 : build.engine();
            state.plating = build.plating();
        }
    }
}
