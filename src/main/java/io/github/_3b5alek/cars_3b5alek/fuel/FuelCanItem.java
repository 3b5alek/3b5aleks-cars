package io.github._3b5alek.cars_3b5alek.fuel;

import java.util.function.Consumer;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A jerry can with fuel in it. How much is on the stack; no number means full. Use it on a car or
 * a fuel station to pour; once drained it becomes an empty can.
 */
public class FuelCanItem extends Item {
    /** Shown on the tooltip; the real size is a data file the client does not have. */
    private static final int SHOWN_FULL = 30000;

    public FuelCanItem(Item.Properties properties) {
        super(properties);
    }

    public static int amount(ItemStack can) {
        return can.getOrDefault(ModDataComponents.CAN_FUEL.get(), FuelStatsLoader.current().canSize());
    }

    public static ItemStack filled(int amount) {
        ItemStack can = new ItemStack(ModItems.FUEL_CAN.get());
        can.set(ModDataComponents.CAN_FUEL.get(), amount);
        return can;
    }

    /** What is left of the can after {@code used} units were poured out of it. */
    public static ItemStack after(ItemStack can, int used) {
        int left = amount(can) - used;
        return left <= 0 ? new ItemStack(ModItems.EMPTY_CAN.get()) : filled(left);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        int amount = stack.getOrDefault(ModDataComponents.CAN_FUEL.get(), SHOWN_FULL);
        lines.accept(Component.translatable("item." + CarsMod.MODID + ".fuel_can.holds",
                Math.max(1, Math.round(amount / 1200.0F))).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("item." + CarsMod.MODID + ".fuel_can.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
