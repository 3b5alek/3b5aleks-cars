package io.github._3b5alek.cars_3b5alek.client;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.road.RoadToolSettings;
import io.github._3b5alek.cars_3b5alek.road.RoadType;
import io.github._3b5alek.cars_3b5alek.road.SetRoadToolPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The Road Tool menu: one row per road with a picture of it from above, and a width for the chosen road. */
public class RoadToolScreen extends Screen {
    private static final int ROW = 24;
    private static final int TILE = 6;
    private static final int BUTTON_WIDTH = 100;
    /** Wide plain roads are cut off here in the picture only. */
    private static final int PICTURE_COLUMNS = 29;
    private static final int PICTURE_HEIGHT = 16;
    private static final int WHITE = 0xFFFFFFFF;

    private RoadToolSettings settings;

    public RoadToolScreen(RoadToolSettings settings) {
        super(Component.translatable("screen." + CarsMod.MODID + ".road_tool"));
        this.settings = settings;
    }

    private int left() {
        return this.width / 2 - 140;
    }

    private int top() {
        return this.height / 2 - 90;
    }

    @Override
    protected void init() {
        for (RoadType type : RoadType.values()) {
            int y = top() + type.ordinal() * ROW;
            this.addRenderableWidget(Button.builder(
                    Component.translatable("road_type." + CarsMod.MODID + "." + type.id()),
                    button -> change(new RoadToolSettings(type,
                            type == this.settings.type() ? this.settings.width() : type.defaultWidth())))
                    .bounds(left(), y, BUTTON_WIDTH, 20).build());
        }
        int y = top() + RoadType.values().length * ROW + 4;
        this.addRenderableWidget(Button.builder(Component.literal("-"),
                button -> change(new RoadToolSettings(this.settings.type(), this.settings.width() - 1)))
                .bounds(left(), y, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("+"),
                button -> change(new RoadToolSettings(this.settings.type(), this.settings.width() + 1)))
                .bounds(left() + BUTTON_WIDTH - 20, y, 20, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.width / 2 - 50, y + ROW + 4, 100, 20).build());
    }

    /** Remember the choice here and tell the server, which stores it on the tool. */
    private void change(RoadToolSettings next) {
        this.settings = next;
        ClientPacketDistributor.sendToServer(new SetRoadToolPayload(next));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(this.font, this.title, this.width / 2, top() - 14, WHITE);

        int pictureX = left() + BUTTON_WIDTH + 8;
        for (RoadType type : RoadType.values()) {
            int y = top() + type.ordinal() * ROW + 2;
            String columns = type.columns(type == this.settings.type() ? this.settings.width() : type.defaultWidth());
            int shown = Math.min(columns.length(), PICTURE_COLUMNS);
            for (int column = 0; column < shown; column++) {
                int x = pictureX + column * TILE;
                Identifier texture = texture(columns.charAt(column));
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, TILE, PICTURE_HEIGHT,
                        16, 16, 16, 16);
                int curb = RoadType.curbSide(columns, column);
                if (curb != 0) {
                    int edge = curb < 0 ? x : x + TILE - 2;
                    graphics.fill(edge, y, edge + 2, y + PICTURE_HEIGHT, 0xFFD4D4CC);
                }
            }
            if (type == this.settings.type()) {
                graphics.outline(left() - 2, y - 4, BUTTON_WIDTH + 4, 24, WHITE);
                graphics.outline(pictureX - 2, y - 2, shown * TILE + 4, PICTURE_HEIGHT + 4, WHITE);
            }
        }

        int widthY = top() + RoadType.values().length * ROW + 10;
        graphics.centeredText(this.font,
                Component.translatable("screen." + CarsMod.MODID + ".road_tool."
                        + (this.settings.type() == RoadType.PLAIN ? "width" : "lane_width"), this.settings.width()),
                left() + BUTTON_WIDTH / 2, widthY, WHITE);
        graphics.text(this.font, Component.translatable("screen." + CarsMod.MODID + ".road_tool.total",
                this.settings.columns().length()), pictureX, widthY, 0xFFA0A0A0);
    }

    private static Identifier texture(char letter) {
        String name = switch (letter) {
            case 's' -> "sidewalk";
            case 'y' -> "asphalt_centre_dashed";
            case 'Y' -> "asphalt_centre_solid";
            case 'd' -> "asphalt_lane_dashed";
            case 'e' -> "asphalt_edge_solid";
            default -> "asphalt";
        };
        return Identifier.fromNamespaceAndPath(CarsMod.MODID, "textures/block/" + name + ".png");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
