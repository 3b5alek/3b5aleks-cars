package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class FuelTankBlockEntity extends BlockEntity implements FuelStore {
    /** Four times a station's tank. */
    public static final int CAPACITY = 4 * FuelStationBlockEntity.CAPACITY;
    private static final int FLOW = 6000;

    private int stored;

    public FuelTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_TANK.get(), pos, state);
    }

    @Override
    public int stored() {
        return stored;
    }

    @Override
    public boolean isStation() {
        return false;
    }

    public int minutes() {
        return Math.round(stored / 1200.0F);
    }

    public int percent() {
        return (int) (100L * stored / CAPACITY);
    }

    @Override
    public int add(int offered) {
        int used = Math.clamp(CAPACITY - stored, 0, offered);
        stored += used;
        setChanged();
        return used;
    }

    /** Once a second, tops up the stations it is joined to. */
    void tick(Level level, BlockPos pos) {
        if (stored <= 0 || level.getGameTime() % 20 != 0) {
            return;
        }
        int offer = Math.min(stored, FLOW);
        for (FuelStore store : FuelNet.reach(level, pos)) {
            if (store.isStation()) {
                offer -= store.add(offer);
                if (offer <= 0) {
                    break;
                }
            }
        }
        int sent = Math.min(stored, FLOW) - offer;
        if (sent > 0) {
            stored -= sent;
            setChanged();
        }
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
