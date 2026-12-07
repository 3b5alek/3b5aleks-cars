package io.github._3b5alek.cars_3b5alek.client;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.road.PaintRollerItem;
import io.github._3b5alek.cars_3b5alek.road.RoadLine;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * While sneaking with a paint roller, shows every line style as a picture above the hotbar and frames the chosen one.
 * It only draws: the style itself is changed by the server and arrives here on the roller.
 */
@EventBusSubscriber(modid = CarsMod.MODID, value = Dist.CLIENT)
public final class PaintStyleHud {
    private static final int TEXTURE = 16;
    /** Same as the texture. Twice this would cover the crosshair on a default-sized window. */
    private static final int PICTURE = 16;
    private static final int CELL = 44;
    /** Space kept free at the bottom of the screen for the hotbar, hearts and item name. */
    private static final int BOTTOM_MARGIN = 72;
    private static final int LINE_HEIGHT = 9;
    private static final int CHOSEN = 0xFFFFFFFF;
    private static final int OTHER = 0xFFA0A0A0;

    private PaintStyleHud() {
    }

    @SubscribeEvent
    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME,
                Identifier.fromNamespaceAndPath(CarsMod.MODID, "paint_style"), PaintStyleHud::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.isSpectator() || !player.isShiftKeyDown()
                || minecraft.gui.hud.isHidden()) {
            return;
        }
        ItemStack roller = heldRoller(player);
        if (roller == null) {
            return;
        }
        RoadLine chosen = PaintRollerItem.style(roller);

        int count = RoadLine.values().length - 1; // every style except NONE
        int left = (graphics.guiWidth() - count * CELL) / 2;
        int top = graphics.guiHeight() - BOTTOM_MARGIN - PICTURE - 3 - 2 * LINE_HEIGHT;

        int column = 0;
        for (RoadLine line : RoadLine.values()) {
            if (line == RoadLine.NONE) {
                continue;
            }
            int centre = left + column++ * CELL + CELL / 2;
            int x = centre - PICTURE / 2;
            int colour = line == chosen ? CHOSEN : OTHER;

            Identifier texture = Identifier.fromNamespaceAndPath(
                    CarsMod.MODID, "textures/block/asphalt_" + line.getSerializedName() + ".png");
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, top, 0.0F, 0.0F,
                    PICTURE, PICTURE, TEXTURE, TEXTURE, TEXTURE, TEXTURE);
            if (line == chosen) {
                graphics.outline(x - 2, top - 2, PICTURE + 4, PICTURE + 4, CHOSEN);
                graphics.outline(x - 1, top - 1, PICTURE + 2, PICTURE + 2, CHOSEN);
            }

            String key = "line." + CarsMod.MODID + "." + line.getSerializedName();
            graphics.centeredText(minecraft.font, Component.translatable(key + ".colour"),
                    centre, top + PICTURE + 3, colour);
            graphics.centeredText(minecraft.font, Component.translatable(key + ".kind"),
                    centre, top + PICTURE + 3 + LINE_HEIGHT, colour);
        }
    }

    /** The roller in the main hand, otherwise the off hand, otherwise null. */
    private static ItemStack heldRoller(LocalPlayer player) {
        if (player.getMainHandItem().getItem() instanceof PaintRollerItem) {
            return player.getMainHandItem();
        }
        return player.getOffhandItem().getItem() instanceof PaintRollerItem ? player.getOffhandItem() : null;
    }
}
