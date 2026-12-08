package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** What the renderer remembers about one car for one frame. */
public class CarRenderState extends EntityRenderState {
    public float yRot;
    /** The lean on a slope: radians nose up, and how far the middle is lowered. */
    public float pitch;
    public float drop;
    public CarBuild build = CarBuild.basic(CarBody.ROADSTER);
}
