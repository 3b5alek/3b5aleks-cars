package io.github._3b5alek.cars_3b5alek.craft;

import net.minecraft.world.item.Item;

/** A hull, engine or other part, put together on the boatyard. */
public class BoatPartItem extends Item {
    public final BoatPartKind kind;

    public BoatPartItem(BoatPartKind kind, Item.Properties properties) {
        super(properties);
        this.kind = kind;
    }
}
