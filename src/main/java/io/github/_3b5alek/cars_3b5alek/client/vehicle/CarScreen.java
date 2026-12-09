package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.client.fuel.Gauges;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The E-key screen of the car you sit in: fuel gauge, can slot, parts, lights and doors, then the boot. */
public class CarScreen extends AbstractContainerScreen<CarMenu> {
    private Button lights;
    private Button doors;

    public CarScreen(CarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, menu.imageHeight());
        this.inventoryLabelY = menu.imageHeight() - 94;
    }

    @Override
    protected void init() {
        super.init();
        lights = this.addRenderableWidget(Button.builder(Component.empty(), button -> press(CarMenu.LIGHTS))
                .bounds(this.leftPos + 8, this.topPos + 56, 76, 16).build());
        doors = this.addRenderableWidget(Button.builder(Component.empty(), button -> press(CarMenu.DOORS))
                .bounds(this.leftPos + 92, this.topPos + 56, 76, 16).build());
    }

    private void press(int id) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        Gauges.slots(graphics, x, y, this.menu.slots);
        CarEntity car = this.menu.car();
        if (car == null) {
            return;
        }
        lights.setMessage(Component.translatable("gui." + CarsMod.MODID + ".car.lights."
                + (car.isLightsOn() ? "on" : "off")));
        doors.setMessage(Component.translatable("gui." + CarsMod.MODID + ".car.doors."
                + (car.areDoorsHeldOpen() ? "open" : "closed")));
        Gauges.bar(graphics, this.font, x + 8, y + 17, 134, car.getFuelPercent(), 100, 0xFFC89A18);
        graphics.text(this.font, Component.translatable("gui." + CarsMod.MODID + ".car.fuel"), x + 10, y + 7, 0xFF404040,
                false);
        CarBuild build = car.getBuild();
        graphics.text(this.font, Component.translatable("gui." + CarsMod.MODID + ".car.parts1", build.engine(),
                build.gearbox(), build.turbo()), x + 8, y + 36, 0xFF404040, false);
        graphics.text(this.font, Component.translatable("gui." + CarsMod.MODID + ".car.parts2", build.wheels() + 1,
                build.tank(), build.panels()), x + 8, y + 46, 0xFF404040, false);
        if (this.menu.rows() == 0) {
            graphics.text(this.font, Component.translatable("gui." + CarsMod.MODID + ".car.no_boot"), x + 8, y + 76,
                    0xFF707070, false);
        }
    }
}
