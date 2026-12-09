package io.github._3b5alek.cars_3b5alek.client.fuel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.FuelNozzleItem;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * The hose from a fuel station to a nozzle in someone's hand, drawn on every game for every player holding one:
 * a dark rubber tube hanging in a curve between the station's hook and the hand.
 */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class HoseRenderer {
    private static final ContextKey<List<Hose>> HOSES = new ContextKey<>(Identifier.fromNamespaceAndPath(CarsMod.MODID, "hoses"));
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath(CarsMod.MODID, "textures/entity/white.png");
    private static final int SEGMENTS = 16;
    private static final int SIDES = 6;
    private static final float RADIUS = 0.045F;
    private static final int RUBBER = 0xFF26262A;

    private record Hose(Vec3 from, Vec3 to, int light) {
    }

    private HoseRenderer() {
    }

    @SubscribeEvent
    static void extract(ExtractLevelRenderStateEvent event) {
        Minecraft game = Minecraft.getInstance();
        float partial = game.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        List<Hose> hoses = new ArrayList<>();
        for (Player player : event.getLevel().players()) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack held = player.getItemInHand(hand);
                BlockPos station = held.is(ModItems.FUEL_NOZZLE.get()) ? FuelNozzleItem.station(held) : null;
                if (station == null || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(station)) > 64 * 64) {
                    continue;
                }
                Vec3 hook = hook(event.getLevel().getBlockState(station), station);
                Vec3 grip = grip(game, player, hand, partial);
                int light = LightCoordsUtil.getLightCoords(event.getLevel(), BlockPos.containing(hook.add(grip).scale(0.5)));
                hoses.add(new Hose(hook, grip, light));
            }
        }
        event.getRenderState().setRenderData(HOSES, hoses);
    }

    /** Where the hose leaves the station: its front, at waist height. */
    private static Vec3 hook(BlockState state, BlockPos station) {
        Direction facing = state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        return net.minecraft.world.phys.Vec3.atCenterOf(station).add(facing.getStepX() * 0.45, 0.6, facing.getStepZ() * 0.45);
    }

    /** The hand holding the nozzle: just in front of the camera for this player in first person. */
    private static Vec3 grip(Minecraft game, Player player, InteractionHand hand, float partial) {
        boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
        float yaw = Mth.lerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 at = player.getPosition(partial);
        if (player == game.player && game.options.getCameraType().isFirstPerson()) {
            Vec3 eye = player.getEyePosition(partial);
            Vec3 look = player.getViewVector(partial);
            Vec3 side = new Vec3(-look.z, 0, look.x).normalize().scale(right ? 0.35 : -0.35);
            return eye.add(look.scale(0.55)).add(side).add(0, -0.35, 0);
        }
        double sideways = right ? -0.38 : 0.38;
        double x = -Mth.sin(yaw) * 0.35 + Mth.cos(yaw) * sideways;
        double z = Mth.cos(yaw) * 0.35 + Mth.sin(yaw) * sideways;
        return at.add(x, player.isCrouching() ? 0.65 : 0.8, z);
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        List<Hose> hoses = event.getLevelRenderState().getRenderData(HOSES);
        if (hoses == null || hoses.isEmpty()) {
            return;
        }
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poses = event.getPoseStack();
        event.getSubmitNodeCollector().submitCustomGeometry(poses, RenderTypes.entityCutout(WHITE), (pose, buffer) -> {
            for (Hose hose : hoses) {
                draw(pose, buffer, hose, camera);
            }
        });
    }

    /** A tube along a hanging curve: lower in the middle the longer the hose, as a real one sags. */
    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, Hose hose, Vec3 camera) {
        double sag = 0.25 + 0.12 * hose.from().distanceTo(hose.to());
        Vec3[] points = new Vec3[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            double t = i / (double) SEGMENTS;
            points[i] = hose.from().lerp(hose.to(), t).add(0, -sag * 4 * t * (1 - t), 0).subtract(camera);
        }
        for (int i = 0; i < SEGMENTS; i++) {
            Vec3 a = points[i];
            Vec3 b = points[i + 1];
            Vec3 along = b.subtract(a).normalize();
            Vec3 side = along.cross(new Vec3(0, 1, 0));
            if (side.lengthSqr() < 1.0E-6) {
                side = new Vec3(1, 0, 0);
            }
            side = side.normalize();
            Vec3 up = side.cross(along).normalize();
            for (int k = 0; k < SIDES; k++) {
                double a0 = Math.PI * 2 * k / SIDES;
                double a1 = Math.PI * 2 * (k + 1) / SIDES;
                Vec3 r0 = side.scale(Math.cos(a0) * RADIUS).add(up.scale(Math.sin(a0) * RADIUS));
                Vec3 r1 = side.scale(Math.cos(a1) * RADIUS).add(up.scale(Math.sin(a1) * RADIUS));
                Vec3 normal = r0.add(r1).normalize();
                vertex(pose, buffer, a.add(r0), normal, hose.light());
                vertex(pose, buffer, b.add(r0), normal, hose.light());
                vertex(pose, buffer, b.add(r1), normal, hose.light());
                vertex(pose, buffer, a.add(r1), normal, hose.light());
            }
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, Vec3 normal, int light) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(RUBBER).setUv(0.5F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
