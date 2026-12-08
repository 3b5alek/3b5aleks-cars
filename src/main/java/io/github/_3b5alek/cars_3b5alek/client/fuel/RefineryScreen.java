package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.fuel.RefineryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** In the garage screen's plain style: input over coal, an arrow, the inner tank, cans under fuel. */
public class RefineryScreen extends AbstractContainerScreen<RefineryMenu> {
    public RefineryScreen(RefineryMenu menu, Inventory inventory, Component title) {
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
        // Coal left, as a flame that sinks.
        graphics.fill(x + 48, y + 38, x + 56, y + 50, 0xFF777777);
        graphics.fill(x + 48, y + 50 - 12 * this.menu.coal() / 100, x + 56, y + 50, 0xFFF08828);
        // Progress.
        graphics.fill(x + 66, y + 23, x + 90, y + 29, 0xFF777777);
        graphics.fill(x + 66, y + 23, x + 66 + 24 * this.menu.progress() / 100, y + 29, 0xFF3CB44B);
        // The inner tank.
        graphics.fill(x + 95, y + 18, x + 108, y + 70, 0xFF555555);
        graphics.fill(x + 96, y + 19, x + 107, y + 69, 0xFF2A2A30);
        graphics.fill(x + 96, y + 69 - 50 * this.menu.stored() / 100, x + 107, y + 69, 0xFFE0A028);
    }
}
