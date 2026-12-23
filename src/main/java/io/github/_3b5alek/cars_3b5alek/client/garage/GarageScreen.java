package io.github._3b5alek.cars_3b5alek.client.garage;

import java.util.ArrayList;
import java.util.List;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.Assembly;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.garage.GarageMenu;
import io.github._3b5alek.cars_3b5alek.garage.SetPlatePayload;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The workbench screen: a slot for each part around a turning picture of the car, bars for how it
 * will drive (green and red show what the part held by the mouse would change), and two buttons.
 * Drawn from plain rectangles, so it needs no texture file.
 */
public class GarageScreen extends AbstractContainerScreen<GarageMenu> {
    private static final int WIDTH = 236;
    private static final int HEIGHT = 240;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int DARK = 0xFF555555;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int INK = 0xFF343438;
    private static final String[] RATINGS = {"speed", "pickup", "grip", "offroad", "toughness"};
    /** The part shown faintly in each empty place. */
    private static final CarPartKind[] HINTS = {CarPartKind.FRAME_SEDAN, CarPartKind.ENGINE_1, CarPartKind.GEARBOX_1,
            CarPartKind.FUEL_TANK, CarPartKind.CAR_SEATS, CarPartKind.STEEL_PANELS, CarPartKind.CAR_GLASS,
            CarPartKind.CAR_LIGHTS, CarPartKind.BASIC_WHEEL, CarPartKind.TURBO_1, CarPartKind.SPOILER_1,
            CarPartKind.STORAGE_1};

    private Button release;
    private Button removeAll;
    private Button bringIn;
    private EditBox plate;
    /** What the server last said the plate was, so typing is not overwritten by it. */
    private String serverPlate = "";

    public GarageScreen(GarageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        this.inventoryLabelX = GarageMenu.INVENTORY_X;
        this.inventoryLabelY = GarageMenu.INVENTORY_Y - 10;
        this.titleLabelY = 5;
    }

    @Override
    protected void init() {
        super.init();
        release = this.addRenderableWidget(Button.builder(text("take_out"), button -> press(GarageMenu.RELEASE))
                .bounds(this.leftPos + 148, this.topPos + 109, 80, 15).build());
        bringIn = this.addRenderableWidget(Button.builder(text("bring_in"), button -> press(GarageMenu.BRING_IN))
                .bounds(this.leftPos + 148, this.topPos + 125, 80, 15)
                .tooltip(Tooltip.create(text("bring_in.tip"))).build());
        removeAll = this.addRenderableWidget(Button.builder(text("remove_all"), button -> press(GarageMenu.REMOVE_ALL))
                .bounds(this.leftPos + 148, this.topPos + 141, 80, 15)
                .tooltip(Tooltip.create(text("remove_all.tip"))).build());
        plate = this.addRenderableWidget(new EditBox(this.font, this.leftPos + 140, this.topPos + 3, 88, 12,
                text("plate")));
        plate.setMaxLength(CarExtras.PLATE_LENGTH);
        plate.setHint(text("plate"));
        serverPlate = this.menu.plate();
        plate.setValue(serverPlate);
        plate.setResponder(value -> {
            if (!value.equals(serverPlate)) {
                serverPlate = value;
                ClientPacketDistributor.sendToServer(new SetPlatePayload(value));
            }
        });
        update();
    }

