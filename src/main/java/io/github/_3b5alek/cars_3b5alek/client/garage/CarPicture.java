package io.github._3b5alek.cars_3b5alek.client.garage;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jspecify.annotations.Nullable;

import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;

/**
 * A request to draw a car inside a screen. The game draws such "pictures in a picture" into their
 * own texture, so real 3D geometry can sit among flat buttons.
 */
public record CarPicture(CarBuild build, int groups, int paint, String plate, float turn, int x0, int y0, int x1, int y1, float scale,
        @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds)
        implements PictureInPictureRenderState {
}
