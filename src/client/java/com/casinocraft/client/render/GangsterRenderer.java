package com.casinocraft.client.render;

import com.casinocraft.CasinoCraft;
import com.casinocraft.boss.Gangster;
import com.casinocraft.boss.GoonEntity;
import com.casinocraft.boss.JoseEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Jose and his crew: player-shaped (Jose with a beer belly), aiming their guns, Jose drinking from the beer in his left hand. */
public class GangsterRenderer extends HumanoidMobRenderer<Gangster, GangsterRenderer.State, GangsterRenderer.Model> {
    private static final Identifier JOSE = CasinoCraft.id("textures/entity/boss/jose.png");
    private static final Identifier[] GOONS = java.util.stream.IntStream.range(0, 11)
            .mapToObj(i -> CasinoCraft.id("textures/entity/boss/goon_" + i + ".png")).toArray(Identifier[]::new);

    public static class State extends HumanoidRenderState {
        boolean aiming, drinking, jose;
        int variant;
    }

    public static class Model extends HumanoidModel<State> {
        public Model(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(State s) {
            super.setupAnim(s);
            if (s.aiming) {
                rightArm.xRot = -1.5f + head.xRot;
                rightArm.yRot = -0.1f + head.yRot;
                rightArm.zRot = 0;
            }
            if (s.drinking) {
                leftArm.xRot = -2.0f;
                leftArm.yRot = 0.55f;
                leftArm.zRot = 0;
                head.xRot = -0.45f;
            }
        }
    }

    /** Jose's own body: the player shape plus a beer belly hanging out under his T-shirt. */
    public static final net.minecraft.client.model.geom.ModelLayerLocation JOSE_LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(CasinoCraft.id("jose"), "main");

    public static net.minecraft.client.model.geom.builders.LayerDefinition createJoseLayer() {
        var mesh = net.minecraft.client.model.player.PlayerModel.createMesh(net.minecraft.client.model.geom.builders.CubeDeformation.NONE, false);
        var body = mesh.getRoot().getChild("body");
        // The gut (8 wide, 6 tall, 3 deep) and a rounder bulge in front of it, textured on the
        // right half of a 128x64 skin; the player parts keep their usual places on the left half.
        body.addOrReplaceChild("belly", net.minecraft.client.model.geom.builders.CubeListBuilder.create()
                        .texOffs(64, 0).addBox(-4.0f, 5.0f, -5.0f, 8.0f, 6.0f, 3.0f)
                        .texOffs(64, 16).addBox(-3.0f, 6.0f, -6.0f, 6.0f, 4.0f, 1.0f),
                net.minecraft.client.model.geom.PartPose.ZERO);
        return net.minecraft.client.model.geom.builders.LayerDefinition.create(mesh, 128, 64);
    }

    public GangsterRenderer(EntityRendererProvider.Context ctx) {
        this(ctx, ModelLayers.PLAYER);
    }

    public GangsterRenderer(EntityRendererProvider.Context ctx, net.minecraft.client.model.geom.ModelLayerLocation layer) {
        super(ctx, new Model(ctx.bakeLayer(layer)), 0.5f);
        // Worn armor: the police officers' vests.
        addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,
                net.minecraft.client.renderer.entity.ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, ctx.getModelSet(), Model::new),
                ctx.getEquipmentRenderer()));
    }

    public static GangsterRenderer jose(EntityRendererProvider.Context ctx) {
        return new GangsterRenderer(ctx, JOSE_LAYER);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Gangster g, State s, float partialTick) {
        super.extractRenderState(g, s, partialTick);
        s.aiming = g.aiming();
        s.jose = g instanceof JoseEntity;
        s.drinking = g instanceof JoseEntity j && j.drinking();
        s.variant = g instanceof GoonEntity goon ? goon.variant() : 0;
        if (s.jose) s.scale *= 1.08f;
    }

    @Override
    public Identifier getTextureLocation(State s) {
        return s.jose ? JOSE : GOONS[Math.floorMod(s.variant, GOONS.length)];
    }
}