    /** While the plate is being typed, letters such as the inventory key must not close the screen. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (plate.isFocused() && !event.isEscape()) {
            plate.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    private void press(int button) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        update();
    }

    private void update() {
        Assembly car = this.menu.copy();
        release.active = !car.isEmpty() && car.missing().isEmpty();
        removeAll.active = !car.isEmpty();
        bringIn.active = car.isEmpty();
        plate.active = !car.isEmpty();
        plate.setEditable(!car.isEmpty());
        // Someone else's change, or a car just brought in; never while this player is typing.
        if (!plate.isFocused() && !this.menu.plate().equals(serverPlate)) {
            serverPlate = this.menu.plate();
            plate.setValue(serverPlate);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, LIGHT);
        graphics.fill(x + 2, y + 2, x + WIDTH - 1, y + HEIGHT - 1, PANEL);
        for (Slot slot : this.menu.slots) {
            box(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
        for (int i = 0; i < GarageMenu.PART_SLOTS; i++) {
            Slot slot = this.menu.slots.get(i);
            if (!slot.hasItem()) {
                graphics.item(new ItemStack(ModItems.part(HINTS[i])), x + slot.x, y + slot.y);
            }
        }
        // A new layer, so the wash lies over the faint icons rather than under them.
        graphics.nextStratum();
        for (int i = 0; i < GarageMenu.PART_SLOTS; i++) {
            Slot slot = this.menu.slots.get(i);
            if (!slot.hasItem()) {
                graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xC08B8B8B);
            }
        }
        picture(graphics, x + 30, y + 16, x + 207, y + 88);
        bars(graphics, x + 9, y + 111);
        graphics.text(this.font, status(), x + 115, y + 95, INK, false);
    }

    private static void box(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, DARK);
        graphics.fill(x + 1, y + 1, x + width, y + height, LIGHT);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, SLOT);
    }

    private void picture(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0, y0, x1, y1, 0xFF3A3C44);
        CarBuild build = this.menu.picture();
        if (build == null) {
            graphics.centeredText(this.font, text("empty"), (x0 + x1) / 2, (y0 + y1) / 2 - 4, 0xFFB0B4C4);
            return;
        }
        float turn = Util.getMillis() % 12000L * 0.03F;
        // Small enough that the car fits the window's height as it turns end on, tilt included.
        float scale = (y1 - y0) * 1.18F / (build.body().length / 16.0F);
        graphics.submitPictureInPictureRenderState(new CarPicture(build, this.menu.copy().groups(), this.menu.paint(),
                this.menu.plate(), turn, x0, y0, x1, y1, scale, graphics.peekScissorStack(), new net.minecraft.client.gui.navigation.ScreenRectangle(
                        x0, y0, x1 - x0, y1 - y0)));
    }

    private void bars(GuiGraphicsExtractor graphics, int x, int y) {
        boolean holding = !this.menu.getCarried().isEmpty();
        for (int i = 0; i < GarageMenu.RATINGS; i++) {
            int row = y + i * 8;
            int now = this.menu.rating(i);
            int then = holding ? this.menu.rating(GarageMenu.RATINGS + i) : now;
            graphics.text(this.font, text("rating." + RATINGS[i]), x, row, INK, false);
            int left = x + 58;
            graphics.fill(left, row + 1, left + 74, row + 6, 0xFF777777);
            graphics.fill(left, row + 1, left + Math.min(now, then) * 74 / 100, row + 6, 0xFF4678C8);
            if (then != now) {
                graphics.fill(left + Math.min(now, then) * 74 / 100, row + 1, left + Math.max(now, then) * 74 / 100,
                        row + 6, then > now ? 0xFF3CB44B : 0xFFD0463C);
            }
        }
    }

    /** One short line saying what is going on. */
    private Component status() {
        switch (this.menu.notice()) {
            case GarageMenu.NO_ROOM:
                return text("floor_blocked");
            case GarageMenu.NO_CAR:
                return text("no_car");
            case GarageMenu.LOCKED:
                return text("locked");
            case GarageMenu.HAS_RIDER:
                return text("has_rider");
            case GarageMenu.BOOT_FULL:
                return text("boot_full");
            case GarageMenu.TOO_BIG_HERE:
                return text("too_big");
            default:
                break;
        }
        if (this.menu.refused() == CarPartKind.Slot.WHEEL) {
            return text("hold_more_wheels");
        }
        if (this.menu.refused() == CarPartKind.Slot.FRAME) {
            return text("remove_first");
        }
        Assembly car = this.menu.copy();
        if (car.isEmpty()) {
            return text("add_frame");
        }
        List<CarPartKind.Slot> missing = car.missing();
        return missing.isEmpty() ? text("complete", this.menu.fuelPercent()) : text("missing", missing.size());
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Slot slot = this.hoveredSlot;
        if (slot != null && slot.index < GarageMenu.PART_SLOTS && !slot.hasItem()
                && this.menu.getCarried().isEmpty()) {
            CarPartKind.Slot kind = CarPartKind.Slot.values()[slot.index];
            MutableComponent name = Component.translatable("garage." + CarsMod.MODID + ".slot." + kind.id());
            List<Component> lines = new ArrayList<>();
            lines.add(kind.needed ? text("needed", name) : text("extra", name));
            if (kind == CarPartKind.Slot.FRAME) {
                lines.add(text("frame_hint"));
            }
            graphics.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            return;
        }
        super.extractTooltip(graphics, mouseX, mouseY);
        CarBuild build = this.menu.picture();
        if (build != null && isHovering(30, 16, 177, 72, mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(CarItem.name(build.body()), mouseX, mouseY);
        }
    }

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("screen." + CarsMod.MODID + ".garage." + key, values);
    }
}
