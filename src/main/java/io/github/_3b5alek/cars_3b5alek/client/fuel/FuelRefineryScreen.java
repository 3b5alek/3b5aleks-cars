package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.fuel.FuelRefineryBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.FuelRefineryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Oil and lava buckets on the left, the fuel bucket on the right, a gauge with a percent for each tank. */
public class FuelRefineryScreen extends AbstractContainerScreen<FuelRefineryMenu> {
    public FuelRefineryScreen(FuelRefineryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        Gauges.slots(graphics, x, y, this.menu.slots);
        Gauges.gauge(graphics, this.font, x + 54, y + 28, 36, this.menu.oil(), FuelRefineryBlockEntity.OIL_MAX,
                0xFF1C1822, 0xFF6A5C8A, Component.translatable("gui.cars_3b5alek.oil"));
        Gauges.gauge(graphics, this.font, x + 78, y + 28, 36, this.menu.lava(), FuelRefineryBlockEntity.LAVA_MAX,
                0xFFF07818, 0xFFFFC850, Component.translatable("gui.cars_3b5alek.lava"));
        Gauges.gauge(graphics, this.font, x + 110, y + 28, 36, this.menu.fuel(), FuelRefineryBlockEntity.FUEL_MAX,
                0xFFE8BE28, 0xFFFFE890, Component.translatable("gui.cars_3b5alek.fuel"));
        // Progress arrow between the lava gauge and the fuel gauge.
        graphics.fill(x + 94, y + 44, x + 106, y + 50, 0xFF777777);
        graphics.fill(x + 94, y + 44, x + 94 + 12 * this.menu.progress() / 100, y + 50, 0xFF3CB44B);
    }
}
