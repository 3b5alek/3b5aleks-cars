package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Places a planned road: fills gaps below, clears the space above, then lays asphalt, sidewalk and curbs.
 * What goes where, including at junctions, is decided by {@link RoadRaster}.
 */
public final class RoadBuilder {
    private static final int FILL_DEPTH = 16;
    private static final int CLEARANCE = 5;

    private RoadBuilder() {
    }

    /** False if any part of the road is outside the world, not loaded, or protected from this player. */
    public static boolean canBuild(ServerLevel level, @Nullable Player player, List<RoadCurve.Cell> cells) {
        for (RoadCurve.Cell cell : cells) {
            BlockPos pos = new BlockPos(cell.x(), Math.floorDiv(cell.quarters() - 1, 4), cell.z());
            if (level.isOutsideBuildHeight(pos.getY() - 1) || level.isOutsideBuildHeight(pos.getY() + CLEARANCE)
                    || !level.isLoaded(pos) || (player != null && !level.mayInteract(player, pos))) {
                return false;
            }
        }
        return true;
    }

    /** @return how many blocks with something inside (chests and the like) were left standing in the way */
    public static int build(ServerLevel level, RoadCurve curve, List<RoadCurve.Cell> cells, String columns) {
        // Read everything that is there and decide the finished result before changing any block.
        Map<StrokePath.Cell, RoadRaster.Column> old = survey(level, cells);
        Map<StrokePath.Cell, RoadRaster.Result> finished = plan(level, curve, cells, columns, old);

        int kept = 0;
        for (Map.Entry<StrokePath.Cell, RoadRaster.Result> entry : finished.entrySet()) {
            if (entry.getValue().added()) {
                BlockPos pos = surface(entry.getKey(), entry.getValue().column());
                fillBelow(level, pos);
                for (int above = 1; above <= CLEARANCE; above++) {
                    if (!clear(level, pos.above(above))) {
                        kept++;
                    }
                }
            }
        }
        for (Map.Entry<StrokePath.Cell, RoadRaster.Result> entry : finished.entrySet()) {
            RoadRaster.Result result = entry.getValue();
            // Old neighbours are only touched if their sidewalk may need a different curb, or was paved over.
            if (result.added() || result.column().kind() == RoadRaster.Kind.SIDEWALK
                    || old.get(entry.getKey()).kind() != result.column().kind()) {
                kept += write(level, surface(entry.getKey(), result.column()), result);
            }
        }
        return kept;
    }

    /** The road surfaces already in and around the footprint of a new road. */
    private static Map<StrokePath.Cell, RoadRaster.Column> survey(BlockGetter level, List<RoadCurve.Cell> cells) {
        Map<StrokePath.Cell, RoadRaster.Column> old = new LinkedHashMap<>();
        RoadRaster.region(cells).forEach((at, quarters) -> {
            RoadRaster.Column column = read(level, at.x(), Math.floorDiv(quarters - 1, 4), at.z());
            if (column != null) {
                old.put(at, column);
            }
        });
        return old;
    }

    /** What building this road would leave behind. Changes nothing, so the client uses it for the preview. */
    public static Map<StrokePath.Cell, RoadRaster.Result> plan(BlockGetter level, RoadCurve curve,
            List<RoadCurve.Cell> cells, String columns) {
        return plan(level, curve, cells, columns, survey(level, cells));
    }

    private static Map<StrokePath.Cell, RoadRaster.Result> plan(BlockGetter level, RoadCurve curve,
            List<RoadCurve.Cell> cells, String columns, Map<StrokePath.Cell, RoadRaster.Column> old) {
        return RoadRaster.merge(curve, cells, columns, old,
                carriesOn(level, curve, false), carriesOn(level, curve, true));
    }

    /** The block that holds the surface of this column. */
    private static BlockPos surface(StrokePath.Cell at, RoadRaster.Column column) {
        return new BlockPos(at.x(), Math.floorDiv(column.quarters() - 1, 4), at.z());
    }

    /** The road surface in this column at about this height, or null. */
    private static RoadRaster.@Nullable Column read(BlockGetter level, int x, int y, int z) {
        for (int dy : new int[] {0, -1, 1}) {
            BlockState state = level.getBlockState(new BlockPos(x, y + dy, z));
            int bottom = (y + dy) * 4;
            if (state.getBlock() instanceof AsphaltBlock) {
                int quarters = state.getBlock() instanceof AsphaltLayerBlock
                        ? state.getValue(AsphaltLayerBlock.LAYERS) : 4;
                return new RoadRaster.Column(RoadRaster.Kind.ASPHALT, bottom + quarters, line(state));
            }
            int quarters = state.getBlock() instanceof SidewalkBlock ? 4
                    : state.getBlock() instanceof SidewalkLayerBlock ? state.getValue(SidewalkLayerBlock.LAYERS)
                    : state.getBlock() instanceof CurbBlock ? state.getValue(CurbBlock.BASE) : 0;
            if (quarters > 0) {
                return new RoadRaster.Column(RoadRaster.Kind.SIDEWALK, bottom + quarters, null);
            }
        }
        return null;
    }

    private static RoadRaster.@Nullable Line line(BlockState state) {
        char letter = switch (state.getValue(RoadLine.PROPERTY)) {
            case CENTRE_DASHED -> 'y';
            case CENTRE_SOLID -> 'Y';
            case LANE_DASHED -> 'd';
            case EDGE_SOLID -> 'e';
            default -> 0;
        };
        return letter == 0 ? null : new RoadRaster.Line(letter, state.getValue(RoadShape.PROPERTY),
                AsphaltBlock.quarterTurns(state.getValue(AsphaltBlock.FACING)));
    }

