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

/** The E-key screen of the car you sit in: fuel gauge, radio and can slots, parts, three buttons, then the boot. */
public class CarScreen extends AbstractContainerScreen<CarMenu> {
    private Button lights;
    private Button doors;
    private Button radio;

    public CarScreen(CarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, menu.imageHeight());
        this.inventoryLabelY = menu.imageHeight() - 94;
    }

    @Override
    protected void init() {
        super.init();
        lights = this.addRenderableWidget(Button.builder(Component.empty(), button -> press(CarMenu.LIGHTS))
                .bounds(this.leftPos + 8, this.topPos + 87, 52, 16).build());
        doors = this.addRenderableWidget(Button.builder(Component.empty(), button -> press(CarMenu.DOORS))
                .bounds(this.leftPos + 62, this.topPos + 87, 52, 16).build());
        radio = this.addRenderableWidget(Button.builder(Component.empty(), button -> press(CarMenu.RADIO))
                .bounds(this.leftPos + 116, this.topPos + 87, 52, 16).build());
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
        lights.setMessage(toggle("lights", car.isLightsOn()));
        doors.setMessage(toggle("doors", car.areDoorsHeldOpen()));
        radio.setMessage(Component.translatable("gui." + CarsMod.MODID + ".car.radio."
                + (car.radioSince() != 0 ? "stop" : "play")));
        radio.active = car.song() != null;
        int grey = 0xFF404040;
        graphics.text(this.font, Component.translatable("gui." + CarsMod.MODID + ".car.fuel"), x + 8, y + 18, grey, false);
        Component can = Component.translatable("gui." + CarsMod.MODID + ".car.can");
        graphics.text(this.font, can, x + 169 - this.font.width(can), y + 18, 0xFF707070, false);
        Component label = Component.translatable("gui." + CarsMod.MODID + ".car.radio");
        graphics.text(this.font, label, x + 130 - this.font.width(label) / 2, y + 18, 0xFF707070, false);
        Gauges.bar(graphics, this.font, x + 8, y + 29, 106, car.getFuelPercent(), 100, 0xFFC89A18);
        // Parts in two tidy columns.
        CarBuild build = car.getBuild();
        String[] names = {"engine", "gearbox", "turbo", "wheels", "tank", "panels"};
        int[] values = {build.engine(), build.gearbox(), build.turbo(), build.wheels() + 1, build.tank(), build.panels()};
        graphics.fill(x + 7, y + 46, x + 169, y + 84, 0xFFB8B8B8);
        for (int i = 0; i < names.length; i++) {
            int column = x + 11 + (i / 3) * 81;
            int row = y + 49 + (i % 3) * 9;
            graphics.text(this.font, Component.translatable("gui." + CarsMod.MODID + ".car.part." + names[i]), column, row,
                    grey, false);
            // Of the wheels, the tread left on the tyres.
            String level = names[i].equals("wheels") ? this.menu.tread() + "%" : String.valueOf(values[i]);
            graphics.text(this.font, Component.literal(level), column + 72 - this.font.width(level), row, 0xFF1A1A6A,
                    false);
        }
        // What the parts add up to: top speed and how long it takes to get there.
        String speed = String.format(java.util.Locale.ROOT, "%.0f b/s", this.menu.topSpeed());
        String time = String.format(java.util.Locale.ROOT, "%.1f s", this.menu.toTopSpeed());
        String[][] results = {{"top_speed", speed}, {"to_top", time}};
        for (int i = 0; i < results.length; i++) {
            int column = x + 11 + i * 81;
            graphics.text(this.font, Component.translatable("gui." + CarsMod.MODID + ".car." + results[i][0]), column,
                    y + 76, grey, false);
            graphics.text(this.font, Component.literal(results[i][1]), column + 72 - this.font.width(results[i][1]),
                    y + 76, 0xFF1A6A1A, false);
        }
        graphics.text(this.font, Component.translatable("gui." + CarsMod.MODID
                + (this.menu.rows() == 0 ? ".car.no_boot" : ".car.boot")), x + 8, y + CarMenu.HEADER - 11,
                this.menu.rows() == 0 ? 0xFF707070 : grey, false);
    }

    /** A button's short name, yellow while the thing is on or open. */
    private static Component toggle(String key, boolean on) {
        return Component.translatable("gui." + CarsMod.MODID + ".car." + key)
                .withStyle(on ? net.minecraft.ChatFormatting.YELLOW : net.minecraft.ChatFormatting.WHITE);
    }
}
