package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.GarageMenu;
import net.minecraft.core.registries.Registries;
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

    private ModMenus() {
    }
}
