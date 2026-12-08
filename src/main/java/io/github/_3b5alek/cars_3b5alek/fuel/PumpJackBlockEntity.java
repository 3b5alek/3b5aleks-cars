package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class PumpJackBlockEntity extends BlockEntity {
    /** A minute a canful, and it holds this many. */
    public static final int TICKS_PER_CAN = 1200;
    public static final int MOST_CANS = 8;
    /** How far to the side a deposit may be and still be reached. */
    private static final int REACH = 5;

    private int progress;
    private int cans;
    /** Blocks down to oil; -1 for none, -2 for not looked yet. */
    private int depth = -2;
    private int wait;

    public PumpJackBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PUMP_JACK.get(), pos, state);
    }

    public int cans() {
        return cans;
    }

    public int depth() {
        if (depth == -2 && level != null) {
            depth = findOil(level, worldPosition);
        }
        return depth;
    }

    public boolean takeCan() {
        if (cans == 0) {
            return false;
        }
        cans--;
        setChanged();
        return true;
    }

    void tick(Level level, BlockPos pos) {
        // Looking is costly, so only every half minute: the deposit may have been mined away.
        if (wait-- <= 0) {
            wait = TICKS_PER_CAN;
            depth = findOil(level, pos);
        }
        if (depth >= 0 && cans < MOST_CANS && ++progress >= TICKS_PER_CAN) {
            progress = 0;
            cans++;
            setChanged();
        }
    }

    private static int findOil(Level level, BlockPos from) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = from.getY() - 1; y >= level.getMinY(); y--) {
            for (int x = -REACH; x <= REACH; x++) {
                for (int z = -REACH; z <= REACH; z++) {
                    if (level.getBlockState(at.set(from.getX() + x, y, from.getZ() + z))
                            .is(ModBlocks.OIL_DEPOSIT.get())) {
                        return from.getY() - y;
                    }
                }
            }
        }
        return -1;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Cans", cans);
        output.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        cans = input.getIntOr("Cans", 0);
        progress = input.getIntOr("Progress", 0);
    }
}
