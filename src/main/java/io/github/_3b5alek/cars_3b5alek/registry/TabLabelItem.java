package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Not really an item: an invisible filler that makes room for the group headings in the creative
 * tab. The component says which group (thousands) and which filler. One that reaches a player's
 * inventory disappears.
 */
public class TabLabelItem extends Item {
    public TabLabelItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        int group = stack.getOrDefault(ModDataComponents.TAB_LABEL.get(), 0) / 1000;
        return Component.translatable("itemGroup." + CarsMod.MODID + ".group." + group);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        stack.setCount(0);
    }
}
