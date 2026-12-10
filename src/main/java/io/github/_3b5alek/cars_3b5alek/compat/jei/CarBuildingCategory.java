package io.github._3b5alek.cars_3b5alek.compat.jei;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * How the Garage Bench builds a vehicle: its frame and the parts every vehicle needs (any level of each; the
 * slot cycles through them), then the optional parts. One page per body, found by looking up that vehicle.
 */
public class CarBuildingCategory implements IRecipeCategory<CarBody> {
    public static final IRecipeType<CarBody> TYPE = IRecipeType.create(CarsMod.MODID, "car_building", CarBody.class);
    private static final int SLOT = 18;
    private static final int OPTIONAL_Y = 46;

    private final IDrawable icon;
    private final IDrawable arrow;

    public CarBuildingCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemLike(ModItems.GARAGE_BENCH.get());
        this.arrow = gui.createAnimatedRecipeArrow(60);
    }

    @Override
    public IRecipeType<CarBody> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei." + CarsMod.MODID + ".car_building");
    }

    @Override
    public int getWidth() {
        return 150;
    }

    @Override
    public int getHeight() {
        return 76;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CarBody body, IFocusGroup focuses) {
        // Needed: frame, engine, gearbox, tank / seats, panels, glass, lights; wheels below them.
        CarPartKind.Slot[] needed = {CarPartKind.Slot.FRAME, CarPartKind.Slot.ENGINE, CarPartKind.Slot.GEARBOX,
                CarPartKind.Slot.TANK, CarPartKind.Slot.SEATS, CarPartKind.Slot.PANELS, CarPartKind.Slot.GLASS,
                CarPartKind.Slot.LIGHTS};
        for (int i = 0; i < needed.length; i++) {
            builder.addInputSlot(1 + (i % 4) * SLOT, 1 + (i / 4) * SLOT).setStandardSlotBackground()
                    .addItemStacks(parts(needed[i], body, 1));
        }
        // Wheels sit on the row with the optional parts, apart from them.
        builder.addInputSlot(1, OPTIONAL_Y + 10).setStandardSlotBackground()
                .addItemStacks(parts(CarPartKind.Slot.WHEEL, body, body.wheels));
        CarPartKind.Slot[] optional = {CarPartKind.Slot.TURBO, CarPartKind.Slot.SPOILER, CarPartKind.Slot.STORAGE};
        for (int i = 0; i < optional.length; i++) {
            List<ItemStack> stacks = parts(optional[i], body, 1);
            if (!stacks.isEmpty()) {
                builder.addInputSlot(45 + i * SLOT, OPTIONAL_Y + 10).setStandardSlotBackground()
                        .addItemStacks(stacks);
            }
        }
        builder.addOutputSlot(124, 19).setOutputSlotBackground().addItemStack(CarItem.stack(CarBuild.basic(body)));
    }

    /** Every part that fits this place on this body, each as a stack of how many it takes. */
    private static List<ItemStack> parts(CarPartKind.Slot slot, CarBody body, int count) {
        List<ItemStack> stacks = new ArrayList<>();
        for (CarPartKind kind : CarPartKind.values()) {
            if (kind.slot != slot) {
                continue;
            }
            if (slot == CarPartKind.Slot.FRAME && kind.value != body.ordinal()
                    || slot == CarPartKind.Slot.STORAGE && kind.value > body.maxStorage) {
                continue;
            }
            stacks.add(new ItemStack(ModItems.part(kind), count));
        }
        return stacks;
    }

    @Override
    public void draw(CarBody body, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX,
            double mouseY) {
        arrow.draw(graphics, 86, 19);
        var font = Minecraft.getInstance().font;
        graphics.text(font, Component.translatable("jei." + CarsMod.MODID + ".car_building.wheels"), 1, OPTIONAL_Y,
                0xFF606060, false);
        graphics.text(font, Component.translatable("jei." + CarsMod.MODID + ".car_building.optional"), 45,
                OPTIONAL_Y, 0xFF606060, false);
    }
}
