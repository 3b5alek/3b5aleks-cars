package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.fuel.StorageTankMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** A gauge for the whole tank, what it holds in buckets, and the bucket slots with an arrow between them. */
public class StorageTankScreen extends AbstractContainerScreen<StorageTankMenu> {
    public StorageTankScreen(StorageTankMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 180);
        this.inventoryLabelY = 87;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        Gauges.slots(graphics, x, y, this.menu.slots);
        boolean oil = this.menu.kind() == 2;
        String kind = this.menu.kind() == 0 ? "empty" : oil ? "oil" : "fuel";
        Gauges.gauge(graphics, this.font, x + 14, y + 30, 40, (int) (this.menu.amount() * 10),
                (int) (this.menu.capacity() * 10), oil ? 0xFF1C1822 : 0xFFC89A18, oil ? 0xFF6A5C8A : 0xFFF0D060,
                Component.translatable("gui.cars_3b5alek.tank_kind." + kind));
        // The arrow from the bucket going in to the bucket coming out.
        graphics.fill(x + 102, y + 37, x + 126, y + 39, 0xFF707070);
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + 122 + i, y + 34 + i, x + 123 + i, y + 42 - i, 0xFF707070);
        }
        String held = String.format(Locale.ROOT, "%.1f / %.0f", this.menu.amount(), this.menu.capacity());
        graphics.text(this.font, Component.translatable("gui.cars_3b5alek.tank.buckets", held), x + 40, y + 54,
                0xFF303030, false);
        if (!this.menu.complete()) {
            int line = y + 64;
            for (var part : this.font.split(Component.translatable("tank.cars_3b5alek.incomplete"), 128)) {
                graphics.text(this.font, part, x + 40, line, 0xFFA03020, false);
                line += 9;
            }
        } else {
            graphics.text(this.font, Component.translatable("gui.cars_3b5alek.tank.hint"), x + 40, y + 65,
                    0xFF707070, false);
        }
    }
}
