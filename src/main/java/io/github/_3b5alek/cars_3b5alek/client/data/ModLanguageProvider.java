package io.github._3b5alek.cars_3b5alek.client.data;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.road.RoadLine;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, CarsMod.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("itemGroup." + CarsMod.MODID, "3b5alek's Cars");
        addBlock(ModBlocks.ASPHALT, "Asphalt");
        addBlock(ModBlocks.ASPHALT_LAYER, "Asphalt Layer");
        addBlock(ModBlocks.SIDEWALK, "Sidewalk");
        addBlock(ModBlocks.SIDEWALK_LAYER, "Sidewalk Layer");
        addBlock(ModBlocks.CURB, "Curb");
        addItem(ModItems.PAINT_ROLLER, "Paint Roller");
        addItem(ModItems.ROAD_TOOL, "Road Tool");
        addItem(ModItems.CAR, "Car");
        add("item." + CarsMod.MODID + ".frame_roadster", "Roadster Frame");
        add("item." + CarsMod.MODID + ".frame_hatchback", "Hatchback Frame");
        add("item." + CarsMod.MODID + ".frame_sedan", "Sedan Frame");
        add("item." + CarsMod.MODID + ".frame_coupe", "Sports Coupe Frame");
        add("item." + CarsMod.MODID + ".frame_classic", "Classic Car Frame");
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
        add("garage." + CarsMod.MODID + ".slot.frame", "frame");
        add("garage." + CarsMod.MODID + ".slot.engine", "engine");
        add("garage." + CarsMod.MODID + ".slot.gearbox", "gearbox");
        add("garage." + CarsMod.MODID + ".slot.tank", "fuel tank");
        add("garage." + CarsMod.MODID + ".slot.seats", "seats");
        add("garage." + CarsMod.MODID + ".slot.panels", "body panels");
        add("garage." + CarsMod.MODID + ".slot.glass", "windows");
        add("garage." + CarsMod.MODID + ".slot.lights", "lights");
        add("garage." + CarsMod.MODID + ".slot.wheel", "wheels");
        add("garage." + CarsMod.MODID + ".frame_first", "Start with a frame: use it on the bench");
        add("garage." + CarsMod.MODID + ".already_in", "That part is already in");
        add("garage." + CarsMod.MODID + ".need_wheels", "Hold %s of the new wheels to change them all");
        add("garage." + CarsMod.MODID + ".holder_busy", "The holder already has a car on it");
        add("garage." + CarsMod.MODID + ".taken_apart", "Taken apart. Use parts to change it, sneak to remove them");
        add("garage." + CarsMod.MODID + ".too_big", "This body cannot take that much storage");
        add("garage." + CarsMod.MODID + ".needs", "Still needs: %s");
        add("garage." + CarsMod.MODID + ".ready", "Complete. Use an empty hand on the bench to take the car out");
        add("garage." + CarsMod.MODID + ".no_room", "Not enough room on the garage floor");
        addBlock(ModBlocks.GARAGE_BENCH, "Garage Workbench");
        add("entity." + CarsMod.MODID + ".car", "Car");
        add("car." + CarsMod.MODID + ".roadster", "Roadster");
        add("car." + CarsMod.MODID + ".hatchback", "Hatchback");
        add("car." + CarsMod.MODID + ".sedan", "Sedan");
        add("car." + CarsMod.MODID + ".coupe", "Sports Coupe");
        add("car." + CarsMod.MODID + ".classic", "Classic Car");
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
