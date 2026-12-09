package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.fluid.FluidPort;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class FuelStationBlockEntity extends BlockEntity implements FluidPort {
    /** Eight cans, or one level 3 tank. */
    public static final int CAPACITY = 240000;

    private int stored;

    public FuelStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_STATION.get(), pos, state);
    }

    public int stored() {
        return stored;
    }

    /** Minutes of plain driving held, for messages. */
    public int minutes() {
        return Math.round(stored / 1200.0F);
    }

    /** Returns how much fitted, in the station's own units (a bucket is 12000: ten minutes). */
    public int add(int offered) {
        int used = Math.clamp(CAPACITY - stored, 0, offered);
        stored += used;
        changed();
        return used;
    }

    @Override
    public int receive(Fluid fluid, int amount, Direction face) {
        return fluid.isSame(ModFluids.FUEL.get()) ? add(amount * 12) / 12 : 0;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            int shown = Math.min(4, (int) Math.ceil(stored * 4.0 / CAPACITY));
            BlockState now = getBlockState();
            if (now.hasProperty(FuelStationBlock.LEVEL) && now.getValue(FuelStationBlock.LEVEL) != shown) {
                level.setBlock(worldPosition, now.setValue(FuelStationBlock.LEVEL, shown), 3);
            }
        }
    }

    /** Returns how much came out. */
    public int take(int wanted) {
        int given = Math.clamp(wanted, 0, stored);
        stored -= given;
        changed();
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
