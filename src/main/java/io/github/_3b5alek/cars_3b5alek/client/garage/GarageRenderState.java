package io.github._3b5alek.cars_3b5alek.client.garage;

import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import org.jspecify.annotations.Nullable;

/** What the renderer remembers about one garage for one frame. */
public class GarageRenderState extends BlockEntityRenderState {
    public float yRot;
    /** Null while the holder is empty. */
    public @Nullable CarBuild build;
    public int groups;
    String plate = "";
    public boolean large;
}
