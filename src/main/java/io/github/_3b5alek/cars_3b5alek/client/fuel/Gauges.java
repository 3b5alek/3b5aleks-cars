package io.github._3b5alek.cars_3b5alek.client.fuel;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import java.util.List;

/** Drawing the fuel screens share: the plain grey panel, slot boxes, and tank gauges with a percent. */
public final class Gauges {
    private Gauges() {
    }

    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        g.fill(x + 2, y + 2, x + w - 1, y + h - 1, 0xFFC6C6C6);
    }

    public static void slots(GuiGraphicsExtractor g, int x, int y, List<Slot> slots) {
        for (Slot slot : slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF555555);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 17, y + slot.y + 17, 0xFFFFFFFF);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }
    }

    /** A tank gauge 16 wide and {@code height} tall filled from the bottom, with its percent under it. */
    public static void gauge(GuiGraphicsExtractor g, Font font, int x, int y, int height, int value, int max, int colour,
            int shine, Component label) {
        g.fill(x, y, x + 16, y + height + 2, 0xFF555555);
        g.fill(x + 1, y + 1, x + 15, y + height + 1, 0xFF2A2A30);
        int filled = height * Math.min(value, max) / Math.max(max, 1);
        g.fill(x + 1, y + height + 1 - filled, x + 15, y + height + 1, colour);
        if (filled > 2) {
            g.fill(x + 2, y + height + 1 - filled, x + 4, y + height + 1, shine);
        }
        String percent = (max == 0 ? 0 : Math.round(100f * Math.min(value, max) / max)) + "%";
        g.text(font, Component.literal(percent), x + 8 - font.width(percent) / 2, y + height + 5, 0xFF303030, false);
        g.text(font, label, x + 8 - font.width(label) / 2, y - 10, 0xFF404040, false);
    }

    /** A wide bar with the percent inside it, filled from the left. */
    public static void bar(GuiGraphicsExtractor g, Font font, int x, int y, int width, int value, int max, int colour) {
        g.fill(x, y, x + width, y + 14, 0xFF555555);
        g.fill(x + 1, y + 1, x + width - 1, y + 13, 0xFF2A2A30);
        int filled = (width - 2) * Math.min(value, max) / Math.max(max, 1);
        g.fill(x + 1, y + 1, x + 1 + filled, y + 13, colour);
        String percent = Math.round(100f * Math.min(value, max) / Math.max(max, 1)) + "%";
        g.text(font, Component.literal(percent), x + width / 2 - font.width(percent) / 2, y + 3, 0xFFFFFFFF, true);
    }
}
