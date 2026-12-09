package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStationBlock;
import io.github._3b5alek.cars_3b5alek.fuel.FuelMachineBlock;
import io.github._3b5alek.cars_3b5alek.fuel.FuelPipeBlock;
import io.github._3b5alek.cars_3b5alek.fuel.FuelTankBlock;
import io.github._3b5alek.cars_3b5alek.garage.GarageBenchBlock;
import io.github._3b5alek.cars_3b5alek.road.AsphaltBlock;
import io.github._3b5alek.cars_3b5alek.road.AsphaltLayerBlock;
import io.github._3b5alek.cars_3b5alek.road.CurbBlock;
import io.github._3b5alek.cars_3b5alek.road.SidewalkBlock;
import io.github._3b5alek.cars_3b5alek.road.SidewalkLayerBlock;
import net.minecraft.world.level.block.Block;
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

    public static final DeferredBlock<Block> OIL_DEPOSIT = BLOCKS.registerSimpleBlock("oil_deposit",
            properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3.0F, 3.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<FuelMachineBlock> FUEL_MACHINE =
            BLOCKS.registerBlock("fuel_machine", FuelMachineBlock::new, ModBlocks::machineProperties);
    public static final DeferredBlock<FuelTankBlock> FUEL_TANK =
            BLOCKS.registerBlock("fuel_storage", FuelTankBlock::new, ModBlocks::machineProperties);
    public static final DeferredBlock<FuelPipeBlock> FUEL_PIPE =
            BLOCKS.registerBlock("fuel_pipe", FuelPipeBlock::new, ModBlocks::machineProperties);
    public static final DeferredBlock<FuelStationBlock> FUEL_STATION =
            BLOCKS.registerBlock("fuel_station", FuelStationBlock::new, ModBlocks::machineProperties);

    private static BlockBehaviour.Properties machineProperties(BlockBehaviour.Properties properties) {
        // Their shapes are not full cubes, so what is behind them still has to be drawn.
        return properties.mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion();
    }

    public static final DeferredBlock<GarageBenchBlock> GARAGE_BENCH =
            BLOCKS.registerBlock("garage_bench", properties -> new GarageBenchBlock(properties, false),
                    ModBlocks::benchProperties);
    public static final DeferredBlock<GarageBenchBlock> LARGE_GARAGE_BENCH =
            BLOCKS.registerBlock("large_garage_bench", properties -> new GarageBenchBlock(properties, true),
                    ModBlocks::benchProperties);

    private static BlockBehaviour.Properties benchProperties(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.COLOR_RED)
                .strength(2.0F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion();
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
