package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** No slots: the loading arm's screen shows the trailer under it and sets which way and how much. */
public class LoadingArmMenu extends AbstractContainerMenu {
    private final ContainerData data;
    private final IntPredicate press;
    private final Predicate<Player> valid;

    /** On the client. */
    public LoadingArmMenu(int id, Inventory inventory) {
        this(id, new SimpleContainerData(6), button -> false, player -> true);
    }

    LoadingArmMenu(int id, ContainerData data, IntPredicate press, Predicate<Player> valid) {
        super(ModMenus.LOADING_ARM.get(), id);
        this.data = data;
        this.press = press;
        this.valid = valid;
        this.addDataSlots(data);
    }

    /** Millibuckets in the trailer under the arm, or -1 with none. */
    public int trailerFuel() {
        int value = data.get(0);
        return value < 0 ? -1 : value * 10;
    }

    public int capacity() {
        return data.get(1) * 10;
    }

    public int mode() {
        return data.get(2);
    }

    public int share() {
        return data.get(3);
    }

    public int buffer() {
        return data.get(4);
    }

    public int state() {
        return data.get(5);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return press.test(id);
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
