package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fluid.FluidNet;
import io.github._3b5alek.cars_3b5alek.fluid.FluidPort;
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

/**
 * Four slots: an oil bucket, a lava bucket, empty buckets and the fuel bucket that comes out. Three
 * inner tanks hold oil, lava and fuel in millibuckets. Every second it uses 50 oil and 5 lava for 50
 * fuel, so a bucket of fuel takes twenty seconds and a tenth of a bucket of lava.
 */
public class FuelRefineryBlockEntity extends BaseContainerBlockEntity implements FluidPort {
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
    private int oil;
    private int lava;
    private int fuel;
    private int progress;

    /** For the screen: oil, lava, fuel and progress. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> oil;
                case 1 -> lava;
                case 2 -> fuel;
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

    /** Oil and lava come in through the two sides, left and right of the front. */
    @Override
    public int receive(Fluid fluid, int amount, Direction face) {
        Direction front = getBlockState().getValue(MachineBlock.FACING);
        if (face != front.getClockWise() && face != front.getCounterClockWise()) {
            return 0;
        }
        int used;
        if (fluid.isSame(ModFluids.OIL.get())) {
            used = Math.clamp(OIL_MAX - oil, 0, amount);
            oil += used;
        } else if (fluid.isSame(Fluids.LAVA)) {
            used = Math.clamp(LAVA_MAX - lava, 0, amount);
            lava += used;
        } else {
            return 0;
        }
        setChanged();
        return used;
    }

    void tick(Level level, BlockPos pos, long time) {
        boolean changed = emptyBucket(OIL_SLOT, OIL_MAX - oil, true) | emptyBucket(LAVA_SLOT, LAVA_MAX - lava, false);
        if (oil >= OIL_USE && lava >= LAVA_USE && fuel + OIL_USE <= FUEL_MAX) {
            if (++progress >= STEP) {
                progress = 0;
                oil -= OIL_USE;
                lava -= LAVA_USE;
                fuel += OIL_USE;
                changed = true;
            }
        } else {
            progress = 0;
        }
        if (fuel >= 1000 && items.get(FUEL_SLOT).isEmpty() && items.get(EMPTY_SLOT).is(Items.BUCKET)) {
            items.get(EMPTY_SLOT).shrink(1);
            items.set(FUEL_SLOT, new ItemStack(ModItems.FUEL_BUCKET.get()));
            fuel -= 1000;
            changed = true;
        }
        if (fuel > 0 && time % 20 == 0) {
            Direction back = getBlockState().getValue(MachineBlock.FACING).getOpposite();
            int moved = FluidNet.push(level, pos, back, ModFluids.FUEL.get(), Math.min(fuel, 1000));
            if (moved > 0) {
                fuel -= moved;
                changed = true;
            }
        }
        if (changed) {
            setChanged();
        }
    }

    /** A full bucket in its slot is poured into the tank; the empty one goes to the empties slot. */
    private boolean emptyBucket(int slot, int room, boolean isOil) {
        ItemStack bucket = items.get(slot);
        if (bucket.isEmpty() || room < 1000) {
            return false;
        }
        ItemStack empties = items.get(EMPTY_SLOT);
        if (!empties.isEmpty() && (!empties.is(Items.BUCKET) || empties.getCount() >= empties.getMaxStackSize())) {
            return false;
        }
        bucket.shrink(1);
        if (isOil) {
            oil += 1000;
        } else {
            lava += 1000;
        }
        if (empties.isEmpty()) {
            items.set(EMPTY_SLOT, new ItemStack(Items.BUCKET));
        } else {
            empties.grow(1);
        }
        return true;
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
        output.putInt("Oil", oil);
        output.putInt("Lava", lava);
        output.putInt("Fuel", fuel);
        output.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        oil = input.getIntOr("Oil", 0);
        lava = input.getIntOr("Lava", 0);
        fuel = input.getIntOr("Fuel", 0);
        progress = input.getIntOr("Progress", 0);
    }
}
