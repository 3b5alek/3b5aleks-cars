package io.github._3b5alek.cars_3b5alek.fluid;

import io.github._3b5alek.cars_3b5alek.fuel.FuelPipeBlock;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Moves fluid along pipes to whatever takes it. A block with fluid to give pushes it out of one
 * face; it travels through every connected pipe into any block that offers a fluid handler on the
 * face the pipe touches, the same handler other mods' blocks offer. So pipes need no direction set
 * by hand: fluid goes from where it is given to where it is taken.
 */
public final class FluidNet {
    /** Most pipes followed, so a loop or a huge network cannot slow the server. */
    private static final int MOST_PIPES = 512;

    private FluidNet() {
    }

    /** Fluid handler of the block at pos, on the face that touches a neighbour; null if none. */
    public static ResourceHandler<FluidResource> handlerAt(Level level, BlockPos pos, Direction face) {
        return level.getCapability(Capabilities.Fluid.BLOCK, pos, face);
    }

    /**
     * Pushes out of {@code face} of {@code from}. With {@code simulate} nothing moves and the result
     * says how much would. Returns how much was (or would be) taken.
     */
    public static int push(Level level, BlockPos from, Direction face, Fluid fluid, int amount, boolean simulate) {
        return push(level, from, face, fluid, amount, simulate, pos -> true);
    }

    /** As above, but only into blocks {@code into} accepts (a tank skips other tanks, so tanks never pass fluid around). */
    public static int push(Level level, BlockPos from, Direction face, Fluid fluid, int amount, boolean simulate,
            java.util.function.Predicate<BlockPos> into) {
        BlockPos start = from.relative(face);
        FluidResource resource = FluidResource.of(fluid);
        if (!(level.getBlockState(start).getBlock() instanceof FuelPipeBlock)) {
            return into.test(start) ? give(level, start, face.getOpposite(), resource, amount, simulate) : 0;
        }
        int left = amount;
        Set<BlockPos> seen = new HashSet<>();
        // Which pipe each pipe was reached from, to light up the way the fluid went.
        java.util.Map<BlockPos, BlockPos> cameFrom = new java.util.HashMap<>();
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
                        cameFrom.put(next, at);
                        queue.add(next);
                    }
                } else if (into.test(next)) {
                    int given = give(level, next, side.getOpposite(), resource, left, simulate);
                    left -= given;
                    if (given > 0 && !simulate) {
                        for (BlockPos pipe = at; pipe != null; pipe = cameFrom.get(pipe)) {
                            FuelPipeBlock.showFlow(level, pipe, fluid);
                        }
                    }
                    if (left <= 0) {
                        break;
                    }
                }
            }
        }
        return amount - left;
    }

    private static int give(Level level, BlockPos pos, Direction face, FluidResource resource, int amount,
            boolean simulate) {
        ResourceHandler<FluidResource> handler = handlerAt(level, pos, face);
        if (handler == null) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int used = handler.insert(resource, amount, transaction);
            if (!simulate) {
                transaction.commit();
            }
            return used;
        }
    }
}
