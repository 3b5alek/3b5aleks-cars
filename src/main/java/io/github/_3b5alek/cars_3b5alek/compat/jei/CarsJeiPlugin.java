package io.github._3b5alek.cars_3b5alek.compat.jei;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ItemLike;

/**
 * Pages in JEI for the machines that do not use crafting recipes: what goes in, what comes out,
 * and how they connect. JEI finds this class by its annotation; without JEI it is never loaded.
 */
@JeiPlugin
public class CarsJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(CarsMod.MODID, "jei");
    }

    @Override
    public void registerItemSubtypes(mezz.jei.api.registration.ISubtypeRegistration registration) {
        // Each vehicle is its own entry, so looking one up shows how to build that one.
        registration.registerSubtypeInterpreter(ModItems.CAR.get(),
                (stack, context) -> io.github._3b5alek.cars_3b5alek.vehicle.CarItem.build(stack).body());
    }

    @Override
    public void registerCategories(mezz.jei.api.registration.IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new CarBuildingCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(mezz.jei.api.registration.IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(CarBuildingCategory.TYPE, ModItems.GARAGE_BENCH.get());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(CarBuildingCategory.TYPE,
                java.util.List.of(io.github._3b5alek.cars_3b5alek.vehicle.CarBody.values()));
        info(registration, ModItems.FUEL_REFINERY.get(), "refinery");
        info(registration, ModItems.GARAGE_BENCH.get(), "garage_bench");
        info(registration, ModItems.PAINT_SHOP.get(), "paint_shop");
        info(registration, ModItems.FLUID_PUMP.get(), "pump");
        info(registration, ModItems.FUEL_STATION.get(), "station");
        info(registration, ModItems.STORAGE_TANK.get(), "storage_tank");
        info(registration, ModItems.FUEL_CAN.get(), "fuel_can");
        info(registration, ModItems.EMPTY_CAN.get(), "fuel_can");
        info(registration, ModItems.OIL_BUCKET.get(), "oil");
        info(registration, ModItems.STREET_LAMP.get(), "street_lamp");
        info(registration, ModItems.LANTERN_POST.get(), "lantern_post");
        info(registration, ModItems.TRAFFIC_LIGHT.get(), "traffic_light");
        info(registration, ModItems.RACE_POST.get(), "race_post");
        info(registration, ModItems.BARRIER.get(), "barrier");
        info(registration, ModItems.GARAGE_DOOR.get(), "garage_door");
        info(registration, ModItems.DEALER_DESK.get(), "dealer_desk");
        info(registration, ModItems.CAR_KEY.get(), "car_key");
        info(registration, ModItems.part(io.github._3b5alek.cars_3b5alek.garage.CarPartKind.SNOW_WHEEL), "snow_wheel");
        info(registration, ModItems.SIGN_MAKER.get(), "sign_maker");
        info(registration, ModItems.ROAD_SIGN.get(), "road_sign");
    }

    private static void info(IRecipeRegistration registration, ItemLike item, String key) {
        registration.addIngredientInfo(item, Component.translatable("jei." + CarsMod.MODID + "." + key));
    }
}
