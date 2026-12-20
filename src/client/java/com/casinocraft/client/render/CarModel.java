package com.casinocraft.client.render;

import com.casinocraft.CasinoCraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A two-seat coupe built from boxes, about 1.75 blocks wide and 3.75 long. Model space: y points
 * down with the ground at 24, and the front of the car is -z. Each part reads its color from its
 * own patch of the texture (see tools/gen_cars.py).
 */
public class CarModel extends EntityModel<CarRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CasinoCraft.id("car"), "main");
    private static final String[] WHEELS = {"wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr"};

    private final ModelPart[] wheels = new ModelPart[4];

    public CarModel(ModelPart root) {
        super(root);
        for (int i = 0; i < 4; i++) wheels[i] = root.getChild(WHEELS[i]);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Paint: chassis and roof
        root.addOrReplaceChild("chassis", CubeListBuilder.create().texOffs(0, 0).addBox(-14, 12, -30, 28, 8, 60), PartPose.ZERO);
        root.addOrReplaceChild("roof", CubeListBuilder.create().texOffs(0, 70).addBox(-13, -1, -8, 26, 1, 23), PartPose.ZERO);
        // Glass cabin
        root.addOrReplaceChild("cabin", CubeListBuilder.create().texOffs(104, 70).addBox(-12, 0, -10, 24, 12, 26), PartPose.ZERO);
        // Chrome bumpers, lights
        root.addOrReplaceChild("bumper_front", CubeListBuilder.create().texOffs(180, 0).addBox(-14, 17, -31, 28, 3, 1), PartPose.ZERO);
        root.addOrReplaceChild("bumper_rear", CubeListBuilder.create().texOffs(180, 6).addBox(-14, 17, 30, 28, 3, 1), PartPose.ZERO);
        root.addOrReplaceChild("headlights", CubeListBuilder.create()
                .texOffs(180, 12).addBox(-13, 13, -31, 5, 3, 1)
                .texOffs(180, 12).addBox(8, 13, -31, 5, 3, 1), PartPose.ZERO);
        root.addOrReplaceChild("taillights", CubeListBuilder.create()
                .texOffs(200, 12).addBox(-13, 13, 30, 5, 2, 1)
                .texOffs(200, 12).addBox(8, 13, 30, 5, 2, 1), PartPose.ZERO);
        root.addOrReplaceChild("spoiler", CubeListBuilder.create().texOffs(0, 100).addBox(-13, 10, 27, 26, 1, 3), PartPose.ZERO);
        // Wheels turn about their own centers
        float[][] at = {{-13, -19}, {13, -19}, {-13, 19}, {13, 19}};
        for (int i = 0; i < 4; i++)
            root.addOrReplaceChild(WHEELS[i], CubeListBuilder.create().texOffs(180, 30).addBox(-2, -5, -5, 4, 10, 10),
                    PartPose.offset(at[i][0], 19, at[i][1]));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(CarRenderState s) {
        super.setupAnim(s);
        for (int i = 0; i < 4; i++) {
            wheels[i].xRot = s.wheelSpin;
            if (i < 2) wheels[i].yRot = s.steer;
        }
    }
}
