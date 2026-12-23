package io.github._3b5alek.cars_world;

import com.mojang.serialization.MapCodec;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.road.RoadBuilder;
import io.github._3b5alek.cars_3b5alek.road.StreetLampBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowyBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Places the part of the road network that lies in one chunk. The game runs it once for every new chunk, after
 * the trees and villages.
 */
public final class HighwayFeature implements Feature {
    public static final MapCodec<HighwayFeature> CODEC = MapCodec.unit(HighwayFeature::new);

    /** Open space kept above a road in the open, at least. */
    private static final int HEADROOM = 6;
    /** Open blocks between a tunnel's road and its ceiling. */
    private static final int TUNNEL_HEIGHT = 7;
    private static final int PIER = 3;

    @Override
    public MapCodec<HighwayFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        RoadNetwork network = Highways.network(level.getLevel());
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        trimAround(level, network, chunkX, chunkZ);
        RoadNetwork.Column[] columns = network.chunk(chunkX, chunkZ);
        if (columns == null) {
            return false;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int n = 0; n < 256; n++) {
            RoadNetwork.Column column = columns[n];
            if (column == null) {
                continue;
            }
            int x = (chunkX << 4) + (n & 15);
            int z = (chunkZ << 4) + (n >> 4);
            switch (column.kind()) {
                case ASPHALT, SIDEWALK -> road(level, pos, x, z, column);
                case LOT -> lot(level, pos, x, z, column);
                case VERGE -> verge(level, pos, x, z, column);
            }
        }
        for (int n = 0; n < 256; n++) {
            RoadNetwork.Column column = columns[n];
            if (column != null && column.mode() == RoadNetwork.Mode.GROUND) {
                lamp(level, network, random, (chunkX << 4) + (n & 15), (chunkZ << 4) + (n >> 4), column);
            }
        }
        return true;
    }

    /**
     * Trees, ice spikes and the like grow from one chunk into the next, whose road may already be there. Every
     * chunk gets this pass after its own decorations, so it removes whatever it may have put over a neighbouring
     * road or lot. Writing one chunk away is allowed at this stage.
     */
    private static void trimAround(WorldGenLevel level, RoadNetwork network, int chunkX, int chunkZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                RoadNetwork.Column[] columns = dx == 0 && dz == 0 ? null : network.chunk(chunkX + dx, chunkZ + dz);
                for (int n = 0; columns != null && n < 256; n++) {
                    RoadNetwork.Column column = columns[n];
                    if (column == null || column.kind() == RoadNetwork.Kind.VERGE
                            || column.mode() == RoadNetwork.Mode.TUNNEL) {
                        continue;
                    }
                    int x = (chunkX + dx << 4) + (n & 15);
                    int z = (chunkZ + dz << 4) + (n >> 4);
                    int y = Math.floorDiv(column.quarters() - 1, 4);
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    if (column.station()) {
                        station(level, pos, x, y, z, top, column);
                        continue;
                    }
                    // Snow lying on a lot stays.
                    boolean snow = !column.road() && level.getBlockState(pos.set(x, y + 1, z)).is(Blocks.SNOW);
                    clear(level, pos, x, snow ? y + 2 : y + 1, top, z);
                    if (column.road()) {
                        surface(level, pos, x, y, z, column);
                    }
                }
            }
        }
    }

    /** The asphalt or sidewalk itself, with its paint or curb. */
    private static void surface(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z,
            RoadNetwork.Column column) {
        int layers = Math.floorMod(column.quarters(), 4);
        if (column.kind() == RoadNetwork.Kind.ASPHALT) {
            set(level, pos.set(x, y, z), RoadBuilder.asphalt(layers, column.line()));
            return;
        }
        BlockState[] sidewalk = RoadBuilder.sidewalk(layers, column.curbSides());
        set(level, pos.set(x, y, z), sidewalk[0]);
        if (sidewalk[1] != null) {
            set(level, pos.set(x, y + 1, z), sidewalk[1]);
        }
    }

    private static void road(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z,
            RoadNetwork.Column column) {
        int y = Math.floorDiv(column.quarters() - 1, 4);
        // Read the heights before changing anything in this column.
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        switch (column.mode()) {
            case TUNNEL -> {
                surface(level, pos, x, y, z, column);
                fillBelow(level, pos, x, y - 1, z, Blocks.STONE.defaultBlockState(), 4);
                for (int up = 1; up <= TUNNEL_HEIGHT; up++) {
                    set(level, pos.set(x, y + up, z), Blocks.CAVE_AIR.defaultBlockState());
                }
                // Concrete box with dark corners under the ceiling.
                if (column.across() >= RoadNetwork.HIGHWAY.length() / 2 - 0.5) {
                    set(level, pos.set(x, y + TUNNEL_HEIGHT, z), Blocks.CONCRETE.gray().defaultBlockState());
                }
                // Three light strips: one down the middle and one over each side.
                boolean light = Math.abs(column.across() - 6) < 0.75
                        || column.across() < 0.75;
                set(level, pos.set(x, y + TUNNEL_HEIGHT + 1, z), light ? Blocks.SEA_LANTERN.defaultBlockState()
                        : Blocks.CONCRETE.lightGray().defaultBlockState());
                if (column.portal()) {
                    set(level, pos.set(x, y + TUNNEL_HEIGHT + 2, z), Blocks.CONCRETE.gray().defaultBlockState());
                    set(level, pos.set(x, y + TUNNEL_HEIGHT + 3, z), Blocks.CONCRETE.gray().defaultBlockState());
                }
            }
            case BRIDGE -> {
                clear(level, pos, x, y + 1, Math.max(top, y + HEADROOM), z);
                surface(level, pos, x, y, z, column);
                double half = column.highway() ? RoadNetwork.HIGHWAY.length() / 2 : 4;
                arch(level, pos, x, y, z, column, column.across() < 1.5 || column.across() > half - 2.5);
            }
            case GROUND -> {
                fillBelow(level, pos, x, y - 1, z, Blocks.STONE.defaultBlockState(), 24);
                clear(level, pos, x, y + 1, Math.max(top, y + HEADROOM), z);
                surface(level, pos, x, y, z, column);
            }
        }
    }

    /**
     * Stone under a bridge deck. With room underneath it is a curved arch between piers; low over land or water it
     * is a flat deck on closer, slimmer piers, so nothing dams the river.
     */
    private static void arch(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z,
            RoadNetwork.Column column, boolean standing) {
        BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
        boolean low = column.arch() < 3;
        int span = low ? RoadNetwork.ARCH / 2 : RoadNetwork.ARCH;
        int pier = low ? 2 : PIER;
        int phase = Math.floorMod((int) column.s(), span);
        int depth = 1;
        if (!low) {
            double fromMiddle = Math.abs(phase + 0.5 - (span + pier) / 2.0) / ((span - pier) / 2.0);
            depth = 1 + (int) Math.round(column.arch() * Math.min(1, fromMiddle * fromMiddle));
        }
        for (int down = 1; down <= depth; down++) {
            set(level, pos.set(x, y - down, z), bricks);
        }
        if (phase < pier && standing) {
            fillBelow(level, pos, x, y - depth - 1, z, bricks, 160);
        }
    }

    /** Highway lamps (A) this far apart along the road, on both sides; lanterns (C) on street sidewalks. */
    private static final int HIGHWAY_LAMPS = 40;
    private static final int STREET_LAMPS = 16;

    /**
     * Street lighting: a highway lamp just off each side of a highway, its arm over the road, and a lantern post
     * on the outer edge of a street's sidewalk. Lamps are spaced by the distance along the road.
     */
    private static void lamp(WorldGenLevel level, RoadNetwork network, RandomSource random, int x, int z,
            RoadNetwork.Column column) {
        int along = (int) Math.floor(column.s());
        boolean highwayLamp = column.kind() == RoadNetwork.Kind.VERGE && column.highway() && column.edge() == 1
                && Math.floorMod(along, HIGHWAY_LAMPS) == 0;
        boolean streetLamp = column.kind() == RoadNetwork.Kind.SIDEWALK && !column.highway()
                && Math.floorMod(along, STREET_LAMPS) == 0;
        if (!highwayLamp && !streetLamp) {
            return;
        }
        Direction toRoad = null;
        boolean outer = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            RoadNetwork.Column next = column(network, x + side.getStepX(), z + side.getStepZ());
            boolean road = next != null && next.road();
            if (road && toRoad == null) {
                toRoad = side;
            }
            outer |= !road;
        }
        if (toRoad == null || streetLamp && !outer) {
            return;
        }
        // Stand on whatever is there: the verge's slope or the sidewalk.
        int y = Math.floorDiv(column.quarters() - 1, 4);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y + 2, z);
        while (pos.getY() > y - 3 && isOpen(level.getBlockState(pos))) {
            pos.move(Direction.DOWN);
        }
        BlockState ground = level.getBlockState(pos);
        if (isOpen(ground) || !ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level, pos, Direction.UP)) {
            return;
        }
        BlockPos base = pos.above().immutable();
        // Two columns can share a distance along the road; one lamp is enough.
        for (BlockPos near : BlockPos.betweenClosed(base.offset(-2, -1, -2), base.offset(2, 1, 2))) {
            if (level.getBlockState(near).getBlock() instanceof StreetLampBlock) {
                return;
            }
        }
        StreetLampBlock block = highwayLamp ? ModBlocks.STREET_LAMP.get() : ModBlocks.LANTERN_POST.get();
        block.generate(level, base, toRoad, random);
    }

    private static RoadNetwork.Column column(RoadNetwork network, int x, int z) {
        RoadNetwork.Column[] columns = network.chunk(x >> 4, z >> 4);
        return columns == null ? null : columns[(z & 15) << 4 | x & 15];
    }

    /** Beside a road or lot: tunnel walls, bridge parapets, or the sloped sides of a cutting or bank. */
    private static void verge(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z,
            RoadNetwork.Column column) {
        int y = Math.floorDiv(column.quarters() - 1, 4);
        switch (column.mode()) {
            case TUNNEL -> {
                int top = TUNNEL_HEIGHT + (column.portal() ? 3 : 1);
                for (int up = 0; up <= top; up++) {
                    // An orange band along the walls, and a darker frame around the mouth.
                    Block block = column.edge() <= 1 && up == 3 ? Blocks.CONCRETE.orange()
                            : column.portal() && (column.edge() > 1 || up > TUNNEL_HEIGHT) ? Blocks.CONCRETE.gray()
                                    : Blocks.CONCRETE.lightGray();
                    set(level, pos.set(x, y + up, z), block.defaultBlockState());
                }
            }
            case BRIDGE -> {
                set(level, pos.set(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
                arch(level, pos, x, y, z, column, true);
                boolean post = Math.floorMod((int) column.s(), 2) == 0;
                set(level, pos.set(x, y + 1, z), post ? Blocks.STONE_BRICKS.defaultBlockState()
                        : Blocks.STONE_BRICK_WALL.defaultBlockState());
                // Walls join up with their neighbours once the chunk is finished.
                level.getChunk(pos).markPosForPostProcessing(pos);
            }
            case GROUND -> slope(level, pos, x, z, y, column.edge());
        }
    }

    private static void slope(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int y, int edge) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockState[] ground = natural(level, pos, x, z);
        int ceiling = y + edge - 1;
        if (top - 1 > ceiling) {
            clear(level, pos, x, ceiling + 1, top, z);
            if (!isOpen(level.getBlockState(pos.set(x, ceiling, z)))) {
                set(level, pos, ground[0]);
                if (ground[2] != null) {
                    set(level, pos.set(x, ceiling + 1, z), ground[2]);
                }
            }
        }
        // Where the ground falls away, an earth bank slopes down from the road.
        int bank = y - edge;
        if (isOpen(level.getBlockState(pos.set(x, bank, z)))) {
            fillBelow(level, pos, x, bank - 1, z, ground[1], 12);
            set(level, pos.set(x, bank, z), ground[0]);
            if (ground[2] != null) {
                set(level, pos.set(x, bank + 1, z), ground[2]);
            }
        }
    }

    /** Level ground to build on, covered the way the land around it is. */
    private static void lot(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z,
            RoadNetwork.Column column) {
        int y = Math.floorDiv(column.quarters() - 1, 4);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockState[] ground = natural(level, pos, x, z);
        fillBelow(level, pos, x, y - 1, z, ground[1], 24);
        if (column.station()) {
            station(level, pos, x, y, z, Math.max(top, y + HEADROOM), column);
            if (StationYard.entered(Direction.from2DDataValue(column.yardFacing()))
                    .at(column.yardA(), column.yardB(), 0) == null) {
                set(level, pos.set(x, y, z), ground[0]);
            }
            return;
        }
        set(level, pos.set(x, y, z), ground[0]);
        clear(level, pos, x, y + 1, Math.max(top, y + HEADROOM), z);
        if (ground[2] != null) {
            set(level, pos.set(x, y + 1, z), ground[2]);
        }
    }

    /** One column of a fuel station: everything that belongs in it, and nothing else above the ground. */
    private static void station(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z, int top,
            RoadNetwork.Column column) {
        StationYard yard = StationYard.entered(Direction.from2DDataValue(column.yardFacing()));
        for (int up = StationYard.LOWEST; up <= Math.max(top - y, StationYard.HIGHEST); up++) {
            BlockState wanted = yard.at(column.yardA(), column.yardB(), up);
            if (wanted == null) {
                if (up <= 0) {
                    continue;
                }
                wanted = Blocks.AIR.defaultBlockState();
            }
            // Already there when a neighbouring chunk was made first; machines keep what they hold.
            if (level.getBlockState(pos.set(x, y + up, z)) == wanted) {
                continue;
            }
            set(level, pos, wanted);
            if (level.getBlockState(pos) == wanted) {
                StationYard.stock(level, pos.immutable(), wanted);
            }
        }
    }

    /** What the land here is covered with: {top, below, snow lying on it or null}. */
    private static BlockState[] natural(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z) {
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
        for (int down = 0; down < 24 && isOpen(level.getBlockState(pos.set(x, y, z))); down++) {
            y--;
        }
        BlockState found = level.getBlockState(pos.set(x, y, z));
        // Whether snow belongs here is asked of the biome: the snow itself may already have been cleared away from
        // a neighbouring chunk, which would leave patches.
        pos.set(x, y + 1, z);
        boolean cold = level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel());
        BlockState snow = cold ? Blocks.SNOW.defaultBlockState() : null;
        if (found.is(Blocks.GRASS_BLOCK)) {
            found = found.setValue(SnowyBlock.SNOWY, cold);
        }
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        if (found.is(Blocks.SAND)) {
            return new BlockState[] {found, Blocks.SANDSTONE.defaultBlockState(), snow};
        }
        if (found.is(Blocks.RED_SAND)) {
            return new BlockState[] {found, Blocks.TERRACOTTA.defaultBlockState(), snow};
        }
        // Grass keeps its snowy look.
        if (found.is(Blocks.GRASS_BLOCK) || found.is(Blocks.SNOW_BLOCK) || found.is(Blocks.PODZOL)
                || found.is(Blocks.MYCELIUM)) {
            return new BlockState[] {found, dirt, snow};
        }
        return new BlockState[] {Blocks.GRASS_BLOCK.defaultBlockState().setValue(SnowyBlock.SNOWY, cold), dirt, snow};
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
            BlockState there = level.getBlockState(pos.set(x, y, z));
            // A lamp's arm reaching over the road from the next chunk stays.
            if (!there.isAir() && !(there.getBlock() instanceof StreetLampBlock)) {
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
