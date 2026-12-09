package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.craft.BoatBuild;
import io.github._3b5alek.cars_3b5alek.craft.BoatType;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarCategory;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import io.github._3b5alek.cars_3b5alek.vehicle.CarSet;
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

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarCategory;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import io.github._3b5alek.cars_3b5alek.vehicle.CarSet;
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
        names.addAll(List.of("garage", "boats", "boat_parts", "frames", "drive", "body", "components"));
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
        // Each vehicle in each of its sets, side by side: three vehicles fill a row.
        for (CarCategory category : CarCategory.values()) {
            List<ItemStack> cars = new ArrayList<>();
            for (CarBody body : CarBody.values()) {
                if (body.category == category) {
                    for (CarSet set : CarSet.values()) {
                        cars.add(CarItem.stack(set.build(body)));
                    }
                }
            }
            group(output, category.id(), cars);
        }
        group(output, "garage", stacks(ModItems.GARAGE_BENCH.get(), ModItems.LARGE_GARAGE_BENCH.get(),
                ModItems.OIL_DEPOSIT.get(), ModItems.PUMP_JACK.get(),
                ModItems.REFINERY.get(), ModItems.FUEL_STATION.get(), ModItems.EMPTY_CAN.get(),
                ModItems.CRUDE_CAN.get(), ModItems.FUEL_CAN.get()));
        // The boatyard, each boat as it comes, then each fully fitted.
        List<ItemStack> boats = new ArrayList<>(stacks(ModItems.BOATYARD.get()));
        ModItems.BOATS.values().forEach(item -> boats.add(new ItemStack(item.get())));
        ModItems.BOATS.forEach((type, item) -> boats.add(fitted(type, item.get())));
        group(output, "boats", boats);
        group(output, "boat_parts",
                ModItems.BOAT_PARTS.values().stream().map(item -> new ItemStack(item.get())).toList());
        group(output, "frames", parts(CarPartKind.Slot.FRAME));
        group(output, "drive", parts(CarPartKind.Slot.ENGINE, CarPartKind.Slot.GEARBOX, CarPartKind.Slot.TURBO,
                CarPartKind.Slot.WHEEL, CarPartKind.Slot.TANK));
        group(output, "body", parts(CarPartKind.Slot.PANELS, CarPartKind.Slot.SPOILER, CarPartKind.Slot.STORAGE,
                CarPartKind.Slot.SEATS, CarPartKind.Slot.GLASS, CarPartKind.Slot.LIGHTS));
        group(output, "components", ModItems.COMPONENTS.stream().map(item -> new ItemStack(item.get())).toList());
    }

    /** A boat with the best of everything it takes. */
    private static ItemStack fitted(BoatType type, ItemLike item) {
        BoatBuild best = type.rowed() ? new BoatBuild(1, 0, 0, 3, 0, type.maxHold)
                : new BoatBuild(3, 3, 3, 3, 3, type.maxHold);
        ItemStack stack = new ItemStack(item);
        stack.set(ModDataComponents.BOAT_BUILD.get(), best.pack());
        stack.set(DataComponents.ITEM_NAME,
                Component.translatable("car_set." + CarsMod.MODID + ".fitted", Component.literal(type.title)));
        return stack;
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
