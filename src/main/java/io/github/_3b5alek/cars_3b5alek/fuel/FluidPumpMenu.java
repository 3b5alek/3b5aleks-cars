package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** No slots: the pump's screen only shows what it holds and why it is or is not working. */
public class FluidPumpMenu extends AbstractContainerMenu {
    private final ContainerData data;
    private final java.util.function.Predicate<Player> valid;

    /** On the client. */
    public FluidPumpMenu(int id, Inventory inventory) {
        this(id, new SimpleContainerData(4), player -> true);
    }

    FluidPumpMenu(int id, ContainerData data, java.util.function.Predicate<Player> valid) {
        super(ModMenus.FLUID_PUMP.get(), id);
        this.data = data;
        this.valid = valid;
        this.addDataSlots(data);
    }

    /** Millibuckets held (of 1000). */
    public int amount() {
        return data.get(0);
    }

    /** 0 nothing below or no room to send, 1 pumping. */
    public boolean source() {
        return data.get(1) == 1;
    }

    public boolean stoppedByRedstone() {
        return data.get(2) == 1;
    }

    /** 0 empty, 1 oil, 2 lava. */
    public int kind() {
        return data.get(3);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.test(player);
    }
}
