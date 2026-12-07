package io.github._3b5alek.cars_3b5alek.client;

import io.github._3b5alek.cars_3b5alek.road.RoadCurve;
import io.github._3b5alek.cars_3b5alek.road.RoadCurveBlock;
import io.github._3b5alek.cars_3b5alek.road.RoadCurveBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.quad.MutableQuad;
import org.jspecify.annotations.Nullable;

/**
 * The model of a curved road block: the ordinary block, plus flat shapes (and raised curbs) read from this
 * block's own saved data. The shapes become part of the chunk's mesh, so they cost nothing extra per frame.
 */
final class CurveRoadModel implements DynamicBlockStateModel {
    private static final float SURFACE_LIFT = 0.001F;
    private static final float PAINT_LIFT = 0.002F;
    private static final float CURB_HEIGHT = 0.25F;

    private final BlockStateModel base;
    /** Textures indexed by the shape kinds in {@link RoadCurve}. */
    private final Material.Baked[] textures;

    CurveRoadModel(BlockStateModel base, Material.Baked[] textures) {
        this.base = base;
        this.textures = textures;
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            List<BlockStateModelPart> parts) {
        this.base.collectParts(level, pos, state, random, parts);
        int[] shapes = level.getModelData(pos).get(RoadCurveBlockEntity.SHAPES);
        if (shapes == null || shapes.length == 0 || !state.hasProperty(RoadCurveBlock.LAYERS)) {
            return;
        }
        float top = state.getValue(RoadCurveBlock.LAYERS) / 4.0F;
        List<BakedQuad> quads = new ArrayList<>();
        for (int i = 0; i < shapes.length;) {
            int kind = shapes[i] >> 8;
            int corners = shapes[i++] & 0xFF;
            if (kind < 0 || kind >= this.textures.length || i + corners > shapes.length) {
                break;
            }
            float[] x = new float[corners];
            float[] z = new float[corners];
            for (int corner = 0; corner < corners; corner++, i++) {
                x[corner] = (shapes[i] >> 16) / (float) RoadCurve.UNITS;
                z[corner] = (shapes[i] & 0xFFFF) / (float) RoadCurve.UNITS;
            }
            addShape(quads, kind, x, z, top);
        }
        parts.add(new Overlay(quads, this.textures[RoadCurve.ASPHALT], this.base.materialFlags()));
    }

    private void addShape(List<BakedQuad> quads, int kind, float[] x, float[] z, float top) {
        int corners = x.length;
        // Top faces need their corners in this turning order to be visible from above.
        float twice = 0;
        for (int i = 0; i < corners; i++) {
            int next = (i + 1) % corners;
            twice += x[i] * z[next] - x[next] * z[i];
        }
        if (twice > 0) {
            for (int i = 0, j = corners - 1; i < j; i++, j--) {
                float swapX = x[i];
                x[i] = x[j];
                x[j] = swapX;
                float swapZ = z[i];
                z[i] = z[j];
                z[j] = swapZ;
            }
        }
        boolean curb = kind == RoadCurve.CURB;
        float y = top + (curb ? CURB_HEIGHT
                : kind == RoadCurve.YELLOW || kind == RoadCurve.WHITE ? PAINT_LIFT : SURFACE_LIFT);
        // A polygon as a fan of four-cornered faces; a leftover triangle repeats its last corner.
        for (int i = 1; i < corners - 1; i += 2) {
            int[] face = {0, i, i + 1, Math.min(i + 2, corners - 1)};
            MutableQuad quad = new MutableQuad().setDirection(Direction.UP).setSprite(this.textures[kind]);
            for (int vertex = 0; vertex < 4; vertex++) {
                int corner = face[vertex];
                quad.setPosition(vertex, x[corner], y, z[corner]);
                quad.setUvFromSprite(vertex, x[corner], z[corner]);
            }
            quads.add(quad.toBakedQuad());
        }
        if (!curb) {
            return;
        }
        for (int i = 0; i < corners; i++) {
            int next = (i + 1) % corners;
            float outX = z[i] - z[next];
            float outZ = x[next] - x[i];
            if (outX == 0 && outZ == 0) {
                continue;
            }
            Direction side = Math.abs(outX) > Math.abs(outZ)
                    ? (outX > 0 ? Direction.EAST : Direction.WEST)
                    : (outZ > 0 ? Direction.SOUTH : Direction.NORTH);
            MutableQuad quad = new MutableQuad().setDirection(side).setSprite(this.textures[kind]);
            quad.setPosition(0, x[i], y, z[i]);
            quad.setPosition(1, x[i], top, z[i]);
            quad.setPosition(2, x[next], top, z[next]);
            quad.setPosition(3, x[next], y, z[next]);
            quad.setUvFromSprite(0, 0, 0);
            quad.setUvFromSprite(1, 0, CURB_HEIGHT);
            quad.setUvFromSprite(2, 1, CURB_HEIGHT);
            quad.setUvFromSprite(3, 1, 0);
            quads.add(quad.toBakedQuad());
        }
    }

    @Override
    public Material.Baked particleMaterial() {
        return this.base.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return this.base.materialFlags();
    }

    /** All faces are filed under "up", so they take their light from the block above, like a top face. */
    private record Overlay(List<BakedQuad> quads, Material.Baked particleMaterial, int materialFlags)
            implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            return direction == Direction.UP ? this.quads : List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return true;
        }
    }
}
