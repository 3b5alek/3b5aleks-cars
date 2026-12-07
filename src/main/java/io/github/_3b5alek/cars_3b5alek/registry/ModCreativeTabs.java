package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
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
                        output.accept(ModItems.CAR.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
