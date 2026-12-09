package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Makes fuel from the oil below it, a little every few seconds, and sends it down its pipes. */
public class FuelMachineBlockEntity extends BlockEntity {
    /** A minute of pumping gives one crude can's worth of fuel; it holds eight such. */
    private static final int TICKS_PER_MINUTE = 1200;
    private static final int STEP = 100;
    private static final int CAPACITY = 240000;
    /** Most sent down the pipes each second. */
    private static final int FLOW = 6000;
    /** How far to the side a deposit may be and still be reached. */
    private static final int REACH = 5;

    private int stored;
    private boolean oil;
    private int look;

    public FuelMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_MACHINE.get(), pos, state);
    }

    public boolean hasOil() {
        return oil;
    }

    public int minutes() {
        return Math.round(stored / 1200.0F);
    }

    public int room() {
        return CAPACITY - stored;
    }

    public int add(int offered) {
        int used = Math.clamp(room(), 0, offered);
        stored += used;
        setChanged();
        return used;
    }

    public int take(int wanted) {
        int given = Math.clamp(wanted, 0, stored);
        stored -= given;
        setChanged();
        return given;
    }

    void tick(Level level, BlockPos pos) {
        long time = level.getGameTime();
        // Looking is costly, so only now and then: the deposit may have been mined away.
        if (look-- <= 0) {
            look = TICKS_PER_MINUTE / 2;
            oil = findOil(level, pos);
        }
        if (oil && time % STEP == 0 && stored < CAPACITY) {
            add(FuelStatsLoader.current().crudeYield() * STEP / TICKS_PER_MINUTE);
        }
        if (stored > 0 && time % 20 == 0) {
            int offer = Math.min(stored, FLOW);
            for (FuelStore store : FuelNet.reach(level, pos)) {
                offer -= store.add(offer);
                if (offer <= 0) {
                    break;
                }
            }
            int sent = Math.min(stored, FLOW) - offer;
            if (sent > 0) {
                stored -= sent;
                setChanged();
            }
        }
    }

    private static boolean findOil(Level level, BlockPos from) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = from.getY() - 1; y >= level.getMinY(); y--) {
            for (int x = -REACH; x <= REACH; x++) {
                for (int z = -REACH; z <= REACH; z++) {
                    if (level.getBlockState(at.set(from.getX() + x, y, from.getZ() + z))
                            .is(ModBlocks.OIL_DEPOSIT.get())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Fuel", stored);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        stored = input.getIntOr("Fuel", 0);
    }
}
