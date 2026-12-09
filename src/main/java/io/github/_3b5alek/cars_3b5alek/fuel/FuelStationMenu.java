package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Buckets on the left, cans on the right, the tank gauge in the middle, and a button for the nearest car. */
public class FuelStationMenu extends AbstractContainerMenu {
    /** Where the four slots are, matched by FuelStationScreen. */
    private static final int[][] PLACES = {{26, 18}, {26, 54}, {134, 18}, {134, 54}};
    public static final int FUEL_CAR = 0;

    private final Container items;
    private final ContainerData data;
    private final ContainerLevelAccess access;

    /** On the client. */
    public FuelStationMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FuelStationBlockEntity.SLOTS), new SimpleContainerData(5),
                ContainerLevelAccess.NULL);
    }

    FuelStationMenu(int id, Inventory inventory, Container items, ContainerData data, ContainerLevelAccess access) {
        super(ModMenus.FUEL_STATION.get(), id);
        this.items = items;
        this.data = data;
        this.access = access;
        for (int i = 0; i < FuelStationBlockEntity.SLOTS; i++) {
            int index = i;
            this.addSlot(new Slot(items, i, PLACES[i][0], PLACES[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return items.canPlaceItem(index, stack);
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 98);
        this.addDataSlots(data);
    }

    /** Millibuckets in the tank. */
    public int amount() {
        return data.get(0);
    }

    public int capacity() {
        return Math.max(1, data.get(1));
    }

    /** Percent of the nearest car's tank, or -1. */
    public int carPercent() {
        return data.get(2);
    }

    /** Buckets in the storage tanks piped to the back, or -1 with none connected. */
    public int storedBuckets() {
        return data.get(3);
    }

    public int storageBuckets() {
        return data.get(4);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == FUEL_CAR) {
            access.execute((level, pos) -> {
                if (level.getBlockEntity(pos) instanceof FuelStationBlockEntity station) {
                    int percent = FuelStationBlock.fuelNearest(level, pos, station);
                    player.sendOverlayMessage(percent < 0
                            ? Component.translatable("station." + CarsMod.MODID + ".no_car")
                            : Component.translatable("station." + CarsMod.MODID + ".filled", percent,
                                    station.minutes()));
                }
            });
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int end = FuelStationBlockEntity.SLOTS;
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
