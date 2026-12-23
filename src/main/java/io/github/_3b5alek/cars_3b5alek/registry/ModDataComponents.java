package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.road.SignDesign;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import io.github._3b5alek.cars_3b5alek.road.RoadLine;
import io.github._3b5alek.cars_3b5alek.road.RoadSelection;
import io.github._3b5alek.cars_3b5alek.road.RoadToolSettings;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data components: extra information saved on one particular item stack. */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CarsMod.MODID);

    /** The line style a paint roller is set to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RoadLine>> ROAD_LINE =
            COMPONENTS.registerComponentType("road_line", builder -> builder
                    .persistent(RoadLine.CODEC)
                    .networkSynchronized(RoadLine.STREAM_CODEC));

    /** What a Road Tool is set to build. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RoadToolSettings>> ROAD_TOOL =
            COMPONENTS.registerComponentType("road_tool_settings", builder -> builder
                    .persistent(RoadToolSettings.CODEC)
                    .networkSynchronized(RoadToolSettings.STREAM_CODEC));

    /** The points chosen with a Road Tool so far. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RoadSelection>> ROAD_SELECTION =
            COMPONENTS.registerComponentType("road_selection", builder -> builder
                    .persistent(RoadSelection.CODEC)
                    .networkSynchronized(RoadSelection.STREAM_CODEC));

    /** What a car item is made of, as the number from CarBuild.pack(). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CAR_BUILD =
            COMPONENTS.registerComponentType("car_build", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** What a road sign shows. */
    /** The station a fuel nozzle was taken from. */
    /** Millibuckets of fuel in a tank trailer picked up as an item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TRAILER_FUEL =
            COMPONENTS.registerComponentType("trailer_fuel", builder -> builder
                    .persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.BlockPos>> NOZZLE_STATION =
            COMPONENTS.registerComponentType("nozzle_station", builder -> builder
                    .persistent(net.minecraft.core.BlockPos.CODEC)
                    .networkSynchronized(net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SignDesign>> SIGN_DESIGN =
            COMPONENTS.registerComponentType("sign_design", builder -> builder
                    .persistent(SignDesign.CODEC)
                    .networkSynchronized(SignDesign.STREAM_CODEC));

    /** How much is left in a jerry can. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CAN_FUEL =
            COMPONENTS.registerComponentType("can_fuel", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** A car item's fuel and number plate. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CarExtras>> CAR_EXTRAS =
            COMPONENTS.registerComponentType("car_extras", builder -> builder
                    .persistent(CarExtras.CODEC)
                    .networkSynchronized(CarExtras.STREAM_CODEC));

    /** How worn a wheel taken off a car is; see CarExtras.wear. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TYRE_WEAR =
            COMPONENTS.registerComponentType("tyre_wear", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Which filler of the creative tab a stack is; see TabLabelItem. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TAB_LABEL =
            COMPONENTS.registerComponentType("tab_label", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Which car a key fits; a key without it is blank. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github._3b5alek.cars_3b5alek.vehicle.CarKeyItem.Cut>>
            KEY_CUT = COMPONENTS.registerComponentType("key_cut", builder -> builder
                    .persistent(io.github._3b5alek.cars_3b5alek.vehicle.CarKeyItem.Cut.CODEC)
                    .networkSynchronized(io.github._3b5alek.cars_3b5alek.vehicle.CarKeyItem.Cut.STREAM_CODEC));

    private ModDataComponents() {
    }
}
