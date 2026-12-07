package io.github._3b5alek.cars_3b5alek.world;

import com.mojang.serialization.MapCodec;
import io.github._3b5alek.cars_3b5alek.road.RoadBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Places the part of the highways that lies in one chunk. The game runs it once for every new chunk, after the
 * trees, and it only ever writes inside that chunk.
 *
 * <p>The tunnel and bridge blocks here are plain stand-ins until their look is chosen.
 */
public final class HighwayFeature implements Feature {
    public static final MapCodec<HighwayFeature> CODEC = MapCodec.unit(HighwayFeature::new);

    private static final int HEADROOM = 6;
    private static final int PIER_EVERY = 24;
    private static final int LIGHT_EVERY = 8;

    @Override
    public MapCodec<HighwayFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (level.getLevel().dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return false;
        }
        HighwayPlan plan = Highways.plan(level.getLevel());
        trimAround(level, plan, origin.getX() >> 4, origin.getZ() >> 4);
        HighwayPlan.Column[] columns = plan.chunk(origin.getX() >> 4, origin.getZ() >> 4);
        if (columns == null) {
            return false;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int n = 0; n < 256; n++) {
            HighwayPlan.Column column = columns[n];
            if (column == null) {
                continue;
            }
            int x = (origin.getX() & ~15) + (n & 15);
            int z = (origin.getZ() & ~15) + (n >> 4);
            if (column.road()) {
                road(level, pos, x, z, column);
            } else {
                side(level, pos, x, z, column);
            }
        }
        return true;
    }

    /**
     * A tree near a chunk border hangs over the next chunk, whose road may already be there. Every chunk gets this
     * pass after its own trees, so it removes the leaves it may have put over a neighbouring road. Writing one
     * chunk away is allowed at this stage.
     */
    private static void trimAround(WorldGenLevel level, HighwayPlan plan, int chunkX, int chunkZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                HighwayPlan.Column[] columns = dx == 0 && dz == 0 ? null : plan.chunk(chunkX + dx, chunkZ + dz);
                for (int n = 0; columns != null && n < 256; n++) {
                    HighwayPlan.Column column = columns[n];
                    if (column == null || !column.road() || column.mode() == HighwayPlan.Mode.TUNNEL) {
                        continue;
                    }
                    int y = Math.floorDiv(column.quarters() - 1, 4);
                    for (int up = 1; up <= HEADROOM; up++) {
                        pos.set((chunkX + dx << 4) + (n & 15), y + up, (chunkZ + dz << 4) + (n >> 4));
                        BlockState state = level.getBlockState(pos);
                        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(Blocks.VINE)) {
                            set(level, pos, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    private static void road(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z,
            HighwayPlan.Column column) {
        int y = Math.floorDiv(column.quarters() - 1, 4);
        int layers = Math.floorMod(column.quarters(), 4);
        // Read the heights before changing anything in this column.
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        set(level, pos.set(x, y, z), RoadBuilder.asphalt(layers, column.line()));
        switch (column.mode()) {
            case TUNNEL -> {
                fillBelow(level, pos, x, y - 1, z, Blocks.STONE.defaultBlockState(), 4);
                for (int up = 1; up < HEADROOM; up++) {
                    set(level, pos.set(x, y + up, z), Blocks.CAVE_AIR.defaultBlockState());
                }
                boolean light = column.across() < 0.75 && Math.floorMod((int) column.s(), LIGHT_EVERY) == 0;
                set(level, pos.set(x, y + HEADROOM, z), light ? Blocks.SEA_LANTERN.defaultBlockState()
                        : Blocks.STONE_BRICKS.defaultBlockState());
            }
            case BRIDGE -> {
                set(level, pos.set(x, y - 1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                clear(level, pos, x, y + 1, Math.max(top, y + HEADROOM), z);
                if (Math.floorMod((int) column.s(), PIER_EVERY) < 3 && column.across() < 3.5) {
                    fillBelow(level, pos, x, y - 2, z, Blocks.STONE_BRICKS.defaultBlockState(), 160);
                }
            }
            case GROUND -> {
                fillBelow(level, pos, x, y - 1, z, Blocks.STONE.defaultBlockState(), 24);
                clear(level, pos, x, y + 1, Math.max(top, y + HEADROOM), z);
            }
        }
    }

    /** The strip beside the road: tunnel walls, bridge rails, or sloped sides of a cutting or embankment. */
    private static void side(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z,
            HighwayPlan.Column column) {
        int y = Math.floorDiv(column.quarters() - 1, 4);
        switch (column.mode()) {
            case TUNNEL -> {
                if (column.edge() <= 1) {
                    for (int up = 0; up <= HEADROOM; up++) {
                        set(level, pos.set(x, y + up, z), Blocks.STONE_BRICKS.defaultBlockState());
                    }
                }
            }
            case BRIDGE -> {
                if (column.edge() <= 1) {
                    set(level, pos.set(x, y - 1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    set(level, pos.set(x, y, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    set(level, pos.set(x, y + 1, z), Blocks.STONE_BRICK_WALL.defaultBlockState());
                    // Walls join up with their neighbours once the chunk is finished.
                    level.getChunk(pos).markPosForPostProcessing(pos);
                }
            }
            case GROUND -> slope(level, pos, x, z, y, column.edge());
        }
    }

    private static void slope(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int y, int edge) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int ceiling = y + edge - 1;
        if (top - 1 > ceiling) {
            clear(level, pos, x, ceiling + 1, top, z);
            if (level.getBlockState(pos.set(x, ceiling, z)).is(Blocks.DIRT)) {
                set(level, pos, Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        // Where the ground falls away, an earth bank slopes down from the road.
        int bank = y - edge;
        if (isOpen(level.getBlockState(pos.set(x, bank, z)))) {
            fillBelow(level, pos, x, bank - 1, z, Blocks.DIRT.defaultBlockState(), 12);
            set(level, pos.set(x, bank, z), Blocks.GRASS_BLOCK.defaultBlockState());
        }
    }

    /** Air, water, plants and trees: things a road is not built on. */
    private static boolean isOpen(BlockState state) {
        return state.canBeReplaced() || !state.getFluidState().isEmpty() || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.LOGS);
    }

    private static void fillBelow(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int from, int z,
            BlockState with, int depth) {
        for (int y = from; y > from - depth && !level.isOutsideBuildHeight(y); y--) {
            if (!isOpen(level.getBlockState(pos.set(x, y, z)))) {
                return;
            }
            set(level, pos, with);
        }
    }

    private static void clear(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int from, int to, int z) {
        for (int y = from; y <= to && !level.isOutsideBuildHeight(y); y++) {
            if (!level.getBlockState(pos.set(x, y, z)).isAir()) {
                set(level, pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** Leaves chests, spawners and unbreakable blocks where they are. */
    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.isOutsideBuildHeight(pos.getY())) {
            return;
        }
        BlockState there = level.getBlockState(pos);
        if (there.hasBlockEntity() || there.getDestroySpeed(level, pos) < 0) {
            return;
        }
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
