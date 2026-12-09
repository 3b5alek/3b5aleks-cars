package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class FuelStationBlockEntity extends BlockEntity implements FuelStore {
    /** Eight cans, or one level 3 tank. */
    public static final int CAPACITY = 240000;

    private int stored;

    public FuelStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_STATION.get(), pos, state);
    }

    @Override
    public int stored() {
        return stored;
    }

    @Override
    public boolean isStation() {
        return true;
    }

    /** Minutes of plain driving held, for messages. */
    public int minutes() {
        return Math.round(stored / 1200.0F);
    }

    /** Returns how much fitted. */
    @Override
    public int add(int offered) {
        int used = Math.clamp(CAPACITY - stored, 0, offered);
        stored += used;
        setChanged();
        return used;
    }

    /** Returns how much came out. */
    public int take(int wanted) {
        int given = Math.clamp(wanted, 0, stored);
        stored -= given;
        setChanged();
        return given;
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
