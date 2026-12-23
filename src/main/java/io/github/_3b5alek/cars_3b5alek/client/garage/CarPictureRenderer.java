package io.github._3b5alek.cars_3b5alek.client.garage;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github._3b5alek.cars_3b5alek.client.vehicle.CarModels;
import io.github._3b5alek.cars_3b5alek.client.vehicle.CarRenderer;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;

class CarPictureRenderer extends PictureInPictureRenderer<CarPicture> {
    /** Full daylight, whatever the world outside is like. */
    private static final int LIGHT = 0xF000F0;

    @Override
    public Class<CarPicture> getRenderStateClass() {
        return CarPicture.class;
    }

    @Override
    protected void renderToTexture(CarPicture picture, PoseStack poseStack, SubmitNodeCollector collector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        // Screens count downwards, so turn the model the right way up, then look a little from above.
        poseStack.rotateDegrees(Axis.ZP, 180);
        poseStack.rotateDegrees(Axis.XP, -16);
        poseStack.rotateDegrees(Axis.YP, picture.turn());
        poseStack.translate(0, -(1.0F + picture.build().lift() / 32.0F), 0);
        CarRenderer.submit(CarModels.partial(picture.build(), picture.groups(), picture.paint()), picture.build().body().centreX, 0,
                picture.build().body().length / 2.0F, LIGHT, poseStack, collector);
        CarRenderer.submitPlate(picture.build(), picture.plate(), picture.build().body().length / 2.0F, 0, LIGHT,
                poseStack, collector);
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "garage car";
    }
}
