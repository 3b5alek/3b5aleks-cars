package io.github._3b5alek.cars_3b5alek.client;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Draws a heading bar over each group's first row in the creative tab. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class TabHeadings {
    private TabHeadings() {
    }

    @SubscribeEvent
    static void draw(ScreenEvent.Render.Foreground event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen screen)) {
            return;
        }
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        for (Slot slot : screen.getMenu().slots) {
            ItemStack stack = slot.getItem();
            // The first filler of a heading row carries the bar for the whole row.
            if (!stack.is(ModItems.TAB_LABEL.get())
                    || stack.getOrDefault(ModDataComponents.TAB_LABEL.get(), 0) % 1000 != 0) {
                continue;
            }
            int x = screen.getLeftPos() + slot.x - 1;
            int y = screen.getTopPos() + slot.y - 1;
            graphics.fill(x, y, x + 9 * 18, y + 18, 0xFF3A3C44);
            graphics.fill(x, y + 16, x + 9 * 18, y + 18, 0xFFC03028);
            graphics.text(Minecraft.getInstance().font, stack.getHoverName(), x + 5, y + 4, 0xFFFFFFFF, true);
        }
    }
}
