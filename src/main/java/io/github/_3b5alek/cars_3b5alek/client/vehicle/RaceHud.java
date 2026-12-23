package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.road.RaceTracks;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.RacePayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.jspecify.annotations.Nullable;

/** The lap timer at the top of the screen, from crossing a start line until getting out of the car. */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class RaceHud {
    private static @Nullable RacePayload lap;
    /** The game time the lap began, and the car it is driven in. */
    private static double began;
    private static @Nullable Entity car;

    private RaceHud() {
    }

    @SubscribeEvent
    static void registerPayload(RegisterClientPayloadHandlersEvent event) {
        event.register(RacePayload.TYPE, (payload, context) -> {
            Minecraft game = Minecraft.getInstance();
            if (game.player != null && game.level != null) {
                lap = payload;
                began = game.level.getGameTime() - payload.running() / 50.0;
                car = game.player.getVehicle();
            }
        });
    }

    @SubscribeEvent
    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME,
                Identifier.fromNamespaceAndPath(CarsMod.MODID, "race"), RaceHud::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft game = Minecraft.getInstance();
        if (lap == null || game.player == null || game.level == null || game.gui.hud.isHidden()) {
            return;
        }
        if (!(game.player.getVehicle() instanceof CarEntity now) || now != car || now.getDriver() != game.player) {
            lap = null;
            car = null;
            return;
        }
        double ticks = game.level.getGameTime() + delta.getGameTimeDeltaPartialTick(false) - began;
        String time = RaceTracks.time((int) Math.max(0, ticks * 50));
        Component gates = RaceTracks.text("hud.checkpoints", lap.passed(), lap.checkpoints());
        Component times = lap.record() == 0 ? RaceTracks.text("hud.first")
                : lap.last() == 0 ? RaceTracks.text("hud.record", RaceTracks.time(lap.record()))
                : RaceTracks.text("hud.both", RaceTracks.time(lap.last()), RaceTracks.time(lap.record()));
        int middle = graphics.guiWidth() / 2;
        int half = Math.max(52, Math.max(game.font.width(gates), game.font.width(times)) / 2 + 6);
        graphics.fill(middle - half, 4, middle + half, 48, 0xA0101018);
        // The time does not jump about as its digits change: it is centred by a fixed text.
        int left = game.font.width("0:00.00".length() < time.length() ? "00:00.00" : "0:00.00");
        graphics.pose().pushMatrix();
        graphics.pose().translate(middle - left, 8);
        graphics.pose().scale(2, 2);
        graphics.text(game.font, time, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popMatrix();
        graphics.centeredText(game.font, gates, middle, 27, lap.passed() >= lap.checkpoints() ? 0xFF7CE08A : 0xFFE8E8EC);
        graphics.centeredText(game.font, times, middle, 37, 0xFFB8BCC8);
    }
}
