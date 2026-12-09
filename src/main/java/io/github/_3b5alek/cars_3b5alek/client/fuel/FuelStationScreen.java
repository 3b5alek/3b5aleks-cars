package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.fuel.FuelStationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Buckets and cans at the sides, the tank gauge, and a button that fuels the nearest car. */
public class FuelStationScreen extends AbstractContainerScreen<FuelStationMenu> {
    public FuelStationScreen(FuelStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 180);
        this.inventoryLabelY = 180 - 94;
    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cars_3b5alek.station.fuel_car"),
                        button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                                FuelStationMenu.FUEL_CAR))
                .bounds(this.leftPos + 46, this.topPos + 66, 84, 18).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        Gauges.slots(graphics, x, y, this.menu.slots);
        Component buckets = Component.translatable("gui.cars_3b5alek.station.buckets", this.menu.amount() / 1000,
                this.menu.capacity() / 1000);
        graphics.text(this.font, buckets, x + 88 - this.font.width(buckets) / 2, y + 18, 0xFF303030, false);
        Gauges.bar(graphics, this.font, x + 52, y + 28, 72, this.menu.amount(), this.menu.capacity(), 0xFFC89A18);
        Component storage = this.menu.storedBuckets() < 0 ? Component.translatable("gui.cars_3b5alek.station.no_storage")
                : Component.translatable("gui.cars_3b5alek.station.storage", this.menu.storedBuckets(),
                        this.menu.storageBuckets());
        graphics.text(this.font, storage, x + 88 - this.font.width(storage) / 2, y + 45, 0xFF2A5A8A, false);
        Component car = this.menu.carPercent() < 0 ? Component.translatable("gui.cars_3b5alek.station.no_car")
                : Component.translatable("gui.cars_3b5alek.station.car", this.menu.carPercent());
        graphics.text(this.font, car, x + 88 - this.font.width(car) / 2, y + 56, 0xFF606060, false);
    }
}
