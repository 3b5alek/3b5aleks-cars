package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.craft.BoatPartItem;
import io.github._3b5alek.cars_3b5alek.craft.BoatPartKind;
import io.github._3b5alek.cars_3b5alek.craft.BoatType;
import io.github._3b5alek.cars_3b5alek.craft.CraftItem;
import io.github._3b5alek.cars_3b5alek.fuel.FuelCanItem;
import io.github._3b5alek.cars_3b5alek.garage.BrokenPartItem;
import io.github._3b5alek.cars_3b5alek.garage.CarPartItem;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.road.PaintRollerItem;
import io.github._3b5alek.cars_3b5alek.road.RoadToolItem;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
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
            ITEMS.registerItem("road_tool", RoadToolItem::new, properties -> properties.stacksTo(1)
                    .attributes(ItemAttributeModifiers.builder()
                            // Roads are long, so the tool reaches much further than a hand.
                            .add(Attributes.BLOCK_INTERACTION_RANGE, new AttributeModifier(
                                    Identifier.fromNamespaceAndPath(CarsMod.MODID, "road_tool_reach"),
                                    27.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .build()));

    public static final DeferredItem<TabLabelItem> TAB_LABEL =
            ITEMS.registerItem("tab_label", TabLabelItem::new, properties -> properties.stacksTo(1));

    public static final DeferredItem<Item> EMPTY_CAN =
            ITEMS.registerSimpleItem("empty_can", properties -> properties.stacksTo(16));
    public static final DeferredItem<FuelCanItem> FUEL_CAN =
            ITEMS.registerItem("fuel_can", FuelCanItem::new, properties -> properties.stacksTo(1));

    public static final DeferredItem<Item> CRUDE_CAN =
            ITEMS.registerSimpleItem("crude_can", properties -> properties.stacksTo(1));
    public static final DeferredItem<BlockItem> OIL_DEPOSIT =
            ITEMS.registerSimpleBlockItem("oil_deposit", ModBlocks.OIL_DEPOSIT);
    public static final DeferredItem<BlockItem> PUMP_JACK =
            ITEMS.registerSimpleBlockItem("pump_jack", ModBlocks.PUMP_JACK);
    public static final DeferredItem<BlockItem> REFINERY =
            ITEMS.registerSimpleBlockItem("refinery", ModBlocks.REFINERY);
    public static final DeferredItem<BlockItem> FUEL_STATION =
            ITEMS.registerSimpleBlockItem("fuel_station", ModBlocks.FUEL_STATION);

    public static final Map<BoatType, DeferredItem<CraftItem>> BOATS = new EnumMap<>(BoatType.class);

    static {
        for (BoatType boat : BoatType.values()) {
            BOATS.put(boat, ITEMS.registerItem(boat.id,
                    properties -> new CraftItem(() -> ModEntities.BOATS.get(boat).get(), properties),
                    properties -> properties.stacksTo(1)));
        }
    }

    public static final DeferredItem<CarItem> CAR =
            ITEMS.registerItem("car", CarItem::new, properties -> properties.stacksTo(1));

    public static final DeferredItem<BlockItem> GARAGE_BENCH =
            ITEMS.registerSimpleBlockItem("garage_bench", ModBlocks.GARAGE_BENCH);
    public static final DeferredItem<BlockItem> LARGE_GARAGE_BENCH =
            ITEMS.registerSimpleBlockItem("large_garage_bench", ModBlocks.LARGE_GARAGE_BENCH);

    public static final DeferredItem<BlockItem> BOATYARD =
            ITEMS.registerSimpleBlockItem("boatyard", ModBlocks.BOATYARD);

    public static final Map<BoatPartKind, DeferredItem<BoatPartItem>> BOAT_PARTS = new EnumMap<>(BoatPartKind.class);

    static {
        for (BoatPartKind kind : BoatPartKind.values()) {
            BOAT_PARTS.put(kind, ITEMS.registerItem(kind.id(), properties -> new BoatPartItem(kind, properties),
                    properties -> properties.stacksTo(1)));
        }
    }

    public static final Map<CarPartKind, DeferredItem<CarPartItem>> PARTS = new EnumMap<>(CarPartKind.class);

    static {
        for (CarPartKind kind : CarPartKind.values()) {
            PARTS.put(kind, ITEMS.registerItem(kind.id(), properties -> new CarPartItem(kind, properties),
                    properties -> properties.stacksTo(16)));
        }
    }

    /** What the engine, gearbox, turbo and spoiler are crafted from. They do not go on the holder themselves. */
    public static final List<DeferredItem<Item>> COMPONENTS = List.of(
            ITEMS.registerSimpleItem("steel_plate"), ITEMS.registerSimpleItem("wiring"),
            ITEMS.registerSimpleItem("bearing"), ITEMS.registerSimpleItem("hardened_plate"),
            ITEMS.registerSimpleItem("reinforced_plate"), ITEMS.registerSimpleItem("engine_block"),
            ITEMS.registerSimpleItem("piston_set"), ITEMS.registerSimpleItem("spark_plugs"),
            ITEMS.registerSimpleItem("crankshaft"), ITEMS.registerSimpleItem("gear_set"),
            ITEMS.registerSimpleItem("clutch"), ITEMS.registerSimpleItem("turbine"),
            ITEMS.registerSimpleItem("turbo_housing"), ITEMS.registerSimpleItem("carbon_sheet"),
            ITEMS.registerSimpleItem("wing_blade"), ITEMS.registerSimpleItem("spoiler_mount"));

    /** The broken form of every part. */
    public static final Map<CarPartKind, DeferredItem<BrokenPartItem>> BROKEN = new EnumMap<>(CarPartKind.class);

    static {
        for (CarPartKind kind : CarPartKind.values()) {
            BROKEN.put(kind, ITEMS.registerItem("broken_" + kind.id(),
                    properties -> new BrokenPartItem(kind, properties), properties -> properties.stacksTo(16)));
        }
    }

    public static CarPartItem part(CarPartKind kind) {
        return PARTS.get(kind).get();
    }

    private ModItems() {
    }
}
