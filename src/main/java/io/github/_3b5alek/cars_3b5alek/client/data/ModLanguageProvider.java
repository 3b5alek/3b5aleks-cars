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
        add("entity." + CarsMod.MODID + ".car", "Car");
        add("car." + CarsMod.MODID + ".roadster", "Roadster");
        add("car." + CarsMod.MODID + ".hatchback", "Hatchback");
        add("car." + CarsMod.MODID + ".sedan", "Sedan");
        add("car." + CarsMod.MODID + ".coupe", "Sports Coupe");
        add("car." + CarsMod.MODID + ".classic", "Classic Car");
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
