package io.github._3b5alek.cars_3b5alek.client.data;

import io.github._3b5alek.cars_3b5alek.client.road.SignIcon;
import io.github._3b5alek.cars_3b5alek.road.SignDesign;

import io.github._3b5alek.cars_3b5alek.fuel.FuelStationBlock;
import io.github._3b5alek.cars_3b5alek.fuel.MachineBlock;
import io.github._3b5alek.cars_3b5alek.fuel.TankValveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.gate.BarrierBlock;
import io.github._3b5alek.cars_3b5alek.gate.GarageDoorBlock;
import io.github._3b5alek.cars_3b5alek.garage.TwoBlock;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.road.AsphaltBlock;
import io.github._3b5alek.cars_3b5alek.road.AsphaltLayerBlock;
import io.github._3b5alek.cars_3b5alek.road.CurbBlock;
import io.github._3b5alek.cars_3b5alek.road.RoadLine;
import io.github._3b5alek.cars_3b5alek.road.RoadSignBlock;
import io.github._3b5alek.cars_3b5alek.road.RacePostBlock;
import io.github._3b5alek.cars_3b5alek.road.StreetLampBlock;
import io.github._3b5alek.cars_3b5alek.road.TrafficLightBlock;
import io.github._3b5alek.cars_3b5alek.road.RoadShape;
import io.github._3b5alek.cars_3b5alek.road.RoadSide;
import io.github._3b5alek.cars_3b5alek.road.SidewalkLayerBlock;
import java.util.HashMap;
import io.github._3b5alek.cars_3b5alek.fuel.FuelPipeBlock;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.renderer.item.EmptyModel;
import net.minecraft.client.data.models.model.ItemModelUtils;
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
import net.minecraft.world.level.block.Blocks;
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

        registerSidewalks(blockModels);

        blockModels.registerSimpleItemModel(ModBlocks.ASPHALT.get(), full.get(""));
        blockModels.registerSimpleItemModel(ModBlocks.ASPHALT_LAYER.get(), layered.get("1"));
        itemModels.generateFlatItem(ModItems.PAINT_ROLLER.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.ROAD_TOOL.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.CAR.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.CAR_KEY.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.EMPTY_CAN.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.TANK_TRAILER.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.FUEL_CAN.get(), ModelTemplates.FLAT_ITEM);
        blockModels.createNonTemplateModelBlock(ModBlocks.OIL.get(), Blocks.WATER);
        blockModels.createParticleOnlyBlock(ModBlocks.HEADLIGHT.get(), Blocks.GLASS);
        blockModels.createNonTemplateModelBlock(ModBlocks.FUEL.get(), Blocks.WATER);
        for (var tank : java.util.List.of(ModItems.SMALL_TANK, ModItems.LARGE_TANK)) {
            itemModels.itemModelOutput.accept(tank.get(), ItemModelUtils.plainModel(id("block/storage_tank")));
        }
        itemModels.generateFlatItem(ModItems.OIL_BUCKET.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.FUEL_BUCKET.get(), ModelTemplates.FLAT_ITEM);
        machine(blockModels, ModBlocks.FLUID_PUMP.get(), "fluid_pump");
        machine(blockModels, ModBlocks.FUEL_REFINERY.get(), "fuel_refinery");
        machine(blockModels, ModBlocks.LOADING_ARM.get(), "loading_arm");
        Block tankBlock = ModBlocks.STORAGE_TANK.get();
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(tankBlock,
                BlockModelGenerators.plainVariant(id("block/storage_tank"))));
        blockModels.registerSimpleItemModel(tankBlock, id("block/storage_tank"));
        Block valve = ModBlocks.TANK_VALVE.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(valve).with(
                PropertyDispatch.initial(TankValveBlock.FACING, TankValveBlock.OUTPUT).generate((facing, output) ->
                        turned(id("block/tank_valve_" + (output ? "out" : "in")), facing))));
        blockModels.registerSimpleItemModel(valve, id("block/tank_valve_in"));
        pipe(blockModels);
        station(blockModels);
        lamp(blockModels, ModBlocks.STREET_LAMP.get(), "street_lamp");
        lamp(blockModels, ModBlocks.LANTERN_POST.get(), "lantern_post");
        trafficLight(blockModels);
        racePost(blockModels);
        barrier(blockModels);
        garageDoor(blockModels);
        Block desk = ModBlocks.DEALER_DESK.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(desk).with(
                PropertyDispatch.initial(TwoBlock.FACING, TwoBlock.SIDE).generate((facing, side) ->
                        turned(id("block/dealer_desk_" + (side ? "screen" : "car")), facing))));
        blockModels.registerSimpleItemModel(desk, id("block/dealer_desk_item"));
        itemModels.generateFlatItem(ModItems.COIN.get(), ModelTemplates.FLAT_ITEM);
        roadSign(blockModels, itemModels);
        machine(blockModels, ModBlocks.SIGN_MAKER.get(), "sign_maker");
        // Invisible: the creative tab draws its headings over these.
        itemModels.itemModelOutput.accept(ModItems.TAB_LABEL.get(), new EmptyModel.Unbaked());
        blockModels.createParticleOnlyBlock(ModBlocks.GARAGE_BENCH.get(), Blocks.IRON_BLOCK);
        itemModels.generateFlatItem(ModItems.GARAGE_BENCH.get(), ModelTemplates.FLAT_ITEM);
        blockModels.createParticleOnlyBlock(ModBlocks.PAINT_SHOP.get(), Blocks.IRON_BLOCK);
        itemModels.generateFlatItem(ModItems.PAINT_SHOP.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.FUEL_NOZZLE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        ModItems.COMPONENTS.forEach(item -> itemModels.generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM));
        // A broken part is the part's own icon with a crack over it.
        ModItems.BROKEN.forEach((kind, item) -> itemModels.itemModelOutput.accept(item.get(), ItemModelUtils.plainModel(
                itemModels.generateLayeredItem(item.get(), new Material(id("item/" + kind.id())),
                        new Material(id("item/crack"))))));
        ModItems.PARTS.values().forEach(part -> itemModels.generateFlatItem(part.get(), ModelTemplates.FLAT_ITEM));
    }

    /** A fuel machine: a hand-made shape (see tools/make-fuel-blocks.py), turned to face its way. */
    private static void machine(BlockModelGenerators blockModels, Block block, String name) {
        Identifier model = id("block/" + name);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(MachineBlock.FACING).generate(facing -> turned(model, facing))));
        blockModels.registerSimpleItemModel(block, model);
    }

    /** The station shows how full its tank is by the bars on its screen: one model per level. */
    private static void station(BlockModelGenerators blockModels) {
        Block block = ModBlocks.FUEL_STATION.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(MachineBlock.FACING, FuelStationBlock.LEVEL, FuelStationBlock.HALF)
                        .generate((facing, level, half) -> turned(id("block/fuel_station_"
                                + (half == DoubleBlockHalf.UPPER ? "top" : String.valueOf(level))), facing))));
        blockModels.registerSimpleItemModel(block, id("block/fuel_station_3"));
    }

    /**
     * A street lamp: one model per piece (tools/make-street-blocks.py), turned the way the arm
     * reaches; the head has a lit model. The item is the whole lamp shrunk down.
     */
    private static void lamp(BlockModelGenerators blockModels, StreetLampBlock block, String name) {
        StreetLampBlock.Kind kind = block.kind();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(StreetLampBlock.FACING, StreetLampBlock.CELL, StreetLampBlock.LIT)
                        .generate((facing, cell, lit) -> {
                            int piece = Math.min(cell, kind.size() - 1);
                            String suffix = piece == kind.head() && lit ? "_lit" : "";
                            return turned(id("block/" + name + "_" + piece + suffix), facing);
                        })));
        blockModels.registerSimpleItemModel(block, id("block/" + name + "_item"));
    }

    /** One model per piece; the four with lamps on them have one for each colour. */
    private static void trafficLight(BlockModelGenerators blockModels) {
        TrafficLightBlock block = ModBlocks.TRAFFIC_LIGHT.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(TrafficLightBlock.FACING, TrafficLightBlock.CELL, TrafficLightBlock.LIGHT)
                        .generate((facing, cell, light) -> {
                            boolean lamp = java.util.Arrays.stream(TrafficLightBlock.LAMPS).anyMatch(i -> i == cell);
                            return turned(id("block/traffic_light_" + cell + (lamp ? "_" + light.getSerializedName() : "")), facing);
                        })));
        blockModels.registerSimpleItemModel(block, id("block/traffic_light_item"));
    }

    private static void racePost(BlockModelGenerators blockModels) {
        RacePostBlock block = ModBlocks.RACE_POST.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(RacePostBlock.FACING, RacePostBlock.CELL, RacePostBlock.CHECKPOINT)
                        .generate((facing, cell, checkpoint) -> turned(id("block/race_post_"
                                + (checkpoint ? "checkpoint_" : "") + Math.min(cell, block.kind().size() - 1)), facing))));
        blockModels.registerSimpleItemModel(block, id("block/race_post_item"));
    }

    /** The box with its red or green lamp, and the rest; the arm is drawn by BarrierRenderer. */
    private static void barrier(BlockModelGenerators blockModels) {
        Block block = ModBlocks.BARRIER.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(BarrierBlock.FACING, BarrierBlock.CELL, BarrierBlock.OPEN)
                        .generate((facing, cell, open) -> turned(id("block/barrier_"
                                + (cell == 0 ? open ? "open" : "closed" : cell == 6 ? "rest" : "none")), facing))));
        blockModels.registerSimpleItemModel(block, id("block/barrier_item"));
    }

    /** One model for each quarter the door still covers; the top row has windows. */
    private static void garageDoor(BlockModelGenerators blockModels) {
        Block block = ModBlocks.GARAGE_DOOR.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(GarageDoorBlock.AXIS, GarageDoorBlock.COVER, GarageDoorBlock.TOP)
                        .generate((axis, cover, top) -> turned(id(cover == 0 ? "block/barrier_none"
                                : "block/garage_door_" + (top ? "top_" : "") + cover),
                                axis == Direction.Axis.X ? Direction.NORTH : Direction.EAST))));
        blockModels.registerSimpleItemModel(block, id("block/garage_door_top_4"));
    }

    /** The sign's pole (the face itself is drawn by RoadSignRenderer); a flat icon for the item. */
    private static void roadSign(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.ROAD_SIGN.get()).with(
                PropertyDispatch.initial(RoadSignBlock.PART).generate(part -> BlockModelGenerators.plainVariant(
                        id("block/road_sign_" + part.getSerializedName())))));
        // The icon shows the sign's own outline in its own colour (textures from tools/make-street-blocks.py).
        java.util.List<net.minecraft.client.renderer.item.SelectItemModel.SwitchCase<SignDesign.Shape>> cases =
                new java.util.ArrayList<>();
        for (SignDesign.Shape shape : SignDesign.Shape.values()) {
            String name = "road_sign_" + shape.getSerializedName();
            Identifier model = ModelTemplates.THREE_LAYERED_ITEM.create(id("item/" + name),
                    new TextureMapping().put(TextureSlot.LAYER0, new Material(id("item/" + name + "_rim")))
                            .put(TextureSlot.LAYER1, new Material(id("item/" + name + "_face")))
                            .put(TextureSlot.LAYER2, new Material(id("item/" + name + "_pole"))),
                    itemModels.modelOutput);
            cases.add(ItemModelUtils.when(shape, ItemModelUtils.tintedModel(model,
                    new SignIcon.Colour(false), new SignIcon.Colour(true))));
        }
        itemModels.itemModelOutput.accept(ModItems.ROAD_SIGN.get(), ItemModelUtils.select(new SignIcon.Shape(),
                ItemModelUtils.plainModel(itemModels.createFlatItemModel(ModItems.ROAD_SIGN.get(), ModelTemplates.FLAT_ITEM)),
                cases));
    }

    /** The pipe: a core, and an arm toward each side it joins. */
    private static void pipe(BlockModelGenerators blockModels) {
        Identifier core = id("block/fuel_pipe_core");
        Identifier arm = id("block/fuel_pipe_arm");
        MultiPartGenerator generator = MultiPartGenerator.multiPart(ModBlocks.FUEL_PIPE.get())
                .with(BlockModelGenerators.plainVariant(core));
        // The fluid window while something flows (tools/make-fuel-blocks.py draws one per fluid).
        for (int flow = 1; flow <= 3; flow++) {
            generator.with(new ConditionBuilder().term(FuelPipeBlock.FLOW, flow),
                    BlockModelGenerators.plainVariant(id("block/fuel_pipe_flow_core_" + flow)));
        }
        for (Map.Entry<Direction, BooleanProperty> side : FuelPipeBlock.ARMS.entrySet()) {
            generator.with(new ConditionBuilder().term(side.getValue(), true), turnedArm(arm, side.getKey()));
            for (int flow = 1; flow <= 3; flow++) {
                generator.with(new ConditionBuilder().term(side.getValue(), true).term(FuelPipeBlock.FLOW, flow),
                        turnedArm(id("block/fuel_pipe_flow_arm_" + flow), side.getKey()));
            }
        }
        blockModels.blockStateOutput.accept(generator);
        blockModels.registerSimpleItemModel(ModBlocks.FUEL_PIPE.get(), core);
    }

    /** An arm drawn pointing north, turned to point {@code side}. */
    private static MultiVariant turnedArm(Identifier model, Direction side) {
        MultiVariant variant = BlockModelGenerators.plainVariant(model);
        return switch (side) {
            case EAST -> variant.with(BlockModelGenerators.Y_ROT_90);
            case SOUTH -> variant.with(BlockModelGenerators.Y_ROT_180);
            case WEST -> variant.with(BlockModelGenerators.Y_ROT_270);
            case UP -> variant.with(BlockModelGenerators.X_ROT_270);
            case DOWN -> variant.with(BlockModelGenerators.X_ROT_90);
            default -> variant;
        };
    }

    private static void registerSidewalks(BlockModelGenerators blockModels) {
        Material concrete = texture("sidewalk");
        Identifier sidewalk = ModelTemplates.CUBE_ALL.create(id("block/sidewalk"),
                new TextureMapping().put(TextureSlot.ALL, concrete), blockModels.modelOutput);
        // Half sidewalk, half asphalt: one model per direction, never rotated, so the slab joints line up.
        Map<Direction, Identifier> corners = new HashMap<>();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            String name = "sidewalk_corner_" + facing.getSerializedName();
            corners.put(facing, ModelTemplates.CUBE_BOTTOM_TOP.create(id("block/" + name),
                    new TextureMapping()
                            .put(TextureSlot.TOP, texture(name))
                            .put(TextureSlot.BOTTOM, concrete)
                            .put(TextureSlot.SIDE, concrete),
                    blockModels.modelOutput));
        }
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.SIDEWALK.get())
                .with(PropertyDispatch.initial(RoadSide.PROPERTY).generate(road -> BlockModelGenerators.plainVariant(
                        road.isCorner() ? corners.get(road.facing()) : sidewalk))));
        blockModels.registerSimpleItemModel(ModBlocks.SIDEWALK.get(), sidewalk);

        Map<Integer, Identifier> slabs = new HashMap<>();
        for (int layers = 1; layers <= AsphaltLayerBlock.MAX_LAYERS; layers++) {
            slabs.put(layers, new ModelTemplate(Optional.of(id("block/template_asphalt_layer_" + layers)),
                    Optional.empty(), TextureSlot.TOP, TextureSlot.SIDE, TextureSlot.PARTICLE)
                    .create(id("block/sidewalk_layer_" + layers), new TextureMapping()
                            .put(TextureSlot.TOP, concrete)
                            .put(TextureSlot.SIDE, concrete)
                            .put(TextureSlot.PARTICLE, concrete), blockModels.modelOutput));
        }
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.SIDEWALK_LAYER.get())
                .with(PropertyDispatch.initial(SidewalkLayerBlock.LAYERS)
                        .generate(layers -> BlockModelGenerators.plainVariant(slabs.get(layers)))));
        blockModels.registerSimpleItemModel(ModBlocks.SIDEWALK_LAYER.get(), slabs.get(1));

        // Curbs: straight or cut corner, on nothing or on 1 to 3 quarters of sidewalk.
        Map<String, Identifier> curbs = new HashMap<>();
        for (boolean isCorner : new boolean[] {false, true}) {
            for (int base = 0; base <= AsphaltLayerBlock.MAX_LAYERS; base++) {
                String name = curbName(isCorner, base);
                curbs.put(name, new ModelTemplate(Optional.of(id("block/template_" + name)), Optional.empty(),
                        TextureSlot.ALL)
                        .create(id("block/" + name), new TextureMapping().put(TextureSlot.ALL, texture("curb")),
                                blockModels.modelOutput));
            }
        }
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.CURB.get())
                .with(PropertyDispatch.initial(CurbBlock.FACING, CurbBlock.CORNER, CurbBlock.BASE)
                        .generate((facing, isCorner, base) -> turned(curbs.get(curbName(isCorner, base)), facing))));
        blockModels.registerSimpleItemModel(ModBlocks.CURB.get(), curbs.get(curbName(false, 0)));
    }

    private static String curbName(boolean corner, int base) {
        return (corner ? "curb_corner" : "curb") + (base == 0 ? "" : "_" + base);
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
