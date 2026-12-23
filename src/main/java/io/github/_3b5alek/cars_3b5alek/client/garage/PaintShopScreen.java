package io.github._3b5alek.cars_3b5alek.client.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.client.fuel.Gauges;
import io.github._3b5alek.cars_3b5alek.garage.PaintShopMenu;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;

/**
 * The paint shop: sixteen colours to pick from, the dye slot, and the car on the floor turning in the
 * colour picked. Putting a dye in the slot picks its colour.
 */
public class PaintShopScreen extends AbstractContainerScreen<PaintShopMenu> {
    private static final int WIDTH = 238;
    private static final int HEIGHT = 208;
    /** Light to dark, then round the colour wheel. */
    private static final DyeColor[] COLOURS = {DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.BLACK,
            DyeColor.BROWN, DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.GREEN,
            DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK};

    /** The paint picked: a dye's number + 1, or 0 before anything is picked. */
    private int picked;
    private int lastDye;
    private Button paint;
    private Button original;

    public PaintShopScreen(PaintShopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        this.inventoryLabelX = PaintShopMenu.INVENTORY_X;
        this.inventoryLabelY = PaintShopMenu.INVENTORY_Y - 11;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("screen." + CarsMod.MODID + ".paint." + key, args);
    }

    public static Component colourName(int paint) {
        return paint == 0 ? text("factory") : Component.translatable("color.minecraft." + DyeColor.byId(paint - 1).getName());
    }

    /** One colour to pick, framed in white while it is the picked one. */
    private class Swatch extends AbstractButton {
        private final int paint;

        Swatch(int x, int y, DyeColor colour) {
            super(x, y, 15, 15, colourName(colour.getId() + 1));
            this.paint = colour.getId() + 1;
            this.setTooltip(Tooltip.create(this.getMessage()));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            picked = this.paint;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            int x = this.getX();
            int y = this.getY();
            int frame = picked == this.paint ? 0xFFFFFFFF : this.isHoveredOrFocused() ? 0xFFE8E8A0 : 0xFF404040;
            graphics.fill(x, y, x + 15, y + 15, frame);
            int edge = picked == this.paint ? 2 : 1;
            graphics.fill(x + edge, y + edge, x + 15 - edge, y + 15 - edge,
                    DyeColor.byId(this.paint - 1).getTextureDiffuseColor());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < COLOURS.length; i++) {
            this.addRenderableWidget(new Swatch(this.leftPos + 9 + i % 8 * 16, this.topPos + 18 + i / 8 * 16, COLOURS[i]));
        }
        this.paint = this.addRenderableWidget(Button.builder(text("paint_car"), b -> press(this.picked))
                .bounds(this.leftPos + 9, this.topPos + 92, 70, 18).build());
        this.original = this.addRenderableWidget(Button.builder(text("original"), b -> press(0))
                .bounds(this.leftPos + 82, this.topPos + 92, 54, 18).tooltip(Tooltip.create(text("original.tip"))).build());
        containerTick();
    }

    private void press(int id) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int dye = this.menu.dyePaint();
        if (dye != this.lastDye) {
            this.lastDye = dye;
            if (dye != 0) {
                this.picked = dye;
            }
        }
        CarEntity car = this.menu.car();
        this.paint.active = car != null && !car.lockedFor(this.minecraft.player) && this.picked != 0 && car.getPaint() != this.picked
                && this.menu.canPay(this.minecraft.player, this.picked);
        this.original.active = car != null && !car.lockedFor(this.minecraft.player) && car.getPaint() != 0;
    }

    /** What to do next, under the colours and beside the dye slot. */
    private Component hint(CarEntity car) {
        if (car == null) {
            return text("no_car");
        }
        if (car.lockedFor(this.minecraft.player)) {
            return text("locked");
        }
        if (this.picked == 0) {
            return text("pick");
        }
        if (car.getPaint() == this.picked) {
            return text("already");
        }
        return this.menu.canPay(this.minecraft.player, this.picked) ? text("ready")
                : text("needs", PaintShopMenu.COAT, colourName(this.picked));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, WIDTH, HEIGHT);
        Gauges.slots(graphics, x, y, this.menu.slots);
        CarEntity car = this.menu.car();
        if (this.picked != 0) {
            graphics.text(this.font, colourName(this.picked), x + 10, y + 54, 0xFF303030, false);
        }
        int line = y + 66;
        for (var part : this.font.split(hint(car), 104)) {
            graphics.text(this.font, part, x + 32, line, 0xFF404040, false);
            line += 9;
        }
        int x0 = x + 144;
        int y0 = y + 18;
        int x1 = x + 230;
        int y1 = y + 110;
        graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF555555);
        graphics.fill(x0, y0, x1, y1, 0xFF3A3C44);
        if (car != null) {
            CarBuild build = car.getBuild();
            // The whole car fits the window's width as it turns side on.
            float scale = (x1 - x0) * 0.92F / (build.body().length / 16.0F);
            graphics.submitPictureInPictureRenderState(new CarPicture(build, -1,
                    this.picked != 0 ? this.picked : car.getPaint(), car.getPlate(), Util.getMillis() % 12000L * 0.03F,
                    x0, y0, x1, y1, scale, graphics.peekScissorStack(), new ScreenRectangle(x0, y0, x1 - x0, y1 - y0)));
        }
    }
}
