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

public class RefineryMenu extends AbstractContainerMenu {
    /** Where the four slots are, matched by RefineryScreen. */
    private static final int[][] PLACES = {{44, 18}, {44, 54}, {116, 54}, {116, 18}};

    private final Container items;
    private final ContainerData data;

    /** On the client. */
    public RefineryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RefineryBlockEntity.SLOTS), new SimpleContainerData(3));
    }

    RefineryMenu(int id, Inventory inventory, Container items, ContainerData data) {
        super(ModMenus.REFINERY.get(), id);
        this.items = items;
        this.data = data;
        for (int i = 0; i < RefineryBlockEntity.SLOTS; i++) {
            int index = i;
            this.addSlot(new Slot(items, i, PLACES[i][0], PLACES[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return RefineryBlockEntity.accepts(index, stack);
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 84);
        this.addDataSlots(data);
    }

    public int coal() {
        return data.get(0);
    }

    public int progress() {
        return data.get(1);
    }

    public int stored() {
        return data.get(2);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int end = RefineryBlockEntity.SLOTS;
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
