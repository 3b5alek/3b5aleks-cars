package io.github._3b5alek.cars_3b5alek.money;

import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.util.Prediction;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Counting, taking and giving coins. Only the server changes them. */
public final class Coins {
    private Coins() {
    }

    public static int count(Player player) {
        Inventory inventory = player.getInventory();
        int coins = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ModItems.COIN.get())) {
                coins += stack.getCount();
            }
        }
        return coins;
    }

    /** Takes exactly this many, or none at all if the player has fewer. */
    public static boolean take(Player player, int amount) {
        if (amount < 0 || count(player) < amount) {
            return false;
        }
        Inventory inventory = player.getInventory();
        int left = amount;
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ModItems.COIN.get())) {
                int taken = Math.min(left, stack.getCount());
                inventory.removeItem(slot, taken);
                left -= taken;
            }
        }
        return true;
    }

    /** Into the inventory; what does not fit lands at the player's feet. */
    public static void give(Player player, int amount) {
        for (ItemStack stack = next(amount); !stack.isEmpty(); stack = next(amount)) {
            amount -= stack.getCount();
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false, Prediction.PREDICTED);
            }
        }
    }

    public static void drop(Level level, double x, double y, double z, int amount) {
        for (ItemStack stack = next(amount); !stack.isEmpty(); stack = next(amount)) {
            amount -= stack.getCount();
            Containers.dropItemStack(level, x, y, z, stack);
        }
    }

    private static ItemStack next(int left) {
        ItemStack stack = new ItemStack(ModItems.COIN.get());
        return left <= 0 ? ItemStack.EMPTY : stack.copyWithCount(Math.min(left, stack.getMaxStackSize()));
    }
}
