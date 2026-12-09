package io.github._3b5alek.cars_3b5alek.fluid;

import io.github._3b5alek.cars_3b5alek.fuel.FuelPipeBlock;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;

/**
 * Moves fluid along pipes. A block that has fluid to give pushes it out of one face; it travels
 * through every connected pipe and goes into whatever accepts it. So the direction of a pipe is
 * always from where fluid is given to where it is taken, with nothing to set by hand.
 */
public final class FluidNet {
    /** Most pipes followed, so a loop or a huge network cannot slow the server. */
    private static final int MOST_PIPES = 128;

    private FluidNet() {
    }

    /** Pushes out of {@code face} of {@code from}; returns how much was taken. */
    public static int push(Level level, BlockPos from, Direction face, Fluid fluid, int amount) {
        BlockPos start = from.relative(face);
        if (!(level.getBlockState(start).getBlock() instanceof FuelPipeBlock)) {
            // Touching a machine directly needs no pipe.
            return level.getBlockEntity(start) instanceof FluidPort port
                    ? port.receive(fluid, amount, face.getOpposite()) : 0;
        }
        int left = amount;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(from);
        seen.add(start);
        queue.add(start);
        int pipes = 0;
        while (!queue.isEmpty() && left > 0) {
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
                } else {
                    BlockEntity entity = level.getBlockEntity(next);
                    if (entity instanceof FluidPort port) {
                        left -= port.receive(fluid, left, side.getOpposite());
                        if (left <= 0) {
                            break;
                        }
                    }
                }
            }
        }
        return amount - left;
    }
}
