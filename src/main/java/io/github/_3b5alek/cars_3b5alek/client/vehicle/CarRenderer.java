package io.github._3b5alek.cars_3b5alek.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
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
 * plain white and the game adds the light and shade. Window glass is drawn apart, see-through.
 */
public class CarRenderer extends EntityRenderer<CarEntity, CarRenderState> {
    private static final Identifier WHITE =
            Identifier.fromNamespaceAndPath(CarsMod.MODID, "textures/entity/white.png");

    private static final float DOOR_ANGLE = 60.0F;
    private static final int FULL_BRIGHT = 0xF000F0;

    public CarRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.3F;
    }

    @Override
    public void submit(CarRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        CarModels.Driving car = CarModels.driving(state.build);
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        poseStack.translate(0.0F, state.drop, 0.0F);
        // The nose is toward +Z here, and a positive turn about X would push it down.
        poseStack.rotateDegrees(Axis.XP, -(float) Math.toDegrees(state.pitch));
        float middle = state.build.body().length / 2.0F;
        int centre = state.build.body().centreX;
        submit(car.body(), centre, 0, middle, state.lightCoords, poseStack, collector);
        // The lamps glow when switched on, whatever the daylight.
        submit(car.lamps(), centre, 0, middle, state.lights ? FULL_BRIGHT : state.lightCoords, poseStack, collector);
        submitPlate(state.build, state.plate, middle, 0, state.lightCoords, poseStack, collector);
        for (CarModels.Door door : car.doors()) {
            // About the door's front edge, the back of the door swinging outward.
            float hingeX = (centre - door.x()) / 16.0F;
            float hingeZ = (middle - door.z()) / 16.0F;
            poseStack.pushPose();
            poseStack.translate(hingeX, 0, hingeZ);
            poseStack.rotateDegrees(Axis.YP, (door.left() ? -DOOR_ANGLE : DOOR_ANGLE) * state.door);
            poseStack.translate(-hingeX, 0, -hingeZ);
            submit(door.mesh(), centre, 0, middle, state.lightCoords, poseStack, collector);
            poseStack.popPose();
        }
        for (int i = 0; i < car.wheels().size(); i++) {
            CarModels.Wheel wheel = car.wheels().get(i);
            poseStack.pushPose();
            poseStack.translate((centre - wheel.x()) / 16.0F, wheel.y() / 16.0F, (middle - wheel.z()) / 16.0F);
            // Wheels ahead of the middle steer.
            if (wheel.z() < middle) {
                poseStack.rotateDegrees(Axis.YP, -state.steer);
            }
            // Rolling forward carries the top of the wheel toward the nose.
            poseStack.rotateDegrees(Axis.XP, (float) Math.toDegrees(state.rolled / wheel.radius() % (Math.PI * 2)));
            submit(wheel.mesh(), wheel.x(), -wheel.y(), wheel.z(), state.lightCoords, poseStack, collector);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    /**
     * Writes the name over the back number plate, in the same pose the car's mesh was drawn with.
     */
    public static void submitPlate(CarBuild build, String text, float originZ, int up, int light, PoseStack poseStack,
            SubmitNodeCollector collector) {
        if (text.isEmpty()) {
            return;
        }
        CarBody body = build.body();
        Font font = Minecraft.getInstance().font;
        int width = font.width(text);
        // Fits the plate's 10 by 4 sixteenths, whichever side is the tighter.
        float scale = Math.min(9.4F / 16 / Math.max(width, 1), 3.4F / 16 / 8);
        poseStack.pushPose();
        // Just behind the plate's face, turned to be read from behind the car.
        poseStack.translate(0, (body.plateY + 2 + build.lift() + up) / 16.0F,
                (originZ - body.plateZ) / 16.0F - 0.004F);
        poseStack.rotateDegrees(Axis.YP, 180);
        float halfWide = 5.0F / 16;
        float halfHigh = 2.0F / 16;
        poseStack.scale(1, -1, 1);
        collector.submitTextBackground(poseStack, -halfWide, -halfHigh, halfWide, halfHigh, 0xFFF0F0E8,
                Font.DisplayMode.POLYGON_OFFSET, light);
        poseStack.translate(0, 0, 0.002F);
        poseStack.scale(scale, scale, scale);
        collector.submitText(poseStack, -width / 2.0F, -4.0F, Component.literal(text).getVisualOrderText(), false,
                Font.DisplayMode.POLYGON_OFFSET, light, 0xFF202024, 0, 0);
        poseStack.popPose();
    }

    /**
     * Draws a mesh with the grid point ({@code originX}, 0, {@code originZ}) at the pose's origin,
     * moved up by {@code up} grid units. Also used for the garage.
     */
    public static void submit(CarMesh mesh, float originX, float up, float originZ, int light, PoseStack poseStack,
            SubmitNodeCollector collector) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(WHITE),
                (pose, buffer) -> draw(mesh.solid(), originX, up, originZ, light, pose, buffer));
        if (!mesh.glass().isEmpty()) {
            // Pale, untinted panes you can see through.
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(WHITE),
                    (pose, buffer) -> draw(mesh.glass(), originX, up, originZ, light, pose, buffer));
        }
    }

    /**
     * The drawing grid has its nose at z = 0 and x counting from the driver's left. A car that
     * faces +Z in the world needs both of those turned round, which keeps left on the left.
     */
    private static void draw(List<CarMesh.Quad> quads, float originX, float up, float originZ, int light,
            PoseStack.Pose pose, VertexConsumer buffer) {
        for (CarMesh.Quad quad : quads) {
            int[] corner = quad.corners();
            for (int i = 0; i < 12; i += 3) {
                buffer.addVertex(pose, (originX - corner[i]) / 16.0F, (corner[i + 1] + up) / 16.0F,
                                (originZ - corner[i + 2]) / 16.0F)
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
        state.plate = entity.getPlate();
        state.pitch = entity.getTiltPitch(partialTicks);
        state.drop = entity.getTiltDrop(partialTicks);
        state.rolled = entity.getRolled(partialTicks);
        state.steer = entity.getSteer(partialTicks);
        state.door = entity.getDoorOpen(partialTicks);
        state.lights = entity.isLightsOn();
    }
}
