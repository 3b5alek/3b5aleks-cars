package io.github._3b5alek.cars_3b5alek.fuel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Finds what a machine or tank is joined to: neighbours, and anything along connected pipes. */
final class FuelNet {
    /** Most pipes followed, so a loop or a huge network cannot slow the server. */
    private static final int MOST_PIPES = 96;

    private FuelNet() {
    }

    static List<FuelStore> reach(Level level, BlockPos from) {
        List<FuelStore> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(from);
        queue.add(from);
        int pipes = 0;
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (!seen.add(next)) {
                    continue;
                }
                if (level.getBlockState(next).getBlock() instanceof FuelPipeBlock) {
                    if (pipes++ < MOST_PIPES) {
                        queue.add(next);
                    }
                } else if (at.equals(from) || level.getBlockState(at).getBlock() instanceof FuelPipeBlock) {
                    BlockEntity entity = level.getBlockEntity(next);
                    if (entity instanceof FuelStore store) {
                        found.add(store);
                    }
                }
            }
        }
        return found;
    }
}
