package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.GarageBenchBlock;
import io.github._3b5alek.cars_3b5alek.road.AsphaltBlock;
import io.github._3b5alek.cars_3b5alek.road.AsphaltLayerBlock;
import io.github._3b5alek.cars_3b5alek.road.CurbBlock;
import io.github._3b5alek.cars_3b5alek.road.SidewalkBlock;
import io.github._3b5alek.cars_3b5alek.road.SidewalkLayerBlock;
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

    public static final DeferredBlock<GarageBenchBlock> GARAGE_BENCH =
            BLOCKS.registerBlock("garage_bench", GarageBenchBlock::new, properties -> properties
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion());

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
