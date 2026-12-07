package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Places a planned road: fills gaps below, clears the space above, then lays asphalt, sidewalk and curbs.
 * Where it crosses or meets asphalt that is already there, it leaves a junction: plain asphalt with no lines
 * or curbs, and never any sidewalk on top of the old road.
 */
public final class RoadBuilder {
    private static final int FILL_DEPTH = 16;
    private static final int CLEARANCE = 5;
    /** This close to an end that carries on from a road, lines are painted over what is there. */
    private static final double END_ZONE = 0.75;

    private RoadBuilder() {
    }

    /** False if any part of the road is outside the world, not loaded, or protected from this player. */
    public static boolean canBuild(ServerLevel level, @Nullable Player player, List<RoadCurve.Cell> cells) {
        for (RoadCurve.Cell cell : cells) {
            BlockPos pos = surface(cell);
            if (level.isOutsideBuildHeight(pos.getY() - 1) || level.isOutsideBuildHeight(pos.getY() + CLEARANCE)
                    || !level.isLoaded(pos) || (player != null && !level.mayInteract(player, pos))) {
                return false;
            }
        }
        return true;
    }

    /** @return how many blocks with something inside (chests and the like) were left standing in the way */
    public static int build(ServerLevel level, RoadCurve curve, List<RoadCurve.Cell> cells, String columns) {
        // Look at what is already there before anything changes.
        boolean carriesOnAtStart = carriesOn(level, curve, false);
        boolean carriesOnAtEnd = carriesOn(level, curve, true);
        Set<BlockPos> junction = new HashSet<>();
        Set<BlockPos> oldRoad = new HashSet<>();
        for (RoadCurve.Cell cell : cells) {
            if (!isAsphalt(level.getBlockState(surface(cell)))) {
                continue;
            }
            oldRoad.add(surface(cell));
            boolean joining = cell.s() <= END_ZONE && carriesOnAtStart
                    || cell.s() >= curve.length() - END_ZONE && carriesOnAtEnd;
            if (!joining) {
                junction.add(surface(cell));
            }
        }
        int kept = 0;
        for (RoadCurve.Cell cell : cells) {
            BlockPos pos = surface(cell);
            fillBelow(level, pos);
            for (int above = 1; above <= CLEARANCE; above++) {
                if (!clear(level, pos.above(above))) {
                    kept++;
                }
            }
        }
        // Asphalt first, so each sidewalk already sees the road beside it.
        for (RoadCurve.Cell cell : cells) {
            if (!cell.sidewalk()) {
                BlockPos pos = surface(cell);
                if (junction.contains(pos)) {
                    kept += place(level, pos, asphalt(cell, RoadLine.NONE));
                } else if (curve.isStraight()) {
                    kept += place(level, pos, asphalt(cell, line(cell.letter())));
                } else if (cell.shapes().length == 0) {
                    kept += place(level, pos, asphalt(cell, RoadLine.NONE));
                } else {
                    kept += curved(level, pos, ModBlocks.ASPHALT_CURVE.get(), cell);
                }
            }
        }
        for (RoadCurve.Cell cell : cells) {
            // A sidewalk never closes off a road that is already there.
            if (cell.sidewalk() && !oldRoad.contains(surface(cell))) {
                kept += curve.isStraight()
                        ? straightSidewalk(level, cell, columns)
                        : curved(level, surface(cell), ModBlocks.SIDEWALK_CURVE.get(), cell);
            }
        }
        return kept;
    }

    /**
     * Whether an old road merely ends where this one does. If asphalt or sidewalk also lies two blocks further
     * into the new road, the old one is being met from the side or overlapped, not carried on.
     */
    private static boolean carriesOn(ServerLevel level, RoadCurve curve, boolean atEnd) {
        double wanted = atEnd ? curve.length() - 2 : 2;
        for (RoadCurve.Sample sample : curve.samples()) {
            if (sample.s() >= wanted) {
                int y = Math.floorDiv(curve.surfaceQuarters(sample.s()) - 1, 4);
                BlockState state = level.getBlockState(BlockPos.containing(sample.x(), y, sample.z()));
                return !isAsphalt(state) && !(state.getBlock() instanceof SidewalkBlock
                        || state.getBlock() instanceof SidewalkLayerBlock
                        || state.getBlock() instanceof CurbBlock
                        || state.getBlock() instanceof RoadCurveBlock);
            }
        }
        return false;
    }

