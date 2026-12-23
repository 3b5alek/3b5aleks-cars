package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.road.SignMakerMenu;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.GarageMenu;
import io.github._3b5alek.cars_3b5alek.fuel.FluidPumpMenu;
import io.github._3b5alek.cars_3b5alek.vehicle.CarMenu;
import io.github._3b5alek.cars_3b5alek.fuel.FuelRefineryMenu;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStationMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Menus: the server's half of a screen with slots. */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CarsMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<GarageMenu>> GARAGE =
            MENUS.register("garage_bench", () -> IMenuTypeExtension.create(
                    (id, inventory, extra) -> new GarageMenu(id, inventory, extra.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<io.github._3b5alek.cars_3b5alek.garage.PaintShopMenu>> PAINT_SHOP =
            MENUS.register("paint_shop", () -> IMenuTypeExtension.create((id, inventory, extra) ->
                    new io.github._3b5alek.cars_3b5alek.garage.PaintShopMenu(id, inventory, extra.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<io.github._3b5alek.cars_3b5alek.money.DealerMenu>> DEALER =
            MENUS.register("dealer", () -> IMenuTypeExtension.create(io.github._3b5alek.cars_3b5alek.money.DealerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<FuelRefineryMenu>> FUEL_REFINERY =
            MENUS.register("fuel_refinery", () -> new MenuType<>(FuelRefineryMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<FluidPumpMenu>> FLUID_PUMP =
            MENUS.register("fluid_pump", () -> new MenuType<>(FluidPumpMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<io.github._3b5alek.cars_3b5alek.fuel.StorageTankMenu>> STORAGE_TANK =
            MENUS.register("storage_tank", () -> new MenuType<>(io.github._3b5alek.cars_3b5alek.fuel.StorageTankMenu::new,
                    FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<FuelStationMenu>> FUEL_STATION =
            MENUS.register("fuel_station", () -> new MenuType<>(FuelStationMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<io.github._3b5alek.cars_3b5alek.fuel.LoadingArmMenu>>
            LOADING_ARM = MENUS.register("loading_arm", () -> new MenuType<>(
                    io.github._3b5alek.cars_3b5alek.fuel.LoadingArmMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerMenu>>
            TANK_TRAILER = MENUS.register("tank_trailer", () -> new MenuType<>(
                    io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<CarMenu>> CAR =
            MENUS.register("car", () -> IMenuTypeExtension.create((id, inventory, buf) -> new CarMenu(id, inventory, buf)));

    public static final DeferredHolder<MenuType<?>, MenuType<SignMakerMenu>> SIGN_MAKER =
            MENUS.register("sign_maker", () -> IMenuTypeExtension.create(SignMakerMenu::fromNetwork));

    private ModMenus() {
    }
}
