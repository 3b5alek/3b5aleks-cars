package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/**
 * Draws a car from its cubes. All colour comes from the corners of each face; the texture is
 * plain white and the game adds the light and shade.
 */
public class CarRenderer extends EntityRenderer<CarEntity, CarRenderState> {
    private static final Identifier WHITE =
            Identifier.fromNamespaceAndPath(CarsMod.MODID, "textures/entity/white.png");

    public CarRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.3F;
    }

    @Override
    public void submit(CarRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        CarMesh mesh = CarModels.mesh(state.build);
        float halfLength = state.build.body().length / 2.0F;
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(WHITE),
                (pose, buffer) -> draw(mesh.solid(), halfLength, state.lightCoords, pose, buffer));
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(WHITE),
                (pose, buffer) -> draw(mesh.glass(), halfLength, state.lightCoords, pose, buffer));
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    /**
     * The drawing grid has its nose at z = 0 and x counting from the driver's left. A car that
     * faces +Z in the world needs both of those turned round, which keeps left on the left.
     */
    private static void draw(List<CarMesh.Quad> quads, float halfLength, int light, PoseStack.Pose pose,
            VertexConsumer buffer) {
        for (CarMesh.Quad quad : quads) {
            int[] corner = quad.corners();
            for (int i = 0; i < 12; i += 3) {
                buffer.addVertex(pose, (CarBody.CENTRE_X - corner[i]) / 16.0F, corner[i + 1] / 16.0F,
                                (halfLength - corner[i + 2]) / 16.0F)
                        .setColor(quad.argb())
                        .setUv(0.5F, 0.5F)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(pose, -quad.nx(), quad.ny(), -quad.nz());
            }
        }
    }

    /** The model is far longer than the box you collide with; without this it vanishes at screen edges. */
    @Override
    protected AABB getBoundingBoxForCulling(CarEntity entity, float partialTicks) {
        double reach = entity.getBuild().body().length / 32.0;
        return super.getBoundingBoxForCulling(entity, partialTicks).inflate(reach, 1.8, reach);
    }

    @Override
    public CarRenderState createRenderState() {
        return new CarRenderState();
    }

    @Override
    public void extractRenderState(CarEntity entity, CarRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.build = entity.getBuild();
    }
}
