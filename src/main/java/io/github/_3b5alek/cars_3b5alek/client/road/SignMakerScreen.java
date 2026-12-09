package io.github._3b5alek.cars_3b5alek.client.road;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.client.fuel.Gauges;
import io.github._3b5alek.cars_3b5alek.road.SignDesign;
import io.github._3b5alek.cars_3b5alek.road.SignDesignPayload;
import io.github._3b5alek.cars_3b5alek.road.SignMakerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Choose a sign: a preset, or shape, colour, style, symbol and three lines of text, with a live
 * preview. At the Sign Maker, Make turns iron into the sign; editing a standing sign, Save changes
 * it. A sign put in the copy slot loads its design.
 */
public class SignMakerScreen extends AbstractContainerScreen<SignMakerMenu> {
    private static final int WIDTH = 248;
    private static final int MAKER_HEIGHT = 256;
    private static final int EDITOR_HEIGHT = 150;
    private static final int PREVIEW_X = 134;
    private static final int PREVIEW_Y = 18;
    private static final int PREVIEW_W = 106;
    private static final int PREVIEW_H = 96;

    private SignDesign design;
    private int preset = -1;
    private @Nullable SignDesign lastCopied;
    private final List<EditBox> boxes = new ArrayList<>();
    private Button presetButton;
    private Button shapeButton;
    private Button colourButton;
    private Button styleButton;
    private Button symbolButton;
    private Button makeButton;
    /** True while the text boxes are being filled from a design, so they do not write back. */
    private boolean loading;

