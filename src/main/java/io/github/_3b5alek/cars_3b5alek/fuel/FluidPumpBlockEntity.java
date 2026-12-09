package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.fluid.FluidNet;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Takes one source block of oil or lava from the pool under it every four seconds. The pool does
 * not fill up again, so it runs out. What it holds goes to any pipe beside it.
 */
public class FluidPumpBlockEntity extends BlockEntity {
    private static final int TICKS_PER_BUCKET = 80;
    private static final int CAPACITY = 4000;
    /** How far down the tube reaches, and how far around the pool it looks for a source. */
    private static final int DEPTH = 40;
    private static final int AROUND = 4;

    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private boolean source;

    public FluidPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_PUMP.get(), pos, state);
    }

    public int amount() {
        return amount;
    }

    public boolean hasSource() {
        return source;
    }

    void tick(Level level, BlockPos pos) {
        long time = level.getGameTime();
        if (time % TICKS_PER_BUCKET == 0 && amount + 1000 <= CAPACITY) {
            BlockPos found = findSource(level, pos);
            source = found != null;
            if (found != null) {
                Fluid taken = level.getFluidState(found).getType();
                Fluid kind = taken.isSame(Fluids.LAVA) ? Fluids.LAVA : ModFluids.OIL.get();
                if (amount == 0 || kind == fluid) {
                    level.setBlock(found, Blocks.AIR.defaultBlockState(), 3);
                    fluid = kind;
                    amount += 1000;
                    setChanged();
                }
            }
        }
        if (amount > 0 && time % 20 == 0) {
            int moved = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                moved += FluidNet.push(level, pos, side, fluid, Math.min(amount - moved, 1000 - moved));
                if (moved >= 1000 || moved >= amount) {
                    break;
                }
            }
            if (moved > 0) {
                amount -= moved;
                if (amount == 0) {
                    fluid = Fluids.EMPTY;
                }
                setChanged();
            }
        }
    }

    private static boolean isPool(FluidState state) {
        return state.getType().isSame(ModFluids.OIL.get()) || state.getType().isSame(Fluids.LAVA);
    }

    /** Down the tube to the pool, then the nearest source block around the spot where it enters. */
    private static BlockPos findSource(Level level, BlockPos pump) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = 1; dy <= DEPTH; dy++) {
            at.set(pump.getX(), pump.getY() - dy, pump.getZ());
            BlockState state = level.getBlockState(at);
            if (isPool(state.getFluidState())) {
                return nearestSource(level, at.immutable());
            }
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                return null;
            }
        }
        return null;
    }

    private static BlockPos nearestSource(Level level, BlockPos entry) {
        BlockPos best = null;
        double closest = Double.MAX_VALUE;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y >= -3; y--) {
            for (int x = -AROUND; x <= AROUND; x++) {
                for (int z = -AROUND; z <= AROUND; z++) {
                    at.set(entry.getX() + x, entry.getY() + y, entry.getZ() + z);
                    FluidState state = level.getFluidState(at);
                    if (state.isSource() && isPool(state)) {
                        double distance = at.distSqr(entry);
                        if (distance < closest) {
                            closest = distance;
                            best = at.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Amount", amount);
        output.putString("Fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        amount = input.getIntOr("Amount", 0);
        fluid = BuiltInRegistries.FLUID.getOptional(Identifier.parse(input.getStringOr("Fluid", "minecraft:empty")))
                .orElse(Fluids.EMPTY);
    }
}
