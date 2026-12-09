package io.github._3b5alek.cars_3b5alek.client.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.Fueled;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** While in a car or motor boat: a fuel dial with the speed beside it, in the bottom right corner. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class FuelHud {
    private static final int RADIUS = 26;

    private FuelHud() {
    }

    @SubscribeEvent
    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME,
                Identifier.fromNamespaceAndPath(CarsMod.MODID, "fuel_dial"), FuelHud::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gui.hud.isHidden() || !(player.getVehicle() instanceof Fueled car) || !car.usesFuel()) {
            return;
        }
        int percent = car.getFuelPercent();
        int middle = graphics.guiWidth() - RADIUS - 6;
        int base = graphics.guiHeight() - 18;
        // A half disc, one row at a time.
        for (int row = 0; row <= RADIUS + 1; row++) {
            int half = (int) Math.sqrt((RADIUS + 1) * (RADIUS + 1) - row * row);
            graphics.fill(middle - half, base - row, middle + half + 1, base - row + 1, 0xFFB8BCC8);
        }
        for (int row = 0; row <= RADIUS; row++) {
            int half = (int) Math.sqrt(RADIUS * RADIUS - row * row);
            graphics.fill(middle - half, base - row, middle + half, base - row + 1, 0xE0222228);
        }
        // Five marks, the first one red: running low.
        for (int mark = 0; mark <= 4; mark++) {
            dot(graphics, middle, base, mark / 4.0, RADIUS - 3, mark == 0 ? 0xFFE0463C : 0xFFE8E8EC);
        }
        for (int along = 0; along < RADIUS - 5; along++) {
            dot(graphics, middle, base, percent / 100.0, along, 0xFFF08828);
        }
        graphics.text(minecraft.font, "E", middle - RADIUS, base + 3, 0xFFFFFFFF, true);
        graphics.text(minecraft.font, "F", middle + RADIUS - 5, base + 3, 0xFFFFFFFF, true);
        graphics.centeredText(minecraft.font, percent + "%", middle, base + 3,
                percent <= 15 ? 0xFFFF6A5C : 0xFFFFFFFF);
        // Blocks are metres: blocks a tick, times 20 ticks, times 3.6.
        Entity ride = player.getVehicle();
        double moved = Math.hypot(ride.getX() - ride.xo, ride.getZ() - ride.zo);
        Component speed = Component.translatable("hud." + CarsMod.MODID + ".speed", Math.round(moved * 72));
        graphics.text(minecraft.font, speed, middle - RADIUS - 6 - minecraft.font.width(speed), base - 6,
                0xFFFFFFFF, true);
    }

    /** A 2 by 2 point on the dial: share 0 is the left end, 1 the right. */
    private static void dot(GuiGraphicsExtractor graphics, int x, int y, double share, int radius, int colour) {
        double angle = Math.PI * (1 - share);
        int px = x + (int) Math.round(Math.cos(angle) * radius);
        int py = y - (int) Math.round(Math.sin(angle) * radius);
        graphics.fill(px - 1, py - 1, px + 1, py + 1, colour);
    }
}
