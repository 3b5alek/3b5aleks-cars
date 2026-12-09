package io.github._3b5alek.cars_3b5alek.road;

import java.util.function.Consumer;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A road sign to put up; its design rides along as a data component. */
public class RoadSignItem extends BlockItem {
    public RoadSignItem(Block block, Properties properties) {
        super(block, properties.component(ModDataComponents.SIGN_DESIGN.get(), SignDesign.DEFAULT));
    }

    public static ItemStack of(SignDesign design) {
        ItemStack stack = new ItemStack(ModItems.ROAD_SIGN.get());
        stack.set(ModDataComponents.SIGN_DESIGN.get(), design.clean());
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        SignDesign design = stack.getOrDefault(ModDataComponents.SIGN_DESIGN.get(), SignDesign.DEFAULT);
        String key = "sign." + CarsMod.MODID + ".";
        lines.accept(Component.translatable(key + "shape." + design.shape().getSerializedName())
                .append(", ").append(Component.translatable(key + "colour." + design.colour().getSerializedName()))
                .withStyle(ChatFormatting.GRAY));
        for (String line : design.lines()) {
            if (!line.isEmpty()) {
                lines.accept(Component.literal("\"" + line + "\"").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        lines.accept(Component.translatable(key + "hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
