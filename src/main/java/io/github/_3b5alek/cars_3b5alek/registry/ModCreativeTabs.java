package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.road.RoadSignItem;
import io.github._3b5alek.cars_3b5alek.road.SignDesign;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarCategory;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;


/**
 * One tab, split into groups: each starts on a fresh row under a heading. The headings are drawn
 * by client.TabHeadings over a row of invisible fillers.
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CarsMod.MODID);

    /** Slots across the creative screen. */
    private static final int ROW = 9;

    /** The groups in order; their names in the language file go by this number. */
    public static final List<String> GROUPS = groups();

    private static List<String> groups() {
        List<String> names = new ArrayList<>();
        names.add("roads");
        for (CarCategory category : CarCategory.values()) {
            names.add(category.id());
        }
        names.addAll(List.of("garage", "frames", "drive", "body", "components", "street"));
        return List.copyOf(names);
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + CarsMod.MODID))
                    .icon(() -> ModItems.ASPHALT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> fill(output))
                    .build());

    private static void fill(CreativeModeTab.Output output) {
        group(output, "roads", stacks(ModItems.ASPHALT.get(), ModItems.ASPHALT_LAYER.get(), ModItems.SIDEWALK.get(),
                ModItems.SIDEWALK_LAYER.get(), ModItems.CURB.get(), ModItems.PAINT_ROLLER.get(),
                ModItems.ROAD_TOOL.get()));
        List<ItemStack> street = new ArrayList<>(stacks(ModItems.STREET_LAMP.get(), ModItems.LANTERN_POST.get(),
                ModItems.TRAFFIC_LIGHT.get(), ModItems.RACE_POST.get(), ModItems.BARRIER.get(), ModItems.SIGN_MAKER.get()));
        SignDesign.PRESETS.forEach(preset -> street.add(RoadSignItem.of(preset.design())));
        group(output, "street", street);
        // Each vehicle once, in its plain form: faster or off-road versions are built in the garage.
        for (CarCategory category : CarCategory.values()) {
            List<ItemStack> cars = new ArrayList<>();
            for (CarBody body : CarBody.values()) {
                if (body.category == category) {
                    cars.add(CarItem.stack(CarBuild.basic(body)));
                }
            }
            group(output, category.id(), cars);
        }
        group(output, "garage", stacks(ModItems.GARAGE_BENCH.get(), ModItems.PAINT_SHOP.get(), ModItems.CAR_KEY.get(),
                ModItems.GARAGE_DOOR.get(), ModItems.DEALER_DESK.get(), ModItems.COIN.get(),
                ModItems.FLUID_PUMP.get(), ModItems.FUEL_REFINERY.get(), ModItems.FUEL_PIPE.get(),
                ModItems.SMALL_TANK.get(), ModItems.LARGE_TANK.get(), ModItems.FUEL_STATION.get(),
                ModItems.LOADING_ARM.get(), ModItems.TANK_TRAILER.get(), ModItems.OIL_BUCKET.get(),
                ModItems.FUEL_BUCKET.get(), ModItems.EMPTY_CAN.get(),
                ModItems.FUEL_CAN.get()));
        group(output, "frames", parts(CarPartKind.Slot.FRAME));
        group(output, "drive", parts(CarPartKind.Slot.ENGINE, CarPartKind.Slot.GEARBOX, CarPartKind.Slot.TURBO,
                CarPartKind.Slot.WHEEL, CarPartKind.Slot.TANK));
        group(output, "body", parts(CarPartKind.Slot.PANELS, CarPartKind.Slot.SPOILER, CarPartKind.Slot.STORAGE,
                CarPartKind.Slot.SEATS, CarPartKind.Slot.GLASS, CarPartKind.Slot.LIGHTS));
        group(output, "components", ModItems.COMPONENTS.stream().map(item -> new ItemStack(item.get())).toList());
    }

    private static List<ItemStack> stacks(ItemLike... items) {
        return Arrays.stream(items).map(ItemStack::new).toList();
    }

    private static List<ItemStack> parts(CarPartKind.Slot... slots) {
        List<ItemStack> parts = new ArrayList<>();
        for (CarPartKind.Slot slot : slots) {
            for (CarPartKind kind : CarPartKind.values()) {
                if (kind.slot == slot) {
                    parts.add(new ItemStack(ModItems.part(kind)));
                }
            }
        }
        return parts;
    }

    /** A heading row, the group's items, and fillers to the end of the last row. */
    private static void group(CreativeModeTab.Output output, String name, List<ItemStack> items) {
        if (items.isEmpty()) {
            return;
        }
        int first = GROUPS.indexOf(name) * 1000;
        for (int i = 0; i < ROW; i++) {
            output.accept(filler(first + i, i == 0), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
        }
        items.forEach(output::accept);
        for (int i = items.size(); i % ROW != 0; i++) {
            output.accept(filler(first + 100 + i, false), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
        }
    }

    private static ItemStack filler(int number, boolean named) {
        ItemStack stack = new ItemStack(ModItems.TAB_LABEL.get());
        stack.set(ModDataComponents.TAB_LABEL.get(), number);
        if (!named) {
            stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, TooltipDisplay.DEFAULT.hiddenComponents()));
        }
        return stack;
    }

    private ModCreativeTabs() {
    }
}
