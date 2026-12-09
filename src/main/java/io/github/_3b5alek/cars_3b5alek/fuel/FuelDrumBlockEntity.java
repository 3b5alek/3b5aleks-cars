package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.fluid.FluidNet;
import io.github._3b5alek.cars_3b5alek.fluid.FluidPort;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class FuelDrumBlockEntity extends BlockEntity implements FluidPort {
    /** Eight buckets. */
    public static final int CAPACITY = 8000;

    private int amount;

    public FuelDrumBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_DRUM.get(), pos, state);
    }

    public int amount() {
        return amount;
    }

    public int add(int offered) {
        int used = Math.clamp(CAPACITY - amount, 0, offered);
        amount += used;
        setChanged();
        return used;
    }

    public int take(int wanted) {
        int given = Math.clamp(wanted, 0, amount);
        amount -= given;
        setChanged();
        return given;
    }

    @Override
    public int receive(Fluid fluid, int offered, Direction face) {
        Direction back = getBlockState().getValue(MachineBlock.FACING).getOpposite();
        return face == back || !fluid.isSame(ModFluids.FUEL.get()) ? 0 : add(offered);
    }

    void tick(Level level, BlockPos pos) {
        if (amount > 0 && level.getGameTime() % 20 == 0) {
            Direction back = getBlockState().getValue(MachineBlock.FACING).getOpposite();
            int moved = FluidNet.push(level, pos, back, ModFluids.FUEL.get(), Math.min(amount, 1000));
            if (moved > 0) {
                amount -= moved;
                setChanged();
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Amount", amount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        amount = input.getIntOr("Amount", 0);
    }
}
