package io.github._3b5alek.cars_3b5alek.fluid;

import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;

/** A block fluid can be piped into. Amounts are in millibuckets: 1000 is a bucket. */
public interface FluidPort {
    /**
     * Takes fluid arriving through the pipe on the given side of this block, and returns how much
     * fitted. A port may refuse a side or a fluid.
     */
    int receive(Fluid fluid, int amount, Direction face);
}
