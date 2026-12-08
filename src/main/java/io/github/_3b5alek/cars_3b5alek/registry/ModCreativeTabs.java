package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CarsMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + CarsMod.MODID))
                    .icon(() -> ModItems.ASPHALT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.ASPHALT.get());
                        output.accept(ModItems.ASPHALT_LAYER.get());
                        output.accept(ModItems.SIDEWALK.get());
                        output.accept(ModItems.SIDEWALK_LAYER.get());
                        output.accept(ModItems.CURB.get());
                        output.accept(ModItems.PAINT_ROLLER.get());
                        output.accept(ModItems.ROAD_TOOL.get());
                        addCars(output);
                        output.accept(ModItems.GARAGE_BENCH.get());
                        ModItems.COMPONENTS.forEach(component -> output.accept(component.get()));
                        ModItems.PARTS.values().forEach(part -> output.accept(part.get()));
                    })
                    .build());

    /**
     * The five basic cars, then ready-made examples to look at until the workbench can build them.
     * Arguments of CarBuild: body, wheels, engine, turbo, spoiler, panels, storage, gearbox.
     */
    private static void addCars(CreativeModeTab.Output output) {
        for (CarBody body : CarBody.values()) {
            output.accept(CarItem.stack(CarBuild.basic(body)));
        }
        for (CarBuild example : new CarBuild[] {
                new CarBuild(CarBody.COUPE, 1, 3, 3, 3, 3, 0, 3),
                new CarBuild(CarBody.SEDAN, 2, 3, 2, 0, 0, 0),
                new CarBuild(CarBody.CLASSIC, 0, 3, 3, 0, 0, 0),
                new CarBuild(CarBody.ROADSTER, 1, 2, 1, 2, 2, 0),
                new CarBuild(CarBody.HATCHBACK, 2, 2, 0, 1, 1, 0),
                new CarBuild(CarBody.SEDAN, 0, 1, 0, 0, 0, 1),
                new CarBuild(CarBody.SEDAN, 0, 1, 0, 0, 0, 2),
                new CarBuild(CarBody.SEDAN, 0, 1, 0, 0, 0, 3)}) {
            output.accept(CarItem.stack(example));
        }
    }

    private ModCreativeTabs() {
    }
}
