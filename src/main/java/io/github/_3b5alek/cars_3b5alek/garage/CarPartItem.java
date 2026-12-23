package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** One car part, put into a car at the garage workbench. */
public class CarPartItem extends Item {
    public final CarPartKind kind;

    public CarPartItem(CarPartKind kind, Item.Properties properties) {
        super(properties);
        this.kind = kind;
    }

    /** How worn a wheel is; 0 for a new one and for every other part. */
    public static int wear(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.TYRE_WEAR.get(), 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        if (wear(stack) > 0) {
            lines.accept(Component.translatable("car_part." + CarsMod.MODID + ".tread", CarExtras.tread(wear(stack)))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
