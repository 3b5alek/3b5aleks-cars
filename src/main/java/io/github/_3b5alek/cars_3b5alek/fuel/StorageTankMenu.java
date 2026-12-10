package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * The storage tank's screen: how much it holds, and two slots. A full fuel or oil bucket put in the left slot
 * is poured into the tank; an empty bucket there is filled from it. What comes out waits in the right slot.
 */
public class StorageTankMenu extends AbstractContainerMenu {
    public static final int IN = 0;
    public static final int OUT = 1;

    private final @Nullable StorageTankBlockEntity tank;
    private final Container buckets = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            StorageTankMenu.this.slotsChanged(this);
        }
    };
    /** Tenths of a bucket held, tenths of a bucket it can hold, 0 empty / 1 fuel / 2 oil, 1 when complete. */
    private final ContainerData data;

    /** On the client. */
    public StorageTankMenu(int id, Inventory inventory) {
        this(id, inventory, null, new SimpleContainerData(4));
    }

    StorageTankMenu(int id, Inventory inventory, @Nullable StorageTankBlockEntity tank, ContainerData data) {
        super(ModMenus.STORAGE_TANK.get(), id);
        this.tank = tank;
        this.data = data;
        this.addSlot(new Slot(buckets, IN, 80, 30) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.BUCKET) || stack.is(ModItems.FUEL_BUCKET.get()) || stack.is(ModItems.OIL_BUCKET.get());
            }
        });
        this.addSlot(new Slot(buckets, OUT, 134, 30) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        this.addStandardInventorySlots(inventory, 8, 98);
        this.addDataSlots(data);
    }

    public double amount() {
        return data.get(0) / 10.0;
    }

    public double capacity() {
        return data.get(1) / 10.0;
    }

    /** 0 empty, 1 fuel, 2 oil. */
    public int kind() {
        return data.get(2);
    }

    public boolean complete() {
        return data.get(3) == 1;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (tank == null) {
            return;
        }
        ItemStack in = buckets.getItem(IN);
        if (in.isEmpty() || !buckets.getItem(OUT).isEmpty()) {
            return;
        }
        if (in.is(Items.BUCKET)) {
            Fluid fluid = tank.takeBucket();
            if (fluid != null) {
                in.shrink(1);
                buckets.setItem(OUT, new ItemStack(fluid.isSame(ModFluids.OIL.get()) ? ModItems.OIL_BUCKET.get()
                        : ModItems.FUEL_BUCKET.get()));
            }
        } else {
            Fluid fluid = in.is(ModItems.OIL_BUCKET.get()) ? ModFluids.OIL.get() : ModFluids.FUEL.get();
            if (tank.pourBucket(fluid)) {
                buckets.setItem(IN, ItemStack.EMPTY);
                buckets.setItem(OUT, new ItemStack(Items.BUCKET));
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(stack, 2, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, IN, IN + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, buckets);
    }

    @Override
    public boolean stillValid(Player player) {
        return tank == null || !tank.isRemoved() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(tank.getBlockPos())) < 64;
    }
}
