package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fluid.FluidNet;
import io.github._3b5alek.cars_3b5alek.fluid.Tank;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.List;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

/**
 * Four slots: an oil bucket, a lava bucket, empty buckets and the fuel bucket that comes out. Three
 * inner tanks hold oil, lava and fuel in millibuckets. Every second it uses 50 oil and 5 lava for 50
 * fuel, so a bucket of fuel takes twenty seconds and a tenth of a bucket of lava.
 */
public class FuelRefineryBlockEntity extends BaseContainerBlockEntity {
    public static final int OIL_SLOT = 0;
    public static final int LAVA_SLOT = 1;
    public static final int EMPTY_SLOT = 2;
    public static final int FUEL_SLOT = 3;
    public static final int SLOTS = 4;
    public static final int OIL_MAX = 4000;
    public static final int LAVA_MAX = 2000;
    public static final int FUEL_MAX = 4000;

    private static final int OIL_USE = 50;
    private static final int LAVA_USE = 5;
    private static final int STEP = 20;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final Tank oil = new Tank(OIL_MAX, f -> f.isSame(ModFluids.OIL.get()), this::setChanged);
    private final Tank lava = new Tank(LAVA_MAX, f -> f.isSame(Fluids.LAVA), this::setChanged);
    private final Tank fuel = new Tank(FUEL_MAX, f -> f.isSame(ModFluids.FUEL.get()), this::setChanged);
    private final ResourceHandler<FluidResource> inlets =
            Tank.group(List.of(oil.view(true, false), lava.view(true, false)));
    private final ResourceHandler<FluidResource> outlet = fuel.view(false, true);
    private int progress;

    /** For the screen: oil, lava, fuel and progress. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> oil.amount();
                case 1 -> lava.amount();
                case 2 -> fuel.amount();
                default -> progress * 100 / STEP;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public FuelRefineryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_REFINERY.get(), pos, state);
    }

    public static boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case OIL_SLOT -> stack.is(ModItems.OIL_BUCKET.get());
            case LAVA_SLOT -> stack.is(Items.LAVA_BUCKET);
            case EMPTY_SLOT -> stack.is(Items.BUCKET);
            default -> false;
        };
    }

    /** Oil and lava come in through the two sides, left and right of the front; fuel leaves from the back. */
    public @Nullable ResourceHandler<FluidResource> handler(@Nullable Direction side) {
        if (side == null) {
            return null;
        }
        Direction front = getBlockState().getValue(MachineBlock.FACING);
        if (side == front.getClockWise() || side == front.getCounterClockWise()) {
            return inlets;
        }
        return side == front.getOpposite() ? outlet : null;
    }

    void tick(Level level, BlockPos pos, long time) {
        emptyBucket(OIL_SLOT, oil, ModFluids.OIL.get());
        emptyBucket(LAVA_SLOT, lava, Fluids.LAVA);
        if (oil.amount() >= OIL_USE && lava.amount() >= LAVA_USE && fuel.amount() + OIL_USE <= FUEL_MAX) {
            if (++progress >= STEP) {
                progress = 0;
                oil.remove(OIL_USE);
                lava.remove(LAVA_USE);
                fuel.add(ModFluids.FUEL.get(), OIL_USE);
            }
        } else {
            progress = 0;
        }
        if (fuel.amount() >= 1000 && items.get(FUEL_SLOT).isEmpty() && items.get(EMPTY_SLOT).is(Items.BUCKET)) {
            items.get(EMPTY_SLOT).shrink(1);
            items.set(FUEL_SLOT, new ItemStack(ModItems.FUEL_BUCKET.get()));
            fuel.remove(1000);
        }
        if (fuel.amount() > 0 && time % 4 == 0) {
            Direction back = getBlockState().getValue(MachineBlock.FACING).getOpposite();
            int moved = FluidNet.push(level, pos, back, ModFluids.FUEL.get(), Math.min(fuel.amount(), 400), false);
            if (moved > 0) {
                fuel.remove(moved);
            }
        }
    }

    /** A full bucket in its slot is poured into the tank; the empty one goes to the empties slot. */
    private void emptyBucket(int slot, Tank tank, Fluid fluid) {
        ItemStack bucket = items.get(slot);
        if (bucket.isEmpty() || tank.capacity() - tank.amount() < 1000) {
            return;
        }
        ItemStack empties = items.get(EMPTY_SLOT);
        if (!empties.isEmpty() && (!empties.is(Items.BUCKET) || empties.getCount() >= empties.getMaxStackSize())) {
            return;
        }
        bucket.shrink(1);
        tank.add(fluid, 1000);
        if (empties.isEmpty()) {
            items.set(EMPTY_SLOT, new ItemStack(Items.BUCKET));
        } else {
            empties.grow(1);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(slot, stack);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block." + CarsMod.MODID + ".fuel_refinery");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new FuelRefineryMenu(id, inventory, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        oil.serialize(output.child("Oil"));
        lava.serialize(output.child("Lava"));
        fuel.serialize(output.child("Fuel"));
        output.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        input.child("Oil").ifPresent(oil::deserialize);
        input.child("Lava").ifPresent(lava::deserialize);
        input.child("Fuel").ifPresent(fuel::deserialize);
        progress = input.getIntOr("Progress", 0);
    }
}
