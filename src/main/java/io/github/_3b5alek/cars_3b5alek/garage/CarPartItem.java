package io.github._3b5alek.cars_3b5alek.garage;

import net.minecraft.world.item.Item;

/** One car part, put into a car at the garage workbench. */
public class CarPartItem extends Item {
    public final CarPartKind kind;

    public CarPartItem(CarPartKind kind, Item.Properties properties) {
        super(properties);
        this.kind = kind;
    }
}
