package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.road.PaintRollerItem;
import io.github._3b5alek.cars_3b5alek.road.RoadToolItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.component.UseEffects;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CarsMod.MODID);

    public static final DeferredItem<BlockItem> ASPHALT =
            ITEMS.registerSimpleBlockItem("asphalt", ModBlocks.ASPHALT);

    public static final DeferredItem<BlockItem> ASPHALT_LAYER =
            ITEMS.registerSimpleBlockItem("asphalt_layer", ModBlocks.ASPHALT_LAYER);

    public static final DeferredItem<BlockItem> SIDEWALK =
            ITEMS.registerSimpleBlockItem("sidewalk", ModBlocks.SIDEWALK);

    public static final DeferredItem<BlockItem> SIDEWALK_LAYER =
            ITEMS.registerSimpleBlockItem("sidewalk_layer", ModBlocks.SIDEWALK_LAYER);

    public static final DeferredItem<BlockItem> CURB =
            ITEMS.registerSimpleBlockItem("curb", ModBlocks.CURB);

    public static final DeferredItem<PaintRollerItem> PAINT_ROLLER =
            ITEMS.registerItem("paint_roller", PaintRollerItem::new, properties -> properties.durability(128)
                    // Holding the button to draw must not slow the player down.
                    .component(DataComponents.USE_EFFECTS, new UseEffects(true, false, 1.0F)));

    public static final DeferredItem<RoadToolItem> ROAD_TOOL =
            ITEMS.registerItem("road_tool", RoadToolItem::new, properties -> properties.stacksTo(1));

    private ModItems() {
    }
}
