package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a wrecked car falls into. It is an item of its own, not a marked part: recipes only look at
 * which item something is, so a marked part could be crafted into the next level for free.
 */
public class BrokenPartItem extends Item {
    public final CarPartKind kind;

    public BrokenPartItem(CarPartKind kind, Item.Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item." + CarsMod.MODID + ".broken_part",
                Component.translatable("item." + CarsMod.MODID + "." + kind.id()));
    }
}
