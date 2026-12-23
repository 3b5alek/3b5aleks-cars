package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.road.RoadSignItem;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.FuelCanItem;
import io.github._3b5alek.cars_3b5alek.garage.BrokenPartItem;
import io.github._3b5alek.cars_3b5alek.garage.CarPartItem;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.road.PaintRollerItem;
import io.github._3b5alek.cars_3b5alek.road.RoadToolItem;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import io.github._3b5alek.cars_3b5alek.vehicle.RetiredVehicle;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.fuel.StorageTankItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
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

    /** Only ever taken from a station, never crafted or in the creative tab. */
    public static final DeferredItem<io.github._3b5alek.cars_3b5alek.fuel.FuelNozzleItem> FUEL_NOZZLE =
            ITEMS.registerItem("fuel_nozzle", io.github._3b5alek.cars_3b5alek.fuel.FuelNozzleItem::new,
                    properties -> properties.stacksTo(1));

    public static final DeferredItem<BucketItem> OIL_BUCKET = ITEMS.registerItem("oil_bucket",
            properties -> new BucketItem(ModFluids.OIL.get(), properties),
            properties -> properties.craftRemainder(Items.BUCKET).stacksTo(1));
    public static final DeferredItem<BucketItem> FUEL_BUCKET = ITEMS.registerItem("fuel_bucket",
            properties -> new BucketItem(ModFluids.FUEL.get(), properties),
            properties -> properties.craftRemainder(Items.BUCKET).stacksTo(1));
    public static final DeferredItem<BlockItem> FLUID_PUMP =
            ITEMS.registerSimpleBlockItem("fluid_pump", ModBlocks.FLUID_PUMP);
    public static final DeferredItem<BlockItem> FUEL_REFINERY =
            ITEMS.registerSimpleBlockItem("fuel_refinery", ModBlocks.FUEL_REFINERY);
    public static final DeferredItem<StorageTankItem> SMALL_TANK = ITEMS.registerItem("small_tank",
            properties -> new StorageTankItem(properties, 2, 3), properties -> properties.stacksTo(4));
    public static final DeferredItem<StorageTankItem> LARGE_TANK = ITEMS.registerItem("large_tank",
            properties -> new StorageTankItem(properties, 5, 7), properties -> properties.stacksTo(1));
    public static final DeferredItem<BlockItem> STORAGE_TANK =
            ITEMS.registerSimpleBlockItem("storage_tank", ModBlocks.STORAGE_TANK);
    public static final DeferredItem<BlockItem> TANK_VALVE =
            ITEMS.registerSimpleBlockItem("tank_valve", ModBlocks.TANK_VALVE);
    public static final DeferredItem<BlockItem> FUEL_PIPE =
            ITEMS.registerSimpleBlockItem("fuel_pipe", ModBlocks.FUEL_PIPE);
    public static final DeferredItem<BlockItem> FUEL_STATION =
            ITEMS.registerSimpleBlockItem("fuel_station", ModBlocks.FUEL_STATION);
    public static final DeferredItem<BlockItem> LOADING_ARM =
            ITEMS.registerSimpleBlockItem("loading_arm", ModBlocks.LOADING_ARM);
    public static final DeferredItem<io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerItem> TANK_TRAILER =
            ITEMS.registerItem("tank_trailer", io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerItem::new,
                    properties -> properties.stacksTo(1));

    public static final DeferredItem<CarItem> CAR =
            ITEMS.registerItem("car", CarItem::new, properties -> properties.stacksTo(1));

    public static final DeferredItem<io.github._3b5alek.cars_3b5alek.vehicle.CarKeyItem> CAR_KEY =
            ITEMS.registerItem("car_key", io.github._3b5alek.cars_3b5alek.vehicle.CarKeyItem::new,
                    properties -> properties.stacksTo(16));

    /** Money. */
    public static final DeferredItem<Item> COIN = ITEMS.registerSimpleItem("coin");

    public static final DeferredItem<BlockItem> DEALER_DESK =
            ITEMS.registerSimpleBlockItem("dealer_desk", ModBlocks.DEALER_DESK);

    public static final DeferredItem<BlockItem> BARRIER =
            ITEMS.registerSimpleBlockItem("barrier", ModBlocks.BARRIER);
    public static final DeferredItem<BlockItem> GARAGE_DOOR =
            ITEMS.registerSimpleBlockItem("garage_door", ModBlocks.GARAGE_DOOR);

    public static final DeferredItem<BlockItem> STREET_LAMP =
            ITEMS.registerSimpleBlockItem("street_lamp", ModBlocks.STREET_LAMP);
    public static final DeferredItem<BlockItem> LANTERN_POST =
            ITEMS.registerSimpleBlockItem("lantern_post", ModBlocks.LANTERN_POST);
    public static final DeferredItem<BlockItem> TRAFFIC_LIGHT =
            ITEMS.registerSimpleBlockItem("traffic_light", ModBlocks.TRAFFIC_LIGHT);
    public static final DeferredItem<BlockItem> RACE_POST =
            ITEMS.registerSimpleBlockItem("race_post", ModBlocks.RACE_POST);
    public static final DeferredItem<RoadSignItem> ROAD_SIGN = ITEMS.registerItem("road_sign",
            properties -> new RoadSignItem(ModBlocks.ROAD_SIGN.get(), properties.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> SIGN_MAKER =
            ITEMS.registerSimpleBlockItem("sign_maker", ModBlocks.SIGN_MAKER);

    public static final DeferredItem<BlockItem> GARAGE_BENCH =
            ITEMS.registerSimpleBlockItem("garage_bench", ModBlocks.GARAGE_BENCH);
    public static final DeferredItem<BlockItem> PAINT_SHOP =
            ITEMS.registerSimpleBlockItem("paint_shop", ModBlocks.PAINT_SHOP);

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

    static {
        // Frames of vehicles that are gone turn into those of their replacements.
        for (RetiredVehicle retired : RetiredVehicle.values()) {
            for (String frame : List.of("frame_", "broken_frame_")) {
                ITEMS.addAlias(Identifier.fromNamespaceAndPath(CarsMod.MODID, frame + retired.id),
                        Identifier.fromNamespaceAndPath(CarsMod.MODID, frame + retired.replacement.id));
            }
        }
    }

    public static CarPartItem part(CarPartKind kind) {
        return PARTS.get(kind).get();
    }

    private ModItems() {
    }
}
