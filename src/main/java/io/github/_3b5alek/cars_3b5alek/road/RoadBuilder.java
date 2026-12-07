package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Places a planned road: fills gaps below, clears the space above, then lays asphalt, sidewalk and curbs. */
public final class RoadBuilder {
    private static final int FILL_DEPTH = 16;
    private static final int CLEARANCE = 5;

    private RoadBuilder() {
    }

    /** False if any part of the road is outside the world, not loaded, or protected from this player. */
    public static boolean canBuild(ServerLevel level, @Nullable Player player, RoadPlan plan, String columns) {
        for (int along = 0; along < plan.length(); along++) {
            for (int column = 0; column < columns.length(); column++) {
                BlockPos pos = surface(plan, columns, along, column);
                if (level.isOutsideBuildHeight(pos.getY() - 1) || level.isOutsideBuildHeight(pos.getY() + CLEARANCE)
                        || !level.isLoaded(pos) || (player != null && !level.mayInteract(player, pos))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** @return how many blocks with something inside (chests and the like) were left standing in the way */
    public static int build(ServerLevel level, RoadPlan plan, String columns) {
        int kept = 0;
        for (int along = 0; along < plan.length(); along++) {
            for (int column = 0; column < columns.length(); column++) {
                BlockPos pos = surface(plan, columns, along, column);
                fillBelow(level, pos);
                for (int above = 1; above <= CLEARANCE; above++) {
                    if (!clear(level, pos.above(above))) {
                        kept++;
                    }
                }
            }
        }
        // Asphalt first, so each sidewalk already sees the road beside it.
        for (int along = 0; along < plan.length(); along++) {
            for (int column = 0; column < columns.length(); column++) {
                if (columns.charAt(column) != 's') {
                    kept += place(level, surface(plan, columns, along, column),
                            asphalt(plan, columns.charAt(column), layers(plan, along)));
                }
            }
        }
        for (int along = 0; along < plan.length(); along++) {
            for (int column = 0; column < columns.length(); column++) {
                if (columns.charAt(column) == 's') {
                    kept += sidewalk(level, plan, columns, along, column);
                }
            }
        }
        return kept;
    }

    /** The block that holds the road surface in this column. */
    private static BlockPos surface(RoadPlan plan, String columns, int along, int column) {
        int side = column - columns.length() / 2;
        int quarters = plan.surfaceQuarters(along);
        int y = Math.floorDiv(quarters - 1, 4);
        return new BlockPos(plan.x(along, side), y, plan.z(along, side));
    }

    /** 0 for a full block, otherwise how many quarter layers the surface block has. */
    private static int layers(RoadPlan plan, int along) {
        return Math.floorMod(plan.surfaceQuarters(along), 4);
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

    private static int place(ServerLevel level, BlockPos pos, BlockState state) {
        if (!removable(level, pos)) {
            return 1;
        }
        level.setBlock(pos, state, Block.UPDATE_ALL);
        return 0;
    }

    private static BlockState asphalt(RoadPlan plan, char letter, int layers) {
        RoadLine line = switch (letter) {
            case 'y' -> RoadLine.CENTRE_DASHED;
            case 'Y' -> RoadLine.CENTRE_SOLID;
            case 'd' -> RoadLine.LANE_DASHED;
            case 'e' -> RoadLine.EDGE_SOLID;
            default -> RoadLine.NONE;
        };
        BlockState state = layers == 0
                ? ModBlocks.ASPHALT.get().defaultBlockState()
                : ModBlocks.ASPHALT_LAYER.get().defaultBlockState().setValue(AsphaltLayerBlock.LAYERS, layers);
        return state.setValue(RoadLine.PROPERTY, line)
                .setValue(AsphaltBlock.FACING, plan.forwardX() != 0 ? Direction.EAST : Direction.NORTH);
    }

    private static int sidewalk(ServerLevel level, RoadPlan plan, String columns, int along, int column) {
        BlockPos pos = surface(plan, columns, along, column);
        int layers = layers(plan, along);
        int curbSide = RoadType.curbSide(columns, column);
        BlockState curb = null;
        if (curbSide != 0) {
            // Right of travel is a quarter turn clockwise from forward.
            Direction forward = Direction.getNearest(plan.forwardX(), 0, plan.forwardZ(), Direction.NORTH);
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
