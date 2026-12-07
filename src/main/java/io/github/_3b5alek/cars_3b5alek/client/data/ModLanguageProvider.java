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
        addItem(ModItems.PAINT_ROLLER, "Paint Roller");
        add("message." + CarsMod.MODID + ".paint_style", "Paint style: %s");
        addLine(RoadLine.CENTRE_DASHED, "Yellow dashed centre line");
        addLine(RoadLine.CENTRE_SOLID, "Yellow solid centre line");
        addLine(RoadLine.LANE_DASHED, "White dashed lane divider");
        addLine(RoadLine.EDGE_SOLID, "White solid edge line");
    }

    private void addLine(RoadLine line, String name) {
        add("line." + CarsMod.MODID + "." + line.getSerializedName(), name);
    }
}
