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
