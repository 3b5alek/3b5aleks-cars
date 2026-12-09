package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.fluid.Tank;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

/** The station's own tank: 20 buckets, filled through its back, by bucket, or from cans. */
public class FuelStationBlockEntity extends BlockEntity {
    /** Millibuckets: twenty buckets. */
    public static final int CAPACITY = 20000;
    /** One millibucket is this many units of fuel (a bucket is ten minutes of driving). */
    private static final int UNITS = 12;

    private final Tank tank = new Tank(CAPACITY, f -> f.isSame(ModFluids.FUEL.get()), this::changed);
    private final ResourceHandler<FluidResource> inlet = tank.view(true, false);

    public FuelStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_STATION.get(), pos, state);
    }

    /** Only the back takes a pipe. */
    public @Nullable ResourceHandler<FluidResource> handler(@Nullable Direction side) {
        return side != null && side == getBlockState().getValue(MachineBlock.FACING).getOpposite() ? inlet : null;
    }

    /** Fuel held, in the cars' units. */
    public int stored() {
        return tank.amount() * UNITS;
    }

    /** Minutes of plain driving held, for messages. */
    public int minutes() {
        return Math.round(tank.amount() / 100.0F);
    }

    /** Millibuckets in, from a bucket; returns how much fitted. */
    public int addMilli(int amount) {
        return tank.add(ModFluids.FUEL.get(), amount);
    }

    /** Units of fuel in (from a can); returns how many fitted. */
    public int add(int units) {
        return tank.add(ModFluids.FUEL.get(), units / UNITS) * UNITS;
    }

    /** Units out; returns how many came. */
    public int take(int units) {
        return tank.remove(units / UNITS) * UNITS;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            int shown = Math.min(4, (int) Math.ceil(tank.amount() * 4.0 / CAPACITY));
            BlockState now = getBlockState();
            if (now.hasProperty(FuelStationBlock.LEVEL) && now.getValue(FuelStationBlock.LEVEL) != shown) {
                level.setBlock(worldPosition, now.setValue(FuelStationBlock.LEVEL, shown), 3);
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.serialize(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tank.deserialize(input);
    }
}