    public SignMakerScreen(SignMakerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, menu.editing() ? EDITOR_HEIGHT : MAKER_HEIGHT);
        this.design = menu.start();
        this.inventoryLabelY = menu.editing() ? 10000 : SignMakerMenu.INVENTORY_Y - 11;
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("sign." + CarsMod.MODID + "." + key, values);
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos + 8;
        int y = this.topPos;
        presetButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> nextPreset())
                .bounds(x, y + 18, 120, 18).build());
        shapeButton = this.addRenderableWidget(Button.builder(Component.empty(),
                b -> change(design.withShape(next(SignDesign.Shape.values(), design.shape())))).bounds(x, y + 40, 120, 18).build());
        colourButton = this.addRenderableWidget(Button.builder(Component.empty(),
                b -> change(design.withColour(next(SignDesign.Colour.values(), design.colour())))).bounds(x, y + 60, 120, 18).build());
        styleButton = this.addRenderableWidget(Button.builder(Component.empty(),
                b -> change(design.withFilled(!design.filled()))).bounds(x, y + 80, 120, 18).build());
        symbolButton = this.addRenderableWidget(Button.builder(Component.empty(),
                b -> change(design.withSymbol(next(SignDesign.Symbol.values(), design.symbol())))).bounds(x, y + 100, 120, 18).build());
        boxes.clear();
        for (int i = 0; i < SignDesign.LINES; i++) {
            int line = i;
            EditBox box = this.addRenderableWidget(new EditBox(this.font, x, y + 122 + i * 16, 120, 14,
                    text("line", i + 1)));
            box.setMaxLength(SignDesign.LINE_LENGTH);
            box.setHint(text("line", i + 1));
            box.setResponder(value -> {
                if (!loading) {
                    design = design.withLine(line, value);
                    preset = -1;
                    refresh();
                }
            });
            boxes.add(box);
        }
        if (this.menu.editing()) {
            makeButton = this.addRenderableWidget(Button.builder(text("save"), b -> send())
                    .bounds(this.leftPos + PREVIEW_X, y + 122, PREVIEW_W, 20).build());
        } else {
            makeButton = this.addRenderableWidget(Button.builder(text("make"), b -> send())
                    .bounds(this.leftPos + 158, y + 134, 54, 20).build());
        }
        load(design);
    }

    private static <E extends Enum<E>> E next(E[] values, E now) {
        return values[(now.ordinal() + 1) % values.length];
    }

    private void nextPreset() {
        preset = (preset + 1) % SignDesign.PRESETS.size();
        load(SignDesign.PRESETS.get(preset).design());
    }

    private void change(SignDesign changed) {
        design = changed;
        preset = -1;
        refresh();
    }

    /** Shows a whole design: the buttons and the text boxes. */
    private void load(SignDesign loaded) {
        design = loaded.clean();
        loading = true;
        for (int i = 0; i < boxes.size(); i++) {
            boxes.get(i).setValue(design.line(i));
        }
        loading = false;
        refresh();
    }

    private void refresh() {
        presetButton.setMessage(text("preset", preset < 0 ? text("preset.own")
                : Component.translatable("sign." + CarsMod.MODID + ".preset." + SignDesign.PRESETS.get(preset).key())));
        shapeButton.setMessage(text("shape", text("shape." + design.shape().getSerializedName())));
        colourButton.setMessage(text("colour", text("colour." + design.colour().getSerializedName())));
        styleButton.setMessage(text("style", text(design.filled() ? "style.filled" : "style.ring")));
        symbolButton.setMessage(text("symbol", text("symbol." + design.symbol().getSerializedName())));
    }

    private void send() {
        ClientPacketDistributor.sendToServer(new SignDesignPayload(design));
    }

    /** While typing, keys such as the inventory key must not close the screen. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        for (EditBox box : boxes) {
            if (box.isFocused() && !event.isEscape()) {
                box.keyPressed(event);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        SignDesign copied = this.menu.copied();
        if (copied != null && !copied.equals(lastCopied)) {
            preset = -1;
            load(copied);
        }
        lastCopied = copied;
        if (!this.menu.editing()) {
            makeButton.active = !this.menu.getSlot(SignMakerMenu.OUT).hasItem();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        Gauges.panel(graphics, x, y, this.imageWidth, this.imageHeight);
        Gauges.slots(graphics, x, y, this.menu.slots);
        graphics.fill(x + PREVIEW_X, y + PREVIEW_Y, x + PREVIEW_X + PREVIEW_W, y + PREVIEW_Y + PREVIEW_H, 0xFF8FA0B4);
        preview(graphics, x + PREVIEW_X, y + PREVIEW_Y);
        if (!this.menu.editing()) {
            int cost = design.shape().iron();
            graphics.text(this.font, text("cost", cost), x + 156, y + 120, 0xFF404040, false);
            graphics.text(this.font, text("copy"), x + 156, y + 158, 0xFF404040, false);
        }
    }

    /** The sign from the same layout the world uses, scaled to fit the box. */
    private void preview(GuiGraphicsExtractor graphics, int left, int top) {
        SignLayout.Face face = SignLayout.of(design);
        float k = Math.min((PREVIEW_W - 8) / (float) face.width(), (PREVIEW_H - 8) / (float) face.height());
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(left + (PREVIEW_W - face.width() * k) / 2, top + (PREVIEW_H - face.height() * k) / 2);
        pose.scale(k, k);
        for (SignLayout.Layer layer : face.layers()) {
            pose.pushMatrix();
            pose.translate(layer.x() + layer.w() / 2, layer.y() + layer.h() / 2);
            pose.rotate((float) Math.toRadians(90 * layer.turns()));
            pose.translate(-layer.w() / 2, -layer.h() / 2);
            pose.scale(layer.w() / 16.0F, layer.h() / 16.0F);
            graphics.blit(RenderPipelines.GUI_TEXTURED, layer.texture(), 0, 0, 0, 0, 16, 16, 16, 16, 16, 16,
                    layer.argb());
            pose.popMatrix();
        }
        for (SignLayout.Line line : face.lines()) {
            pose.pushMatrix();
            pose.translate(line.x(), line.y());
            pose.scale(line.scale(), line.scale());
            int textX = line.centred() ? -this.font.width(line.text()) / 2 : 0;
            graphics.text(this.font, line.text(), textX, 0, line.argb(), false);
            pose.popMatrix();
        }
        pose.popMatrix();
    }
}
