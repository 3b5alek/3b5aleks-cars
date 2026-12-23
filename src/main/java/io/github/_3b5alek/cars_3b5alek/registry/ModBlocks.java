package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStationBlock;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.fuel.FluidPumpBlock;
import io.github._3b5alek.cars_3b5alek.fuel.StorageTankBlock;
import io.github._3b5alek.cars_3b5alek.fuel.TankValveBlock;
import io.github._3b5alek.cars_3b5alek.fuel.FuelRefineryBlock;
import io.github._3b5alek.cars_3b5alek.fuel.FuelPipeBlock;
import io.github._3b5alek.cars_3b5alek.garage.GarageBenchBlock;
import io.github._3b5alek.cars_3b5alek.road.AsphaltBlock;
import io.github._3b5alek.cars_3b5alek.road.AsphaltLayerBlock;
import io.github._3b5alek.cars_3b5alek.road.CurbBlock;
import io.github._3b5alek.cars_3b5alek.road.RoadSignBlock;
import io.github._3b5alek.cars_3b5alek.road.SignMakerBlock;
import io.github._3b5alek.cars_3b5alek.road.StreetLampBlock;
import io.github._3b5alek.cars_3b5alek.road.SidewalkBlock;
import io.github._3b5alek.cars_3b5alek.road.SidewalkLayerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CarsMod.MODID);

    public static final DeferredBlock<AsphaltBlock> ASPHALT =
            BLOCKS.registerBlock("asphalt", AsphaltBlock::new, ModBlocks::asphaltProperties);

    public static final DeferredBlock<AsphaltLayerBlock> ASPHALT_LAYER =
            BLOCKS.registerBlock("asphalt_layer", AsphaltLayerBlock::new, ModBlocks::asphaltProperties);

    public static final DeferredBlock<SidewalkBlock> SIDEWALK =
            BLOCKS.registerBlock("sidewalk", SidewalkBlock::new, ModBlocks::concreteProperties);

    public static final DeferredBlock<SidewalkLayerBlock> SIDEWALK_LAYER =
            BLOCKS.registerBlock("sidewalk_layer", SidewalkLayerBlock::new, ModBlocks::concreteProperties);

    public static final DeferredBlock<CurbBlock> CURB =
            BLOCKS.registerBlock("curb", CurbBlock::new, ModBlocks::concreteProperties);

    public static final DeferredBlock<LiquidBlock> OIL = BLOCKS.registerBlock("oil",
            properties -> new LiquidBlock(ModFluids.OIL.get(), properties),
            properties -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).replaceable().noCollision()
                    .strength(100.0F).noLootTable().liquid());
    public static final DeferredBlock<LiquidBlock> FUEL = BLOCKS.registerBlock("fuel",
            properties -> new LiquidBlock(ModFluids.FUEL.get(), properties),
            properties -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).replaceable().noCollision()
                    .strength(100.0F).noLootTable().liquid());

    public static final DeferredBlock<FluidPumpBlock> FLUID_PUMP =
            BLOCKS.registerBlock("fluid_pump", FluidPumpBlock::new, ModBlocks::machineProperties);
    public static final DeferredBlock<FuelRefineryBlock> FUEL_REFINERY =
            BLOCKS.registerBlock("fuel_refinery", FuelRefineryBlock::new, ModBlocks::machineProperties);
    public static final DeferredBlock<StorageTankBlock> STORAGE_TANK =
            BLOCKS.registerBlock("storage_tank", StorageTankBlock::new, ModBlocks::machineProperties);
    public static final DeferredBlock<TankValveBlock> TANK_VALVE =
            BLOCKS.registerBlock("tank_valve", TankValveBlock::new, ModBlocks::machineProperties);
    public static final DeferredBlock<FuelPipeBlock> FUEL_PIPE =
            BLOCKS.registerBlock("fuel_pipe", FuelPipeBlock::new, ModBlocks::machineProperties);
    public static final DeferredBlock<io.github._3b5alek.cars_3b5alek.fuel.LoadingArmBlock> LOADING_ARM =
            BLOCKS.registerBlock("loading_arm", io.github._3b5alek.cars_3b5alek.fuel.LoadingArmBlock::new,
                    ModBlocks::machineProperties);
    public static final DeferredBlock<FuelStationBlock> FUEL_STATION =
            BLOCKS.registerBlock("fuel_station", FuelStationBlock::new, ModBlocks::machineProperties);

    private static BlockBehaviour.Properties machineProperties(BlockBehaviour.Properties properties) {
        // Their shapes are not full cubes, so what is behind them still has to be drawn.
        return properties.mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion();
    }

    public static final DeferredBlock<GarageBenchBlock> GARAGE_BENCH =
            BLOCKS.registerBlock("garage_bench", GarageBenchBlock::new,
                    ModBlocks::benchProperties);

    public static final DeferredBlock<io.github._3b5alek.cars_3b5alek.garage.PaintShopBlock> PAINT_SHOP =
            BLOCKS.registerBlock("paint_shop", io.github._3b5alek.cars_3b5alek.garage.PaintShopBlock::new,
                    properties -> benchProperties(properties).mapColor(MapColor.COLOR_BLUE));

    private static BlockBehaviour.Properties benchProperties(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.COLOR_RED)
                .strength(2.0F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion();
    }

    public static final DeferredBlock<io.github._3b5alek.cars_3b5alek.money.DealerDeskBlock> DEALER_DESK =
            BLOCKS.registerBlock("dealer_desk", io.github._3b5alek.cars_3b5alek.money.DealerDeskBlock::new,
                    properties -> benchProperties(properties).mapColor(MapColor.QUARTZ));

    /** The headlights' light on the road: no item, cannot be broken, cleans itself up. */
    public static final DeferredBlock<io.github._3b5alek.cars_3b5alek.vehicle.HeadlightBlock> HEADLIGHT =
            BLOCKS.registerBlock("headlight", io.github._3b5alek.cars_3b5alek.vehicle.HeadlightBlock::new,
                    properties -> properties.replaceable().strength(-1.0F, 3600000.8F).noLootTable().noOcclusion()
                            .lightLevel(net.minecraft.world.level.block.LightBlock.LIGHT_EMISSION));

    /** A: the highway lamp; C: the lantern. Only the shining head gives light. */
    public static final DeferredBlock<StreetLampBlock> STREET_LAMP = BLOCKS.registerBlock("street_lamp",
            properties -> new StreetLampBlock(properties, StreetLampBlock.HIGHWAY), ModBlocks::lampProperties);
    public static final DeferredBlock<StreetLampBlock> LANTERN_POST = BLOCKS.registerBlock("lantern_post",
            properties -> new StreetLampBlock(properties, StreetLampBlock.LANTERN), ModBlocks::lampProperties);
    public static final DeferredBlock<RoadSignBlock> ROAD_SIGN =
            BLOCKS.registerBlock("road_sign", RoadSignBlock::new, properties -> properties.mapColor(MapColor.METAL)
                    .strength(1.0F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<SignMakerBlock> SIGN_MAKER =
            BLOCKS.registerBlock("sign_maker", SignMakerBlock::new, ModBlocks::benchProperties);

    public static final DeferredBlock<io.github._3b5alek.cars_3b5alek.road.TrafficLightBlock> TRAFFIC_LIGHT =
            BLOCKS.registerBlock("traffic_light", io.github._3b5alek.cars_3b5alek.road.TrafficLightBlock::new,
                    ModBlocks::poleProperties);
    public static final DeferredBlock<io.github._3b5alek.cars_3b5alek.road.RacePostBlock> RACE_POST =
            BLOCKS.registerBlock("race_post", io.github._3b5alek.cars_3b5alek.road.RacePostBlock::new,
                    ModBlocks::poleProperties);

    public static final DeferredBlock<io.github._3b5alek.cars_3b5alek.gate.BarrierBlock> BARRIER =
            BLOCKS.registerBlock("barrier", io.github._3b5alek.cars_3b5alek.gate.BarrierBlock::new,
                    // Solid even while open, so that water does not wash the arm away.
                    properties -> poleProperties(properties).forceSolidOn());
    public static final DeferredBlock<io.github._3b5alek.cars_3b5alek.gate.GarageDoorBlock> GARAGE_DOOR =
            BLOCKS.registerBlock("garage_door", io.github._3b5alek.cars_3b5alek.gate.GarageDoorBlock::new,
                    properties -> poleProperties(properties).forceSolidOn());

    private static BlockBehaviour.Properties poleProperties(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.METAL).strength(1.5F, 6.0F).sound(SoundType.METAL).noOcclusion();
    }

    private static BlockBehaviour.Properties lampProperties(BlockBehaviour.Properties properties) {
        return poleProperties(properties)
                .lightLevel(state -> state.getValue(StreetLampBlock.LIT) ? 15 : 0);
    }

    private static BlockBehaviour.Properties concreteProperties(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.STONE)
                .strength(1.5F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties asphaltProperties(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.COLOR_GRAY)
                .strength(1.5F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE);
    }

    private ModBlocks() {
    }
}
