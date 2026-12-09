package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.fuel.FluidPumpMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** A gauge for the bucket the pump holds, and one line saying what it is doing. */
public class FluidPumpScreen extends AbstractContainerScreen<FluidPumpMenu> {
    public FluidPumpScreen(FluidPumpMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 90);
        this.inventoryLabelY = -1000;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        boolean lava = this.menu.kind() == 2;
        Gauges.gauge(graphics, this.font, x + 24, y + 28, 36, this.menu.amount(), 1000,
                lava ? 0xFFF07818 : 0xFF1C1822, lava ? 0xFFFFC850 : 0xFF6A5C8A,
                Component.translatable("gui.cars_3b5alek.tank"));
        String key = this.menu.stoppedByRedstone() ? "stopped" : !this.menu.source() ? "no_pool"
                : this.menu.amount() >= 1000 ? "full" : "pumping";
        // Wrapped to the space right of the gauge, so long lines never leave the panel.
        int line = y + 30;
        for (var part : this.font.split(Component.translatable("gui.cars_3b5alek.pump." + key), 108)) {
            graphics.text(this.font, part, x + 56, line, 0xFF303030, false);
            line += 10;
        }
        for (var part : this.font.split(Component.translatable("gui.cars_3b5alek.pump.hint." + key), 108)) {
            graphics.text(this.font, part, x + 56, line + 4, 0xFF606060, false);
            line += 10;
        }
    }
}
