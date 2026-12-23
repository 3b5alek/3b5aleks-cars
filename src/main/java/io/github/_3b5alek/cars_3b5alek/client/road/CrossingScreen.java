package io.github._3b5alek.cars_3b5alek.client.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.client.fuel.Gauges;
import io.github._3b5alek.cars_3b5alek.road.SetCrossingPayload;
import io.github._3b5alek.cars_3b5alek.road.TrafficLightBlockEntity;
import io.github._3b5alek.cars_3b5alek.road.TrafficPlan;
import io.github._3b5alek.cars_3b5alek.road.TrafficPlan.Colour;
import io.github._3b5alek.cars_3b5alek.road.TrafficPlan.Mode;
import io.github._3b5alek.cars_3b5alek.road.TrafficPlan.Road;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** The screen of a crossing, from any of its traffic lights: what they show now, how they change, and the green times. */
public class CrossingScreen extends Screen {
    private static final int WIDTH = 238;
    private static final int HEIGHT = 158;
    private static final int BARS_X = 99;
    private static final int BARS_WIDTH = 130;
    /** Where the two bars' names are; the bar itself is ten below. */
    private static final int[] BARS_Y = {60, 82};
    private static final Road[] ROADS = {Road.NORTH_SOUTH, Road.EAST_WEST};
    private static final int GREY = 0xFF404040;
    private static final int PALE = 0xFF707070;
    private static final int BLUE = 0xFF1A1A6A;

    private final BlockPos light;
    private final Button[] modes = new Button[Mode.values().length];
    private final Button[] hands = new Button[Road.values().length];
    /** How many lights the crossing has. */
    private int lights;
    private int left;
    private int top;
    /** The bar being dragged, or -1, and the seconds it is at. The crossing is told when it is let go. */
    private int dragging = -1;
    private int seconds;

    public CrossingScreen(BlockPos light) {
        super(text("title"));
        this.light = light;
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("screen." + CarsMod.MODID + ".crossing." + key, values);
    }

    private @Nullable TrafficLightBlockEntity light() {
        return this.minecraft.level != null
                && this.minecraft.level.getBlockEntity(this.light) instanceof TrafficLightBlockEntity found ? found : null;
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        for (Mode mode : Mode.values()) {
            int i = mode.ordinal();
            this.modes[i] = this.addRenderableWidget(Button.builder(text(mode.name().toLowerCase(Locale.ROOT)),
                    button -> choose(mode)).bounds(this.left + 98 + i % 2 * 67, this.top + 20 + i / 2 * 18, 65, 16).build());
        }
        for (Road road : Road.values()) {
            // North-south, east-west, and none of them: all red.
            int place = Math.floorMod(road.ordinal() - 1, 3);
            this.hands[road.ordinal()] = this.addRenderableWidget(Button.builder(text(road.name().toLowerCase(Locale.ROOT)),
                    button -> send(Mode.BY_HAND, road, -1, 0))
                    .bounds(this.left + 8 + place * 75, this.top + 121, 72, 16).build());
        }
        refresh();
    }

    private void choose(Mode mode) {
        TrafficLightBlockEntity light = light();
        if (light != null) {
            // By hand begins with whichever road is driving now.
            send(mode, mode == Mode.BY_HAND ? light.plan().moving(light.getLevel().getGameTime()) : light.plan().hand(), -1, 0);
        }
    }

    /** Asks for the plan as it is, with this mode and road, and one of the bars (or -1) at so many seconds. */
    private void send(Mode mode, Road hand, int bar, int seconds) {
        TrafficLightBlockEntity light = light();
        if (light != null) {
            TrafficPlan plan = light.plan();
            ClientPacketDistributor.sendToServer(new SetCrossingPayload(this.light, mode,
                    bar == 0 ? seconds * 20 : plan.northSouth(), bar == 1 ? seconds * 20 : plan.eastWest(), hand));
        }
    }

    @Override
    public void tick() {
        super.tick();
        TrafficLightBlockEntity light = light();
        if (light == null || this.minecraft.player == null || !this.minecraft.player.isAlive()
                || this.light.distToCenterSqr(this.minecraft.player.position()) > 16 * 16) {
            this.onClose();
        } else {
            refresh();
        }
    }

