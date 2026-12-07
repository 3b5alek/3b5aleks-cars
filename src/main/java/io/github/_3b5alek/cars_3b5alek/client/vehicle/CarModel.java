package io.github._3b5alek.cars_3b5alek.client.vehicle;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * A stand-in open car made of boxes, until the real model is designed.
 * Units are sixteenths of a block; the front points to negative Z and up is negative Y.
 * The texture offsets match tools/make-car-texture.py.
 */
public class CarModel extends EntityModel<EntityRenderState> {
    public CarModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        box(root, "floor", 0, 0, -13, -8, -22, 26, 3, 44);
        box(root, "hood", 0, 48, -13, -15, -22, 26, 7, 14);
        box(root, "trunk", 84, 48, -13, -15, 12, 26, 7, 10);
        box(root, "left_door", 0, 72, 10, -15, -8, 3, 7, 20);
        box(root, "right_door", 0, 72, -13, -15, -8, 3, 7, 20);
        box(root, "seat_back", 80, 72, -10, -17, 9, 20, 9, 3);
        box(root, "windshield_bar", 128, 72, -13, -21, -10, 26, 1, 2);
        box(root, "left_post", 188, 72, 11, -20, -10, 2, 5, 2);
        box(root, "right_post", 188, 72, -13, -20, -10, 2, 5, 2);
        box(root, "left_headlight", 200, 72, 6, -13, -23, 4, 3, 1);
        box(root, "right_headlight", 200, 72, -10, -13, -23, 4, 3, 1);
        box(root, "left_taillight", 212, 72, 6, -13, 22, 4, 3, 1);
        box(root, "right_taillight", 212, 72, -10, -13, 22, 4, 3, 1);
        box(root, "front_left_wheel", 50, 72, 11, -10, -18, 4, 10, 10);
        box(root, "front_right_wheel", 50, 72, -15, -10, -18, 4, 10, 10);
        box(root, "back_left_wheel", 50, 72, 11, -10, 8, 4, 10, 10);
        box(root, "back_right_wheel", 50, 72, -15, -10, 8, 4, 10, 10);
        return LayerDefinition.create(mesh, 256, 128);
    }

    private static void box(PartDefinition root, String name, int u, int v,
            float x, float y, float z, float width, float height, float depth) {
        root.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth), PartPose.ZERO);
    }
}
