package io.github._3b5alek.cars_3b5alek.client.craft;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.craft.BoatPartKind;
import io.github._3b5alek.cars_3b5alek.craft.BoatType;
import io.github._3b5alek.cars_3b5alek.craft.BoatyardMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** The boatyard screen, in the garage's plain style: part slots, how it will go, and three buttons. */
public class BoatyardScreen extends AbstractContainerScreen<BoatyardMenu> {
    private static final String[] RATINGS = {"speed", "pickup", "turning", "toughness"};
    private static final int INK = 0xFF343438;

    private Button launch;

    public BoatyardScreen(BoatyardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 202);
        this.titleLabelY = 6;
        this.inventoryLabelY = BoatyardMenu.INVENTORY_Y - 10;
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("boatyard." + CarsMod.MODID + "." + key, values);
    }

    @Override
    protected void init() {
        super.init();
        launch = button("launch", BoatyardMenu.LAUNCH, 8);
        button("bring_in", BoatyardMenu.BRING_IN, 62);
        button("take_apart", BoatyardMenu.TAKE_APART, 116);
    }

    private Button button(String key, int id, int x) {
        return this.addRenderableWidget(Button.builder(text(key),
                        pressed -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id))
                .bounds(this.leftPos + x, this.topPos + 79, 52, 15).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        launch.active = this.menu.ready();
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
        for (int i = 0; i < RATINGS.length; i++) {
            int row = y + 40 + i * 9;
            graphics.text(this.font, text(RATINGS[i]), x + 12, row, INK, false);
            graphics.fill(x + 68, row + 1, x + 168, row + 7, 0xFF777777);
            graphics.fill(x + 68, row + 1, x + 68 + this.menu.rating(i), row + 7, 0xFF3C78C8);
        }
        graphics.text(this.font, status(), x + 12, y + 97 - 1, INK, false);
    }

    private Component status() {
        if (this.menu.notice() != 0) {
            return text("notice." + this.menu.notice());
        }
        BoatType hull = this.menu.hull();
        if (hull == null) {
            return text("empty");
        }
        if (!this.menu.ready()) {
            return text("missing");
        }
        return hull.rowed() ? text("ready_rowed") : text("ready", this.menu.fuelPercent());
    }

    /** An empty slot says which part goes there. */
    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        Slot slot = this.hoveredSlot;
        if (slot != null && !slot.hasItem() && slot.index < BoatyardMenu.SLOTS && this.menu.getCarried().isEmpty()) {
            String name = BoatPartKind.Slot.values()[slot.index].name().toLowerCase(Locale.ROOT);
            graphics.setTooltipForNextFrame(this.font, text("slot." + name), mouseX, mouseY);
        }
    }
}
