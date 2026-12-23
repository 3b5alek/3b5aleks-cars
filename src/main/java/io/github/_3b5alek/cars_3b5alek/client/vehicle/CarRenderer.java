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
    /** Half a wiper blade's width in sixteenths, and how far off, in blocks, the wipers are still drawn. */
    private static final float BLADE = 0.45F;
    private static final double WIPERS_SEEN = 40;

    public CarRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.3F;
    }

    @Override
    public void submit(CarRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        CarModels.Driving car = CarModels.driving(state.build, state.paint);
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        poseStack.translate(0.0F, state.drop, 0.0F);
        // The nose is toward +Z here, and a positive turn about X would push it down.
        poseStack.rotateDegrees(Axis.XP, -(float) Math.toDegrees(state.pitch));
        float middle = state.build.body().length / 2.0F;
        int centre = state.build.body().centreX;
        submit(car.body(state.distanceToCameraSq), centre, 0, middle, state.lightCoords, poseStack, collector);
        // The lamps glow when switched on, whatever the daylight.
        submitLamps(car.lamps(), state.lights, state.signals, state.blink, state.lightCoords, centre, middle, poseStack,
                collector);
        submitPlate(state.build, state.plate, middle, 0, state.lightCoords, poseStack, collector);
        if (state.lights && state.beam > 0.01F) {
            for (float[] head : car.heads()) {
                submitBeam(poseStack, collector, (centre - head[0]) / 16.0F, head[1] / 16.0F,
                        (middle - head[2]) / 16.0F, state.beam);
            }
        }
        if (car.wipers() != null && state.distanceToCameraSq < WIPERS_SEEN * WIPERS_SEEN) {
            submitWipers(car.wipers(), state.wipe, centre, middle, state.lightCoords, poseStack, collector);
        }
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
            // Rolling forward carries the top of the wheel toward the nose. Wheels a tow truck holds up stand still.
            boolean held = state.lifted != 0 && wheel.z() < middle == state.lifted > 0;
            poseStack.rotateDegrees(Axis.XP, held ? 0 : (float) Math.toDegrees(state.rolled / wheel.radius() % (Math.PI * 2)));
            submit(wheel.mesh(), wheel.x(), -wheel.y(), wheel.z(), state.lightCoords, poseStack, collector);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    /** Both blades: a thin dark strip along each, with its two edges down to the glass. */
    private static void submitWipers(Wipers wipers, float swing, float centre, float middle, int light, PoseStack poseStack,
            SubmitNodeCollector collector) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(WHITE), (pose, buffer) -> {
            for (int which = 0; which < Wipers.count(); which++) {
                float[][] points = wipers.blade(which, swing);
                for (int i = 1; i < points.length; i++) {
                    float[] a = points[i - 1];
                    float[] b = points[i];
                    // Across the blade: at right angles to its way and to the way out of the glass.
                    float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
                    float sx = dy * a[4] - dz * a[3], sy = dz * 0 - dx * a[4], sz = dx * a[3] - dy * 0;
                    float size = Math.max(1.0E-3F, (float) Math.sqrt(sx * sx + sy * sy + sz * sz)) / BLADE;
                    sx /= size;
                    sy /= size;
                    sz /= size;
                    strip(pose, buffer, a, b, new float[] {sx, sy, sz, 0}, new float[] {-sx, -sy, -sz, 0}, centre, middle, light);
                    strip(pose, buffer, a, b, new float[] {sx, sy, sz, 0}, new float[] {sx, sy, sz, 1}, centre, middle, light);
                    strip(pose, buffer, a, b, new float[] {-sx, -sy, -sz, 0}, new float[] {-sx, -sy, -sz, 1}, centre, middle, light);
                }
            }
        });
    }

    /** One face of a blade between two of its points, seen from both sides; the last number of an edge is how deep it lies. */
    private static void strip(PoseStack.Pose pose, VertexConsumer buffer, float[] a, float[] b, float[] one, float[] other,
            float centre, float middle, int light) {
        float[][] corners = {edge(a, one), edge(b, one), edge(b, other), edge(a, other)};
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                float[] corner = corners[side == 0 ? i : 3 - i];
                buffer.addVertex(pose, (centre - corner[0]) / 16.0F, corner[1] / 16.0F, (middle - corner[2]) / 16.0F)
                        .setColor(0xFF17181B).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(pose, 0, a[3], -a[4]);
            }
        }
    }

    private static float[] edge(float[] point, float[] by) {
        return new float[] {point[0] + by[0], point[1] + by[1] - point[3] * by[3] * 0.6F, point[2] + by[2] - point[4] * by[3] * 0.6F};
    }

    /** Whether blinkers are in their lit half now: about 1.2 blinks a second, the same for every car. */
    static boolean blinkOn(net.minecraft.world.level.Level level) {
        return level.getGameTime() % 16 < 8;
    }

    /** Which half of a light bar is lit now: about three changes a second. */
    private static boolean flashOn() {
        net.minecraft.world.level.Level level = Minecraft.getInstance().level;
        return level != null && level.getGameTime() % 12 < 6;
    }

    /**
     * Each lamp piece in the colour it shows now: an indicator blinks amber, the tail lamps go bright
     * red on braking and the reverse lamps white when backing up. With the headlights on, the tail
     * lamps glow a darker red.
     */
    static void submitLamps(CarLamps lamps, boolean lights, int signals, boolean blink, int lightCoords, float centre,
            float middle, PoseStack poseStack, SubmitNodeCollector collector) {
        int lit = lights ? FULL_BRIGHT : lightCoords;
        submit(lamps.rest(), centre, 0, middle, lit, poseStack, collector);
        boolean brake = (signals & CarEntity.BRAKE) != 0;
        boolean reverse = (signals & CarEntity.REVERSE) != 0;
        for (CarLamps.Piece piece : lamps.pieces()) {
            if (piece.kind().onRoof()) {
                boolean on = (signals & (piece.kind() == CarLamps.Kind.BEACON ? CarEntity.BEACON : CarEntity.SIREN)) != 0;
                // Red and blue take turns; an amber bar's halves too.
                boolean bright = on && (piece.kind() == CarLamps.Kind.BEACON ? piece.left()
                        : piece.kind() == CarLamps.Kind.BAR_BLUE) == flashOn();
                submit(bright ? piece.flash() : on ? piece.dim() : piece.own(), centre, 0, middle,
                        bright ? FULL_BRIGHT : on ? lightCoords : lit, poseStack, collector);
                continue;
            }
            boolean indicating = piece.blinks() && ((signals & (CarEntity.HAZARD | CarEntity.FLASH)) != 0
                    || (signals & CarEntity.LEFT) != 0 && piece.left() || (signals & CarEntity.RIGHT) != 0 && !piece.left());
            CarMesh mesh;
            int light = FULL_BRIGHT;
            if (piece.kind() == CarLamps.Kind.REVERSE || piece.kind() == CarLamps.Kind.TAIL_REVERSE && reverse) {
                mesh = reverse ? piece.white() : piece.own();
                light = reverse ? FULL_BRIGHT : lit;
            } else if (indicating) {
                mesh = blink ? piece.flash() : piece.dim();
                light = blink ? FULL_BRIGHT : lightCoords;
            } else if (piece.kind() == CarLamps.Kind.HEAD || piece.kind() == CarLamps.Kind.FRONT_AMBER) {
                mesh = piece.own();
                light = lit;
            } else if (brake) {
                mesh = piece.red();
            } else {
                mesh = lights ? piece.dim() : piece.own();
                light = lit;
            }
            submit(mesh, centre, 0, middle, light, poseStack, collector);
        }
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

    private static final int BEAM_SIDES = 10;
    private static final float BEAM_LENGTH = 11.0F;
    private static final float BEAM_WIDE = 2.2F;
    private static final float BEAM_DROP = 1.1F;

    /**
     * A headlight's beam seen in the air: a soft cone, brightest at the lamp and fading to nothing,
     * aimed a little down at the road. Drawn without culling, so the inside shows from the seat.
     */
    private static void submitBeam(PoseStack poseStack, SubmitNodeCollector collector, float x, float y, float z,
            float strength) {
        int near = (int) (strength * 46) << 24 | 0xFFF4D8;
        int far = 0x00FFF4D8;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(WHITE), (pose, buffer) -> {
            for (int i = 0; i < BEAM_SIDES; i++) {
                double a0 = Math.PI * 2 * i / BEAM_SIDES;
                double a1 = Math.PI * 2 * (i + 1) / BEAM_SIDES;
                // Wider than tall, like a real dipped beam.
                float[] p0 = {(float) Math.cos(a0), (float) Math.sin(a0) * 0.45F};
                float[] p1 = {(float) Math.cos(a1), (float) Math.sin(a1) * 0.45F};
                float r = 0.07F;
                beamVertex(pose, buffer, x + p0[0] * r, y + p0[1] * r, z, near);
                beamVertex(pose, buffer, x + p1[0] * r, y + p1[1] * r, z, near);
                beamVertex(pose, buffer, x + p1[0] * BEAM_WIDE, y - BEAM_DROP + p1[1] * BEAM_WIDE, z + BEAM_LENGTH, far);
                beamVertex(pose, buffer, x + p0[0] * BEAM_WIDE, y - BEAM_DROP + p0[1] * BEAM_WIDE, z + BEAM_LENGTH, far);
            }
        });
    }

    private static void beamVertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, int argb) {
        buffer.addVertex(pose, x, y, z).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    /** The model is far longer than the box you collide with; without this it vanishes at screen edges. */
    @Override
    protected AABB getBoundingBoxForCulling(CarEntity entity, float partialTicks) {
        // With the lights on, the beams reach well past the nose.
        double reach = entity.getBuild().body().length / 32.0 + (entity.isLightsOn() ? 11 : 0);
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
        state.paint = entity.getPaint();
        state.signals = entity.getSignals() | (entity.pulls() && entity.isTowTruck() ? CarEntity.BEACON : 0);
        state.lifted = entity.liftedEnd();
        state.blink = blinkOn(entity.level());
        state.wipe = entity.getWipe(partialTicks);
        if (state.lights) {
            var level = entity.level();
            float night = Math.clamp((level.getSkyDarken() - 2) / 7.0F, 0.0F, 1.0F);
            float rain = level.getRainLevel(partialTicks) * 0.7F;
            state.beam = Math.max(night, rain);
            // From the driver's seat the beam's haze would fill the windscreen; the lit road is enough.
            Minecraft game = Minecraft.getInstance();
            if (game.player != null && entity.hasPassenger(game.player) && game.options.getCameraType().isFirstPerson()) {
                state.beam = 0;
            }
        }
    }
}
