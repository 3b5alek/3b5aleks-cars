package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The bench's parts seen as one inventory slot per place in the car, in the order of
 * CarPartKind.Slot. There is one per bench, so two players looking at it see the same stacks.
 * The Assembly stays the truth: this writes into it, and refreshes from it when something else
 * changes it.
 */
public class GarageParts implements Container {
    private final GarageBlockEntity garage;
    private final NonNullList<ItemStack> stacks =
            NonNullList.withSize(CarPartKind.Slot.values().length, ItemStack.EMPTY);

    GarageParts(GarageBlockEntity garage) {
        this.garage = garage;
    }

    /** Takes the stacks again from the Assembly. */
    void refresh() {
        Assembly assembly = garage.assembly();
        for (CarPartKind.Slot slot : CarPartKind.Slot.values()) {
            CarPartKind kind = assembly.find(slot);
            stacks.set(slot.ordinal(),
                    kind == null ? ItemStack.EMPTY : garage.stackOf(kind, assembly.count(slot)));
        }
    }

    @Override
    public int getContainerSize() {
        return stacks.size();
    }

    @Override
    public boolean isEmpty() {
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return stacks.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack out = ContainerHelper.removeItem(stacks, slot, count);
        setChanged();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack out = ContainerHelper.takeItem(stacks, slot);
        setChanged();
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        stacks.set(slot, stack);
        setChanged();
    }

    /** Writes the stacks into the Assembly. The game also calls this after changing one in place. */
    @Override
    public void setChanged() {
        Assembly assembly = garage.assembly();
        boolean changed = false;
        for (CarPartKind.Slot slot : CarPartKind.Slot.values()) {
            ItemStack stack = stacks.get(slot.ordinal());
            CarPartKind kind = !stack.isEmpty() && stack.getItem() instanceof CarPartItem part && part.kind.slot == slot
                    ? part.kind : null;
            int count = kind == null ? 0 : stack.getCount();
            if (assembly.find(slot) != kind || assembly.count(slot) != count) {
                assembly.set(slot, kind, count);
                changed = true;
            }
            if (slot == CarPartKind.Slot.WHEEL && CarPartItem.wear(stack) != garage.extras().wear()) {
                garage.setWear(CarPartItem.wear(stack));
                changed = true;
            }
        }
        if (changed) {
            garage.sync();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(garage, player);
    }

    @Override
    public void clearContent() {
        stacks.clear();
        setChanged();
    }
}