    /** Asphalt of any kind, including the curved block. */
    public static boolean isAsphalt(BlockState state) {
        return state.getBlock() instanceof AsphaltBlock
                || state.getBlock() instanceof RoadCurveBlock curve && !curve.isSidewalk();
    }

    /** The block that holds the road surface. */
    private static BlockPos surface(RoadCurve.Cell cell) {
        return new BlockPos(cell.x(), cell.y(), cell.z());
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

    /** Our own curve blocks hold data but may be built over; chests and unbreakable blocks may not. */
    private static boolean removable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof RoadCurveBlock
                || level.getBlockEntity(pos) == null && state.getDestroySpeed(level, pos) >= 0;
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

    private static int place(ServerLevel level, BlockPos pos, BlockState state) {
        if (!removable(level, pos)) {
            return 1;
        }
        level.setBlock(pos, state, Block.UPDATE_ALL);
        return 0;
    }

    private static int curved(ServerLevel level, BlockPos pos, RoadCurveBlock block, RoadCurve.Cell cell) {
        int layers = cell.layers() == 0 ? 4 : cell.layers();
        if (place(level, pos, block.defaultBlockState().setValue(RoadCurveBlock.LAYERS, layers)) != 0) {
            return 1;
        }
        if (level.getBlockEntity(pos) instanceof RoadCurveBlockEntity entity) {
            entity.set(cell);
        }
        return 0;
    }

    private static RoadLine line(char letter) {
        return switch (letter) {
            case 'y' -> RoadLine.CENTRE_DASHED;
            case 'Y' -> RoadLine.CENTRE_SOLID;
            case 'd' -> RoadLine.LANE_DASHED;
            case 'e' -> RoadLine.EDGE_SOLID;
            default -> RoadLine.NONE;
        };
    }

    private static BlockState asphalt(RoadCurve.Cell cell, RoadLine line) {
        BlockState state = cell.layers() == 0
                ? ModBlocks.ASPHALT.get().defaultBlockState()
                : ModBlocks.ASPHALT_LAYER.get().defaultBlockState().setValue(AsphaltLayerBlock.LAYERS, cell.layers());
        boolean eastWest = Direction.fromYRot(cell.heading()).getAxis() == Direction.Axis.X;
        return state.setValue(RoadLine.PROPERTY, line)
                .setValue(AsphaltBlock.FACING, eastWest ? Direction.EAST : Direction.NORTH);
    }

    private static int straightSidewalk(ServerLevel level, RoadCurve.Cell cell, String columns) {
        BlockPos pos = surface(cell);
        int layers = cell.layers();
        int column = Math.floorDiv(cell.offset() + RoadCurve.UNITS / 2, RoadCurve.UNITS) + columns.length() / 2;
        int curbSide = RoadType.curbSide(columns, column);
        BlockState curb = null;
        if (curbSide != 0) {
            // Right of travel is a quarter turn clockwise from forward.
            Direction forward = Direction.fromYRot(cell.heading());
            Direction towardsRoad = curbSide > 0 ? forward.getClockWise() : forward.getCounterClockWise();
            curb = ModBlocks.CURB.get().defaultBlockState()
                    .setValue(CurbBlock.FACING, towardsRoad)
                    .setValue(CurbBlock.BASE, layers);
        }
        if (layers != 0) {
            // On a slope the curb holds the sidewalk layers itself.
            return place(level, pos, curb != null ? curb
                    : ModBlocks.SIDEWALK_LAYER.get().defaultBlockState().setValue(SidewalkLayerBlock.LAYERS, layers));
        }
        int kept = place(level, pos, ModBlocks.SIDEWALK.get().defaultBlockState()
                .setValue(RoadSide.PROPERTY, RoadSide.around(level, pos)));
        return curb == null ? kept : kept + place(level, pos.above(), curb);
    }
}
