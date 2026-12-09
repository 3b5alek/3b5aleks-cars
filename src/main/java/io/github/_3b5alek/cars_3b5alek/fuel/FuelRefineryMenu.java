package io.github._3b5alek.cars_3b5alek.fuel;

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

public class FuelRefineryMenu extends AbstractContainerMenu {
    /** Where the four slots are, matched by RefineryScreen. */
    private static final int[][] PLACES = {{26, 18}, {26, 54}, {134, 54}, {134, 18}};

    private final Container items;
    private final ContainerData data;

    /** On the client. */
    public FuelRefineryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FuelRefineryBlockEntity.SLOTS), new SimpleContainerData(4));
    }

    FuelRefineryMenu(int id, Inventory inventory, Container items, ContainerData data) {
        super(ModMenus.FUEL_REFINERY.get(), id);
        this.items = items;
        this.data = data;
        for (int i = 0; i < FuelRefineryBlockEntity.SLOTS; i++) {
            int index = i;
            this.addSlot(new Slot(items, i, PLACES[i][0], PLACES[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return FuelRefineryBlockEntity.accepts(index, stack);
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 84);
        this.addDataSlots(data);
    }

    public int oil() {
        return data.get(0);
    }

    public int lava() {
        return data.get(1);
    }

    public int fuel() {
        return data.get(2);
    }

    public int progress() {
        return data.get(3);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int end = FuelRefineryBlockEntity.SLOTS;
        // From the machine to the player; from the player into whichever slot accepts it.
        boolean moved = index < end ? this.moveItemStackTo(stack, end, this.slots.size(), true)
                : this.moveItemStackTo(stack, 0, end, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return items.stillValid(player);
    }
}
