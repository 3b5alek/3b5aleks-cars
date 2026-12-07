package io.github._3b5alek.cars_3b5alek.client.data;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.road.AsphaltBlock;
import io.github._3b5alek.cars_3b5alek.road.AsphaltLayerBlock;
import io.github._3b5alek.cars_3b5alek.road.CurbBlock;
import io.github._3b5alek.cars_3b5alek.road.RoadLine;
import io.github._3b5alek.cars_3b5alek.road.RoadShape;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

public class ModModelProvider extends ModelProvider {
    public ModModelProvider(PackOutput output) {
        super(output, CarsMod.MODID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Material plain = texture("asphalt");

        // Full blocks: one model per line style and shape. Unpainted asphalt has a single model.
        Map<String, Identifier> full = new HashMap<>();
        full.put("", ModelTemplates.CUBE_ALL.create(id("block/asphalt"),
                new TextureMapping().put(TextureSlot.ALL, plain), blockModels.modelOutput));
        for (RoadLine line : RoadLine.values()) {
            if (line == RoadLine.NONE) {
                continue;
            }
            for (RoadShape shape : RoadShape.values()) {
                String suffix = suffix(line, shape);
                full.put(suffix, ModelTemplates.CUBE_BOTTOM_TOP.create(id("block/asphalt" + suffix),
                        new TextureMapping()
                                .put(TextureSlot.TOP, texture("asphalt" + suffix))
                                .put(TextureSlot.BOTTOM, plain)
                                .put(TextureSlot.SIDE, plain),
                        blockModels.modelOutput));
            }
        }

        // Layers: one model per height, line style and shape, on hand-written parent shapes.
        Map<String, Identifier> layered = new HashMap<>();
        for (int layers = 1; layers <= AsphaltLayerBlock.MAX_LAYERS; layers++) {
            ModelTemplate shape = new ModelTemplate(
                    Optional.of(id("block/template_asphalt_layer_" + layers)), Optional.empty(),
                    TextureSlot.TOP, TextureSlot.SIDE, TextureSlot.PARTICLE);
            for (RoadLine line : RoadLine.values()) {
                for (RoadShape lineShape : RoadShape.values()) {
                    String suffix = suffix(line, lineShape);
                    if (layered.containsKey(layers + suffix)) {
                        continue;
                    }
                    TextureMapping textures = new TextureMapping()
                            .put(TextureSlot.TOP, texture("asphalt" + suffix))
                            .put(TextureSlot.SIDE, plain)
                            .put(TextureSlot.PARTICLE, plain);
                    layered.put(layers + suffix, shape.create(
                            id("block/asphalt_layer_" + layers + suffix), textures, blockModels.modelOutput));
                }
            }
        }

        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.ASPHALT.get())
                .with(PropertyDispatch.initial(RoadLine.PROPERTY, RoadShape.PROPERTY, AsphaltBlock.FACING)
                        .generate((line, shape, facing) ->
                                oriented(full.get(suffix(line, shape)), line, facing))));

        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.ASPHALT_LAYER.get())
                .with(PropertyDispatch
                        .initial(AsphaltLayerBlock.LAYERS, RoadLine.PROPERTY, RoadShape.PROPERTY, AsphaltBlock.FACING)
                        .generate((layers, line, shape, facing) ->
                                oriented(layered.get(layers + suffix(line, shape)), line, facing))));

        Identifier sidewalk = ModelTemplates.CUBE_ALL.create(id("block/sidewalk"),
                new TextureMapping().put(TextureSlot.ALL, texture("sidewalk")), blockModels.modelOutput);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(
                ModBlocks.SIDEWALK.get(), BlockModelGenerators.plainVariant(sidewalk)));
        blockModels.registerSimpleItemModel(ModBlocks.SIDEWALK.get(), sidewalk);

        // The curb strip is drawn along the north side and turned to its facing.
        Identifier curb = new ModelTemplate(Optional.of(id("block/template_curb")), Optional.empty(), TextureSlot.ALL)
                .create(id("block/curb"), new TextureMapping().put(TextureSlot.ALL, texture("curb")),
                        blockModels.modelOutput);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.CURB.get())
                .with(PropertyDispatch.initial(CurbBlock.FACING).generate(facing -> turned(curb, facing))));
        blockModels.registerSimpleItemModel(ModBlocks.CURB.get(), curb);

        blockModels.registerSimpleItemModel(ModBlocks.ASPHALT.get(), full.get(""));
        blockModels.registerSimpleItemModel(ModBlocks.ASPHALT_LAYER.get(), layered.get("1"));
        itemModels.generateFlatItem(ModItems.PAINT_ROLLER.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
    }

    /** Plain asphalt gets random rotations to hide the repeat; painted asphalt follows its facing. */
    private static MultiVariant oriented(Identifier model, RoadLine line, Direction facing) {
        if (line == RoadLine.NONE) {
            return BlockModelGenerators.createRotatedVariants(BlockModelGenerators.plainModel(model));
        }
        return turned(model, facing);
    }

    private static MultiVariant turned(Identifier model, Direction facing) {
        MultiVariant variant = BlockModelGenerators.plainVariant(model);
        return switch (facing) {
            case EAST -> variant.with(BlockModelGenerators.Y_ROT_90);
            case SOUTH -> variant.with(BlockModelGenerators.Y_ROT_180);
            case WEST -> variant.with(BlockModelGenerators.Y_ROT_270);
            default -> variant;
        };
    }

    /** Texture and model name ending: nothing for plain asphalt, and no shape word for a straight line. */
    private static String suffix(RoadLine line, RoadShape shape) {
        if (line == RoadLine.NONE) {
            return "";
        }
        String base = "_" + line.getSerializedName();
        return shape == RoadShape.STRAIGHT ? base : base + "_" + shape.getSerializedName();
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CarsMod.MODID, path);
    }

    private static Material texture(String name) {
        return new Material(id("block/" + name));
    }
}
