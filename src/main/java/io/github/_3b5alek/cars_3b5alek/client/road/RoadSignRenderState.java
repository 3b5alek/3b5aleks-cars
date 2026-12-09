package io.github._3b5alek.cars_3b5alek.client.road;

import io.github._3b5alek.cars_3b5alek.road.SignDesign;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

/** What the renderer needs about one sign for one frame. */
public class RoadSignRenderState extends BlockEntityRenderState {
    SignDesign design = SignDesign.DEFAULT;
    float yRot;
    boolean wall;
    int faceLight;
}
