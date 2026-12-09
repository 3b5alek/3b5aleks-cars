package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.fuel.FuelRefineryBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.FuelRefineryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Oil and lava on the left, fuel on the right, with a tank gauge for each and an arrow between. */
public class FuelRefineryScreen extends AbstractContainerScreen<FuelRefineryMenu> {
    public FuelRefineryScreen(FuelRefineryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + this.imageWidth - 1, y + this.imageHeight - 1, 0xFFFFFFFF);
        graphics.fill(x + 2, y + 2, x + this.imageWidth - 1, y + this.imageHeight - 1, 0xFFC6C6C6);
        for (Slot slot : this.menu.slots) {
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF555555);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 17, y + slot.y + 17, 0xFFFFFFFF);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }
        gauge(graphics, x + 50, y + 18, this.menu.oil(), FuelRefineryBlockEntity.OIL_MAX, 0xFF1C1822, 0xFF6A5C8A);
        gauge(graphics, x + 72, y + 18, this.menu.lava(), FuelRefineryBlockEntity.LAVA_MAX, 0xFFF07818, 0xFFFFC850);
        gauge(graphics, x + 114, y + 18, this.menu.fuel(), FuelRefineryBlockEntity.FUEL_MAX, 0xFFE8BE28, 0xFFFFE890);
        // Progress arrow between the tanks.
        graphics.fill(x + 90, y + 40, x + 108, y + 46, 0xFF777777);
        graphics.fill(x + 90, y + 40, x + 90 + 18 * this.menu.progress() / 100, y + 46, 0xFF3CB44B);
        graphics.text(this.font, Component.translatable("gui.cars_3b5alek.oil"), x + 46, y + 8, 0xFF404040, false);
        graphics.text(this.font, Component.translatable("gui.cars_3b5alek.lava"), x + 68, y + 8, 0xFF404040, false);
        graphics.text(this.font, Component.translatable("gui.cars_3b5alek.fuel"), x + 110, y + 8, 0xFF404040, false);
    }

    /** A tall tank gauge 14 wide, 52 high, filled from the bottom. */
    private static void gauge(GuiGraphicsExtractor graphics, int x, int y, int value, int max, int colour,
            int shine) {
        graphics.fill(x, y, x + 16, y + 54, 0xFF555555);
        graphics.fill(x + 1, y + 1, x + 15, y + 53, 0xFF2A2A30);
        int height = 52 * Math.min(value, max) / max;
        graphics.fill(x + 1, y + 53 - height, x + 15, y + 53, colour);
        if (height > 2) {
            graphics.fill(x + 2, y + 53 - height, x + 4, y + 53, shine);
        }
    }
}
