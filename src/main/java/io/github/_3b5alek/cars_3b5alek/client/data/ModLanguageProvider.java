package io.github._3b5alek.cars_3b5alek.client.data;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.craft.BoatType;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.road.RoadLine;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, CarsMod.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("itemGroup." + CarsMod.MODID, "3b5alek's Cars");
        add("itemGroup." + CarsMod.MODID + ".group.0", "Roads");
        add("itemGroup." + CarsMod.MODID + ".group.1", "Motorbikes");
        add("itemGroup." + CarsMod.MODID + ".group.2", "Small cars");
        add("itemGroup." + CarsMod.MODID + ".group.3", "Fast cars");
        add("itemGroup." + CarsMod.MODID + ".group.4", "Off road");
        add("itemGroup." + CarsMod.MODID + ".group.5", "Vans and buses");
        add("itemGroup." + CarsMod.MODID + ".group.6", "Trucks");
        add("itemGroup." + CarsMod.MODID + ".group.7", "Garage");
        add("itemGroup." + CarsMod.MODID + ".group.8", "Boats");
        add("itemGroup." + CarsMod.MODID + ".group.9", "Car frames");
        add("itemGroup." + CarsMod.MODID + ".group.10", "Engine and wheels");
        add("itemGroup." + CarsMod.MODID + ".group.11", "Body and inside");
        add("itemGroup." + CarsMod.MODID + ".group.12", "Components");
        add("car_set." + CarsMod.MODID + ".speed", "%s (Speed set)");
        add("car_set." + CarsMod.MODID + ".offroad", "%s (Off-road set)");
        addBlock(ModBlocks.ASPHALT, "Asphalt");
        addBlock(ModBlocks.ASPHALT_LAYER, "Asphalt Layer");
        addBlock(ModBlocks.SIDEWALK, "Sidewalk");
        addBlock(ModBlocks.SIDEWALK_LAYER, "Sidewalk Layer");
        addBlock(ModBlocks.CURB, "Curb");
        addItem(ModItems.PAINT_ROLLER, "Paint Roller");
        addItem(ModItems.ROAD_TOOL, "Road Tool");
        addItem(ModItems.CAR, "Car");
        for (CarBody body : CarBody.values()) {
            add("item." + CarsMod.MODID + ".frame_" + body.id, body.title + " Frame");
        }
        add("item." + CarsMod.MODID + ".steel_plate", "Steel Plate");
        add("item." + CarsMod.MODID + ".wiring", "Wiring Loom");
        add("item." + CarsMod.MODID + ".bearing", "Bearing");
        add("item." + CarsMod.MODID + ".hardened_plate", "Hardened Plate");
        add("item." + CarsMod.MODID + ".reinforced_plate", "Reinforced Plate");
        add("item." + CarsMod.MODID + ".crankshaft", "Crankshaft");
        add("item." + CarsMod.MODID + ".clutch", "Clutch");
        add("item." + CarsMod.MODID + ".turbo_housing", "Turbo Housing");
        add("item." + CarsMod.MODID + ".wing_blade", "Wing Blade");
        add("item." + CarsMod.MODID + ".spoiler_mount", "Spoiler Mount");
        add("item." + CarsMod.MODID + ".engine_block", "Engine Block");
        add("item." + CarsMod.MODID + ".piston_set", "Piston Set");
        add("item." + CarsMod.MODID + ".spark_plugs", "Spark Plugs");
        add("item." + CarsMod.MODID + ".gear_set", "Gear Set");
        add("item." + CarsMod.MODID + ".turbine", "Turbine");
        add("item." + CarsMod.MODID + ".carbon_sheet", "Carbon Fibre Sheet");
        add("item." + CarsMod.MODID + ".fuel_tank", "Fuel Tank");
        add("item." + CarsMod.MODID + ".fuel_tank_2", "Large Fuel Tank");
        add("item." + CarsMod.MODID + ".fuel_tank_3", "Long Range Fuel Tank");
        add("item." + CarsMod.MODID + ".empty_can", "Empty Jerry Can");
        add("item." + CarsMod.MODID + ".fuel_can", "Fuel Can");
        add("item." + CarsMod.MODID + ".fuel_can.holds", "About %s minutes of driving");
        add("block." + CarsMod.MODID + ".oil_deposit", "Oil Deposit");
        add("block." + CarsMod.MODID + ".pump_jack", "Pump Jack");
        add("block." + CarsMod.MODID + ".refinery", "Refinery");
        add("block." + CarsMod.MODID + ".fuel_station", "Fuel Station");
        add("item." + CarsMod.MODID + ".crude_can", "Can of Crude Oil");
        add("pump." + CarsMod.MODID + ".dry", "No oil below");
        add("pump." + CarsMod.MODID + ".stored", "%s cans ready. Oil %s blocks down");
        add("station." + CarsMod.MODID + ".holds", "The station holds %s minutes of fuel");
        add("station." + CarsMod.MODID + ".filled", "Car fuel %s%%. Station holds %s minutes");
        for (BoatType boat : BoatType.values()) {
            add("item." + CarsMod.MODID + "." + boat.id, boat.title);
            add("entity." + CarsMod.MODID + "." + boat.id, boat.title);
        }
        add("hud." + CarsMod.MODID + ".speed", "%s km/h");
        add("car." + CarsMod.MODID + ".fuel", "Fuel %s%%");
        add("car_part." + CarsMod.MODID + ".tank", "Fuel tank level %s");
        add("item." + CarsMod.MODID + ".car_seats", "Car Seats");
        add("item." + CarsMod.MODID + ".steel_panels", "Steel Body Panels");
        add("item." + CarsMod.MODID + ".car_glass", "Car Windows");
        add("item." + CarsMod.MODID + ".car_lights", "Car Lights");
        add("item." + CarsMod.MODID + ".basic_wheel", "Basic Wheel");
        add("item." + CarsMod.MODID + ".sports_wheel", "Sports Wheel");
        add("item." + CarsMod.MODID + ".offroad_wheel", "Off-road Wheel");
        add("item." + CarsMod.MODID + ".engine_1", "Engine 1");
        add("item." + CarsMod.MODID + ".engine_2", "Engine 2");
        add("item." + CarsMod.MODID + ".engine_3", "Engine 3");
        add("item." + CarsMod.MODID + ".gearbox_1", "Gearbox 1");
        add("item." + CarsMod.MODID + ".gearbox_2", "Gearbox 2");
        add("item." + CarsMod.MODID + ".gearbox_3", "Gearbox 3");
        add("item." + CarsMod.MODID + ".light_panels_1", "Light Body Panels 1");
        add("item." + CarsMod.MODID + ".light_panels_2", "Light Body Panels 2");
        add("item." + CarsMod.MODID + ".light_panels_3", "Light Body Panels 3");
        add("item." + CarsMod.MODID + ".turbo_1", "Turbo 1");
        add("item." + CarsMod.MODID + ".turbo_2", "Turbo 2");
        add("item." + CarsMod.MODID + ".turbo_3", "Turbo 3");
        add("item." + CarsMod.MODID + ".spoiler_1", "Spoiler 1");
        add("item." + CarsMod.MODID + ".spoiler_2", "Spoiler 2");
        add("item." + CarsMod.MODID + ".spoiler_3", "Spoiler 3");
        add("item." + CarsMod.MODID + ".storage_1", "Storage Upgrade 1");
        add("item." + CarsMod.MODID + ".storage_2", "Storage Upgrade 2");
        add("item." + CarsMod.MODID + ".storage_3", "Storage Upgrade 3");
        add("screen." + CarsMod.MODID + ".garage.title", "Garage");
        add("screen." + CarsMod.MODID + ".garage.take_out", "Take car out");
        add("screen." + CarsMod.MODID + ".garage.remove_all", "Take apart");
        add("screen." + CarsMod.MODID + ".garage.remove_all.tip", "Puts every part back in your inventory");
        add("screen." + CarsMod.MODID + ".garage.empty", "Add a frame or a whole car");
        add("screen." + CarsMod.MODID + ".garage.add_frame", "Add a frame");
        add("screen." + CarsMod.MODID + ".garage.complete", "Ready, fuel %s%%");
        add("screen." + CarsMod.MODID + ".garage.missing", "Parts missing: %s");
        add("screen." + CarsMod.MODID + ".garage.floor_blocked", "Floor is blocked");
        add("screen." + CarsMod.MODID + ".garage.hold_more_wheels", "Hold 4 wheels");
        add("screen." + CarsMod.MODID + ".garage.remove_first", "Take apart first");
        add("screen." + CarsMod.MODID + ".garage.needed", "Empty: %s (needed)");
        add("screen." + CarsMod.MODID + ".garage.extra", "Empty: %s (extra)");
        add("screen." + CarsMod.MODID + ".garage.frame_hint", "A whole car dropped here comes apart");
        add("screen." + CarsMod.MODID + ".garage.rating.speed", "Speed");
        add("screen." + CarsMod.MODID + ".garage.rating.pickup", "Pick-up");
        add("screen." + CarsMod.MODID + ".garage.rating.grip", "Grip");
        add("screen." + CarsMod.MODID + ".garage.rating.offroad", "Off road");
        add("screen." + CarsMod.MODID + ".garage.rating.toughness", "Strength");
        add("garage." + CarsMod.MODID + ".title", "Garage");
        add("garage." + CarsMod.MODID + ".slot.turbo", "turbo");
        add("garage." + CarsMod.MODID + ".slot.spoiler", "spoiler");
        add("garage." + CarsMod.MODID + ".slot.storage", "storage");
        add("screen." + CarsMod.MODID + ".garage.bring_in", "Bring car in");
        add("screen." + CarsMod.MODID + ".garage.bring_in.tip", "Lifts the car standing on this floor onto the bench");
        add("screen." + CarsMod.MODID + ".garage.plate", "Number plate");
        add("screen." + CarsMod.MODID + ".garage.no_car", "No car on the floor");
        add("screen." + CarsMod.MODID + ".garage.has_rider", "Get out first");
        add("screen." + CarsMod.MODID + ".garage.boot_full", "Empty the boot");
        add("car_part." + CarsMod.MODID + ".plate", "Plate: %s");
        add("garage." + CarsMod.MODID + ".slot.frame", "frame");
        add("garage." + CarsMod.MODID + ".slot.engine", "engine");
        add("garage." + CarsMod.MODID + ".slot.gearbox", "gearbox");
        add("garage." + CarsMod.MODID + ".slot.tank", "fuel tank");
        add("garage." + CarsMod.MODID + ".slot.seats", "seats");
        add("garage." + CarsMod.MODID + ".slot.panels", "body panels");
        add("garage." + CarsMod.MODID + ".slot.glass", "windows");
        add("garage." + CarsMod.MODID + ".slot.lights", "lights");
        add("garage." + CarsMod.MODID + ".slot.wheel", "wheels");
        addBlock(ModBlocks.GARAGE_BENCH, "Garage Workbench");
        addBlock(ModBlocks.LARGE_GARAGE_BENCH, "Large Garage Workbench");
        add("garage." + CarsMod.MODID + ".too_big", "Too big: use a large garage");
        add("entity." + CarsMod.MODID + ".car", "Car");
        for (CarBody body : CarBody.values()) {
            add("car." + CarsMod.MODID + "." + body.id, body.title);
        }
        add("car." + CarsMod.MODID + ".storage", "Car storage");
        add("car." + CarsMod.MODID + ".empty_storage", "Empty the storage before picking the car up");
        add("item." + CarsMod.MODID + ".broken_part", "Broken %s");
        add("garage." + CarsMod.MODID + ".repair_needs", "Repairing this needs %s x %s");
        add("garage." + CarsMod.MODID + ".repaired", "Repaired");
        add("garage." + CarsMod.MODID + ".cannot_repair", "This cannot be repaired");
        add("death.attack." + CarsMod.MODID + ".car_hit", "%1$s was run over by %2$s");
        add("death.attack." + CarsMod.MODID + ".car_hit.item", "%1$s was run over by %2$s");
        add("car." + CarsMod.MODID + ".no_room", "Not enough room for the car here");
        add("car_part." + CarsMod.MODID + ".wheels.0", "Basic wheels");
        add("car_part." + CarsMod.MODID + ".wheels.1", "Sports wheels");
        add("car_part." + CarsMod.MODID + ".wheels.2", "Off-road wheels");
        add("car_part." + CarsMod.MODID + ".engine", "Engine level %s");
        add("car_part." + CarsMod.MODID + ".turbo", "Turbo level %s");
        add("car_part." + CarsMod.MODID + ".gearbox", "Gearbox level %s");
        add("car_part." + CarsMod.MODID + ".spoiler", "Spoiler level %s");
        add("car_part." + CarsMod.MODID + ".panels", "Light panels level %s");
        add("car_part." + CarsMod.MODID + ".storage", "Storage size %s");
        add("road_tool." + CarsMod.MODID + ".creative_only", "The Road Tool works in creative mode only");
        add("road_tool." + CarsMod.MODID + ".cancelled", "Road cancelled");
        add("road_tool." + CarsMod.MODID + ".start", "Start set. Face the way the road should end and click");
        add("road_tool." + CarsMod.MODID + ".end", "Length %s. Click a block again to build, sneak-click to cancel");
        add("road_tool." + CarsMod.MODID + ".too_long", "Too long: at most %s blocks");
        add("road_tool." + CarsMod.MODID + ".too_steep", "Too steep: this height needs at least %s blocks");
        add("road_tool." + CarsMod.MODID + ".too_short", "Too short");
        add("road_tool." + CarsMod.MODID + ".behind", "That point is behind the way the road is heading");
        add("road_tool." + CarsMod.MODID + ".too_turned", "Too much turn: at most a quarter turn per road");
        add("road_tool." + CarsMod.MODID + ".too_sharp", "Curve too sharp: this road needs a turn radius of %s");
        add("road_tool." + CarsMod.MODID + ".blocked", "Cannot build here");
        add("road_tool." + CarsMod.MODID + ".built", "Road built");
        add("road_tool." + CarsMod.MODID + ".built_kept", "Road built. %s blocks with contents were left in place");
        add("road_type." + CarsMod.MODID + ".small_street", "Small street");
        add("road_type." + CarsMod.MODID + ".street", "Street");
        add("road_type." + CarsMod.MODID + ".small_highway", "Small highway");
        add("road_type." + CarsMod.MODID + ".highway", "Highway");
        add("road_type." + CarsMod.MODID + ".plain", "Plain asphalt");
        add("screen." + CarsMod.MODID + ".road_tool", "Road Tool");
        add("screen." + CarsMod.MODID + ".road_tool.width", "Width %s");
        add("screen." + CarsMod.MODID + ".road_tool.lane_width", "Lane %s");
        add("screen." + CarsMod.MODID + ".road_tool.total", "total width %s blocks");
        addLine(RoadLine.CENTRE_DASHED, "Yellow", "dashed");
        addLine(RoadLine.CENTRE_SOLID, "Yellow", "solid");
        addLine(RoadLine.LANE_DASHED, "White", "dashed");
        addLine(RoadLine.EDGE_SOLID, "White", "solid");
    }

    /** The two short words shown under a style's picture. */
    private void addLine(RoadLine line, String colour, String kind) {
        add("line." + CarsMod.MODID + "." + line.getSerializedName() + ".colour", colour);
        add("line." + CarsMod.MODID + "." + line.getSerializedName() + ".kind", kind);
    }
}
