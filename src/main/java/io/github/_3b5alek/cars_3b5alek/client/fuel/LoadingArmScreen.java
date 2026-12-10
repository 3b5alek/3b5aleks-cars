package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.LoadingArmBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.LoadingArmMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Which way the fuel goes (fill or empty the trailer) and how far: a share of a full trailer, by the
 * quick buttons or five percent at a time. The trailer under the arm has a gauge.
 */
public class LoadingArmScreen extends AbstractContainerScreen<LoadingArmMenu> {
    private static final int[] FILL_SHARES = {25, 50, 75, 100};
    private static final int[] EMPTY_SHARES = {0, 25, 50, 75};

    private Button fill;
    private Button empty;
    private final Button[] shares = new Button[4];
    private Button less;
    private Button more;

    public LoadingArmScreen(LoadingArmMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 200, 138);
        this.inventoryLabelY = -1000;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui." + CarsMod.MODID + ".arm." + key, args);
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;
        fill = this.addRenderableWidget(Button.builder(text("fill"), b -> press(LoadingArmBlockEntity.FILL))
                .bounds(x + 8, y + 18, 76, 16).build());
        empty = this.addRenderableWidget(Button.builder(text("empty"), b -> press(LoadingArmBlockEntity.EMPTY))
                .bounds(x + 88, y + 18, 76, 16).build());
        for (int i = 0; i < 4; i++) {
            int index = i;
            shares[i] = this.addRenderableWidget(Button.builder(Component.empty(), b -> press(LoadingArmBlockEntity.SHARE
                    + (this.menu.mode() == LoadingArmBlockEntity.FILL ? FILL_SHARES : EMPTY_SHARES)[index]))
                    .bounds(x + 8 + i * 34, y + 52, 32, 16).build());
        }
        less = this.addRenderableWidget(Button.builder(Component.literal("-5%"),
                b -> press(LoadingArmBlockEntity.SHARE + Math.max(0, this.menu.share() - 5))).bounds(x + 8, y + 72, 32, 16).build());
        more = this.addRenderableWidget(Button.builder(Component.literal("+5%"),
                b -> press(LoadingArmBlockEntity.SHARE + Math.min(100, this.menu.share() + 5))).bounds(x + 42, y + 72, 32, 16).build());
        update();
    }

    private void press(int id) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
    }

    /** The chosen way and share show as the pressed-in (greyed) buttons. */
    private void update() {
        boolean filling = this.menu.mode() == LoadingArmBlockEntity.FILL;
        fill.active = !filling;
        empty.active = filling;
        int[] values = filling ? FILL_SHARES : EMPTY_SHARES;
        for (int i = 0; i < 4; i++) {
            int value = values[i];
            boolean all = filling ? value == 100 : value == 0;
            shares[i].setMessage(all ? text("all") : Component.literal(value + "%"));
            shares[i].active = this.menu.share() != value;
        }
        less.active = this.menu.share() > 0;
        more.active = this.menu.share() < 100;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        update();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        boolean filling = this.menu.mode() == LoadingArmBlockEntity.FILL;
        graphics.text(this.font, text(filling ? "fill_to" : "empty_to", this.menu.share()), x + 8, y + 40, 0xFF303030, false);
        int fuel = this.menu.trailerFuel();
        Gauges.gauge(graphics, this.font, x + 176, y + 28, 70, Math.max(0, fuel), this.menu.capacity(), 0xFFE8BE28,
                0xFFFFE080, Component.translatable("gui." + CarsMod.MODID + ".tank"));
        if (fuel >= 0) {
            graphics.text(this.font, text("holds", fuel / 1000, this.menu.capacity() / 1000), x + 80, y + 76, 0xFF404040, false);
        }
        String key = switch (this.menu.state()) {
            case LoadingArmBlockEntity.MOVING -> filling ? "moving_fill" : "moving_empty";
            case LoadingArmBlockEntity.DONE -> filling ? "done_fill" : "done_empty";
            case LoadingArmBlockEntity.WAITING -> filling ? "waiting_fill" : "waiting_empty";
            default -> "no_trailer";
        };
        int line = y + 96;
        for (var part : this.font.split(text(key), 160)) {
            graphics.text(this.font, part, x + 8, line, 0xFF303030, false);
            line += 10;
        }
    }
}