    /**
     * Whether an old road merely ends where this one does. If asphalt or sidewalk also lies two blocks further
     * into the new road, the old one is being met from the side or overlapped, not carried on.
     */
    private static boolean carriesOn(BlockGetter level, RoadCurve curve, boolean atEnd) {
        double wanted = atEnd ? curve.length() - 2 : 2;
        for (RoadCurve.Sample sample : curve.samples()) {
            if (sample.s() >= wanted) {
                int y = Math.floorDiv(curve.surfaceQuarters(sample.s()) - 1, 4);
                BlockState state = level.getBlockState(BlockPos.containing(sample.x(), y, sample.z()));
                return !isAsphalt(state) && !(state.getBlock() instanceof SidewalkBlock
                        || state.getBlock() instanceof SidewalkLayerBlock
                        || state.getBlock() instanceof CurbBlock);
            }
        }
        return false;
    }

    /** Asphalt of any kind. */
    public static boolean isAsphalt(BlockState state) {
        return state.getBlock() instanceof AsphaltBlock;
    }

    private static void fillBelow(ServerLevel level, BlockPos surface) {
        for (int depth = 1; depth <= FILL_DEPTH; depth++) {
            BlockPos pos = surface.below(depth);
            if (level.isOutsideBuildHeight(pos.getY()) || !level.getBlockState(pos).canBeReplaced()) {
                return;
            }
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /** Chests and other blocks holding data, and unbreakable blocks, are left alone. */
    private static boolean removable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return level.getBlockEntity(pos) == null && state.getDestroySpeed(level, pos) >= 0;
    }

    /** Empties one block. False if it holds something and was left alone. */
    private static boolean clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).isAir()) {
            return true;
        }
        if (!removable(level, pos)) {
            return false;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        return true;
    }

    /** Writes without telling the neighbours, so finished shapes are not recalculated half-way through. */
    private static int place(ServerLevel level, BlockPos pos, BlockState state) {
        if (!removable(level, pos)) {
            return 1;
        }
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return 0;
    }

    private static int write(ServerLevel level, BlockPos pos, RoadRaster.Result result) {
        int layers = Math.floorMod(result.column().quarters(), 4);
        boolean curbAbove = level.getBlockState(pos.above()).getBlock() instanceof CurbBlock;
        if (result.column().kind() == RoadRaster.Kind.ASPHALT) {
            if (curbAbove) {
                place(level, pos.above(), Blocks.AIR.defaultBlockState());
            }
            return place(level, pos, asphalt(layers, result.column().line()));
        }

        BlockState[] sidewalk = sidewalk(layers, result.curbSides());
        BlockState curb = sidewalk[1];
        int kept = place(level, pos, sidewalk[0]);
        if (layers != 0) {
            return kept;
        }
        if (curb != null && (curbAbove || level.getBlockState(pos.above()).isAir())) {
            kept += place(level, pos.above(), curb);
        } else if (curb == null && curbAbove) {
            place(level, pos.above(), Blocks.AIR.defaultBlockState());
        }
        return kept;
    }

    /**
     * The blocks of one column of sidewalk.
     *
     * @param curbSides which sides touch asphalt, as in {@link RoadRaster}
     * @return the surface block, and the curb standing on it or null
     */
    public static BlockState[] sidewalk(int layers, int curbSides) {
        RoadSide road = RoadSide.of(sides(curbSides));
        BlockState curb = road.facing() == null ? null : ModBlocks.CURB.get().defaultBlockState()
                .setValue(CurbBlock.FACING, road.facing())
                // Cut corners exist only on full-height sidewalk.
                .setValue(CurbBlock.CORNER, road.isCorner() && layers == 0)
                .setValue(CurbBlock.BASE, layers);
        if (layers != 0) {
            // On a slope the curb holds the sidewalk layers itself.
            return new BlockState[] {curb != null ? curb
                    : ModBlocks.SIDEWALK_LAYER.get().defaultBlockState().setValue(SidewalkLayerBlock.LAYERS, layers),
                    null};
        }
        return new BlockState[] {ModBlocks.SIDEWALK.get().defaultBlockState().setValue(RoadSide.PROPERTY, road), curb};
    }

    private static Set<Direction> sides(int mask) {
        Set<Direction> sides = EnumSet.noneOf(Direction.class);
        if ((mask & RoadRaster.NORTH) != 0) {
            sides.add(Direction.NORTH);
        }
        if ((mask & RoadRaster.EAST) != 0) {
            sides.add(Direction.EAST);
        }
        if ((mask & RoadRaster.SOUTH) != 0) {
            sides.add(Direction.SOUTH);
        }
        if ((mask & RoadRaster.WEST) != 0) {
            sides.add(Direction.WEST);
        }
        return sides;
    }

    public static BlockState asphalt(int layers, RoadRaster.@Nullable Line line) {
        BlockState state = layers == 0
                ? ModBlocks.ASPHALT.get().defaultBlockState()
                : ModBlocks.ASPHALT_LAYER.get().defaultBlockState().setValue(AsphaltLayerBlock.LAYERS, layers);
        if (line == null) {
            return state;
        }
        RoadLine paint = switch (line.letter()) {
            case 'y' -> RoadLine.CENTRE_DASHED;
            case 'Y' -> RoadLine.CENTRE_SOLID;
            case 'd' -> RoadLine.LANE_DASHED;
            default -> RoadLine.EDGE_SOLID;
        };
        return state.setValue(RoadLine.PROPERTY, paint)
                .setValue(RoadShape.PROPERTY, line.shape())
                .setValue(AsphaltBlock.FACING, AsphaltBlock.facing(line.quarterTurns()));
    }
}
