package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** While driving: the keys, down the right edge, each as a small key cap and what it does. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class DriveGuideHud {
    private static final int ROW = 16;
    private static final float SCALE = 0.7F;

    private DriveGuideHud() {
    }

    @SubscribeEvent
    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME,
                Identifier.fromNamespaceAndPath(CarsMod.MODID, "drive_guide"), DriveGuideHud::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.gui.hud.isHidden()
                || !(minecraft.player.getVehicle() instanceof CarEntity car)) {
            return;
        }
        var options = minecraft.options;
        // The driver sees the driving keys; a passenger only what a passenger can do.
        Object[][] rows = car.getDriver() == minecraft.player ? (car.canTow() ? new Object[][] {
            {options.keyUp, "go"}, {options.keyJump, "brake"}, {options.keyDown, "reverse"}, {options.keyLeft, "left"},
            {options.keyRight, "right"}, {CarKeys.LIGHTS, car.isLightsOn() ? "lights_off" : "lights_on"},
            {CarKeys.HORN, "horn"}, {CarKeys.LEFT, "indicators", CarKeys.RIGHT}, {CarKeys.HAZARD, "hazard"},
            {CarKeys.HITCH, car.trailer() != null ? "unhitch" : car.trailerInReach() != null ? "hitch_near" : "hitch"},
            {CarKeys.SEAT, "seat"}, {options.keyInventory, "car_screen"}, {options.keyShift, "exit"},
        } : new Object[][] {
            {options.keyUp, "go"}, {options.keyJump, "brake"}, {options.keyDown, "reverse"}, {options.keyLeft, "left"},
            {options.keyRight, "right"}, {CarKeys.LIGHTS, car.isLightsOn() ? "lights_off" : "lights_on"},
            {CarKeys.HORN, "horn"}, {CarKeys.LEFT, "indicators", CarKeys.RIGHT}, {CarKeys.HAZARD, "hazard"},
            {CarKeys.SEAT, "seat"}, {options.keyInventory, "car_screen"}, {options.keyShift, "exit"},
        }) : new Object[][] {
            {CarKeys.SEAT, "seat"}, {options.keyInventory, "car_screen"}, {options.keyShift, "exit"},
        };
        graphics.pose().pushMatrix();
        graphics.pose().scale(SCALE, SCALE);
        int width = (int) (graphics.guiWidth() / SCALE);
        int top = (int) (graphics.guiHeight() / SCALE) / 2 - rows.length * ROW / 2;
        for (int i = 0; i < rows.length; i++) {
            KeyMapping key = (KeyMapping) rows[i][0];
            Component cap = key.getTranslatedKeyMessage();
            if (rows[i].length > 2) {
                // Two keys that do the two halves of one thing share a cap.
                cap = Component.empty().append(cap).append(" ").append(((KeyMapping) rows[i][2]).getTranslatedKeyMessage());
            }
            Component label = Component.translatable("guide." + CarsMod.MODID + "." + rows[i][1]);
            int capWide = Math.max(14, minecraft.font.width(cap) + 8);
            int labelWide = minecraft.font.width(label);
            int right = width - 6;
            int y = top + i * ROW;
            graphics.fill(right - labelWide - capWide - 12, y - 1, right, y + ROW - 3, 0x80101018);
            int capX = right - labelWide - capWide - 8;
            graphics.fill(capX, y, capX + capWide, y + ROW - 5, 0xFFD8DAE2);
            graphics.fill(capX + 1, y + 1, capX + capWide - 1, y + ROW - 6, 0xFF3A3C48);
            graphics.centeredText(minecraft.font, cap, capX + capWide / 2, y + 2, 0xFFFFFFFF);
            graphics.text(minecraft.font, label, right - labelWide - 3, y + 2, 0xFFE8E8EC, true);
        }
        graphics.pose().popMatrix();
    }
}