    private void refresh() {
        TrafficLightBlockEntity light = light();
        if (light != null) {
            this.lights = TrafficLightBlockEntity.crossing(this.minecraft.level, this.light).size();
            for (Mode mode : Mode.values()) {
                this.modes[mode.ordinal()].active = mode != light.plan().mode();
            }
            for (Road road : Road.values()) {
                this.hands[road.ordinal()].active = light.plan().mode() == Mode.BY_HAND && road != light.plan().hand();
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        TrafficLightBlockEntity light = light();
        if (light == null) {
            return;
        }
        int x = this.left;
        int y = this.top;
        Gauges.panel(graphics, x, y, WIDTH, HEIGHT);
        graphics.text(this.font, this.title, x + 8, y + 7, GREY, false);
        Component count = text(this.lights == 1 ? "one_light" : "lights", this.lights);
        graphics.text(this.font, count, x + 230 - this.font.width(count), y + 7, PALE, false);
        picture(graphics, x + 8, y + 20, light.plan());
        boolean automatic = light.plan().mode() == Mode.AUTOMATIC;
        for (int bar = 0; bar < 2; bar++) {
            int at = this.dragging == bar ? this.seconds : light.plan().green(ROADS[bar]) / 20;
            int barX = x + BARS_X;
            int barY = y + BARS_Y[bar];
            graphics.text(this.font, text("green_" + ROADS[bar].name().toLowerCase(Locale.ROOT)), barX, barY,
                    automatic ? GREY : PALE, false);
            Component value = text("seconds", at);
            graphics.text(this.font, value, barX + BARS_WIDTH - this.font.width(value), barY, automatic ? BLUE : PALE, false);
            graphics.fill(barX, barY + 11, barX + BARS_WIDTH, barY + 14, 0xFF555555);
            int knob = barX + 3 + Math.round((BARS_WIDTH - 6) * (at * 20 - TrafficPlan.SHORTEST)
                    / (float) (TrafficPlan.LONGEST - TrafficPlan.SHORTEST));
            graphics.fill(knob - 3, barY + 9, knob + 3, barY + 16, 0xFF000000);
            graphics.fill(knob - 2, barY + 10, knob + 2, barY + 15, automatic ? 0xFFD2D2D2 : 0xFF9A9A9A);
        }
        graphics.text(this.font, text("hand_title"), x + 8, y + 110, PALE, false);
        graphics.text(this.font, text(light.held() ? "held" : "all"), x + 8, y + 143, light.held() ? 0xFF8A1A1A : PALE, false);
    }

    /** The crossing from above, north up, with what each road is shown now. */
    private void picture(GuiGraphicsExtractor graphics, int x, int y, TrafficPlan plan) {
        graphics.fill(x, y, x + 84, y + 84, 0xFF555555);
        graphics.fill(x + 1, y + 1, x + 83, y + 83, 0xFF688E54);
        graphics.fill(x + 30, y + 1, x + 54, y + 83, 0xFF3E4046);
        graphics.fill(x + 1, y + 30, x + 83, y + 54, 0xFF3E4046);
        for (int i = 0; i < 3; i++) {
            for (int from : new int[] {2 + i * 10, 58 + i * 10}) {
                graphics.fill(x + 41, y + from, x + 43, y + from + 5, 0xFFF0C83C);
                graphics.fill(x + from, y + 41, x + from + 5, y + 43, 0xFFF0C83C);
            }
        }
        long now = this.minecraft.level.getGameTime();
        int northSouth = shown(plan.colour(Road.NORTH_SOUTH, now), now);
        int eastWest = shown(plan.colour(Road.EAST_WEST, now), now);
        lamp(graphics, x + 24, y + 20, northSouth);
        lamp(graphics, x + 60, y + 64, northSouth);
        lamp(graphics, x + 20, y + 60, eastWest);
        lamp(graphics, x + 64, y + 24, eastWest);
    }

    private static int shown(Colour colour, long now) {
        return switch (colour) {
            case RED -> 0xFFE22C24;
            case YELLOW -> 0xFFF6C428;
            case GREEN -> 0xFF3CC850;
            case BLINK -> now % 20 < 10 ? 0xFFF6C428 : 0xFF48380C;
            case OFF -> 0xFF34363C;
        };
    }

    private static void lamp(GuiGraphicsExtractor graphics, int x, int y, int argb) {
        graphics.fill(x - 4, y - 5, x + 4, y + 5, 0xFF141418);
        graphics.fill(x - 5, y - 4, x + 5, y + 4, 0xFF141418);
        graphics.fill(x - 2, y - 3, x + 2, y + 3, argb);
        graphics.fill(x - 3, y - 2, x + 3, y + 2, argb);
    }

    private int secondsAt(double mouseX) {
        double along = (mouseX - this.left - BARS_X - 3) / (BARS_WIDTH - 6);
        return Mth.clamp((int) Math.round(Mth.lerp(along, TrafficPlan.SHORTEST, TrafficPlan.LONGEST) / 20),
                TrafficPlan.SHORTEST / 20, TrafficPlan.LONGEST / 20);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        TrafficLightBlockEntity light = light();
        if (light != null && light.plan().mode() == Mode.AUTOMATIC) {
            for (int bar = 0; bar < 2; bar++) {
                int barY = this.top + BARS_Y[bar] + 8;
                if (event.x() >= this.left + BARS_X && event.x() < this.left + BARS_X + BARS_WIDTH && event.y() >= barY
                        && event.y() < barY + 10) {
                    this.dragging = bar;
                    this.seconds = secondsAt(event.x());
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.dragging >= 0) {
            this.seconds = secondsAt(event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.dragging >= 0) {
            TrafficLightBlockEntity light = light();
            if (light != null && light.plan().green(ROADS[this.dragging]) != this.seconds * 20) {
                send(Mode.AUTOMATIC, light.plan().hand(), this.dragging, this.seconds);
            }
            this.dragging = -1;
            return true;
        }
        return super.mouseReleased(event);
    }

    /** The inventory key closes it, as with other screens. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) {
            return true;
        }
        if (this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
