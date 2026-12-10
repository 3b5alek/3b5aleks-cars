package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** How much fuel the trailer holds, whether a truck has it, and a button to let go. */
public class TankTrailerScreen extends AbstractContainerScreen<TankTrailerMenu> {
    private Button unhitch;

    public TankTrailerScreen(TankTrailerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 100);
        this.inventoryLabelY = -1000;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui." + CarsMod.MODID + ".trailer." + key, args);
    }

    @Override
    protected void init() {
        super.init();
        unhitch = this.addRenderableWidget(Button.builder(text("unhitch"), b -> this.minecraft.gameMode
                .handleInventoryButtonClick(this.menu.containerId, TankTrailerMenu.UNHITCH))
                .bounds(this.leftPos + 8, this.topPos + 74, 80, 16).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        unhitch.active = this.menu.hitched();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        Gauges.gauge(graphics, this.font, x + 152, y + 22, 54, this.menu.fuel(), this.menu.capacity(), 0xFFE8BE28,
                0xFFFFE080, Component.translatable("gui." + CarsMod.MODID + ".tank"));
        graphics.text(this.font, text("fuel", this.menu.fuel() / 1000, this.menu.capacity() / 1000), x + 8, y + 24,
                0xFF303030, false);
        int percent = Math.round(100F * this.menu.fuel() / Math.max(1, this.menu.capacity()));
        graphics.text(this.font, text("percent", percent), x + 8, y + 36, 0xFF303030, false);
        graphics.text(this.font, text(this.menu.hitched() ? "hitched" : "free"), x + 8, y + 52, 0xFF505050, false);
    }
}
