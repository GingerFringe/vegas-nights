package com.casinocraft.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Player-shaped model with a few casino poses. */
public class CasinoNpcModel extends HumanoidModel<CasinoNpcRenderState> {
    public CasinoNpcModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(CasinoNpcRenderState s) {
        super.setupAnim(s);
        float t = s.ageInTicks + s.phase;
        switch (s.pose) {
            case CHEER -> {
                float wave = Mth.sin(t * 0.35f) * 0.25f;
                rightArm.xRot = -2.9f + wave;
                leftArm.xRot = -2.9f - wave;
                rightArm.zRot = 0.25f;
                leftArm.zRot = -0.25f;
            }
            case DEAL -> {
                rightArm.xRot = -0.95f + Mth.sin(t * 0.22f) * 0.22f;
                leftArm.xRot = -0.85f;
                rightArm.yRot = -0.25f;
                leftArm.yRot = 0.3f;
                head.xRot = 0.35f;
            }
            case SING -> {
                rightArm.xRot = -1.9f;
                rightArm.yRot = -0.55f;
                leftArm.xRot = -0.4f + Mth.sin(t * 0.12f) * 0.25f;
                leftArm.zRot = -0.7f - Mth.sin(t * 0.1f) * 0.3f;
                head.xRot = -0.15f + Mth.sin(t * 0.1f) * 0.08f;
                head.zRot = Mth.sin(t * 0.07f) * 0.1f;
            }
            case PLAY_MUSIC -> {
                rightArm.xRot = -1.25f + Mth.sin(t * 0.6f) * 0.12f;
                leftArm.xRot = -1.25f + Mth.cos(t * 0.6f) * 0.12f;
                rightArm.yRot = -0.35f;
                leftArm.yRot = 0.35f;
                head.xRot = 0.15f + Mth.sin(t * 0.3f) * 0.1f;
            }
            case DANCE -> {
                float k = Mth.sin(t * 0.3f);
                rightArm.xRot = -2.6f * Math.max(0, k);
                leftArm.xRot = -2.6f * Math.max(0, -k);
                rightArm.zRot = 0.4f;
                leftArm.zRot = -0.4f;
                rightLeg.xRot = Math.max(0, k) * -0.9f;
                leftLeg.xRot = Math.max(0, -k) * -0.9f;
                body.zRot = k * 0.06f;
                head.zRot = k * 0.12f;
            }
            case DRINK -> {
                float sip = Mth.sin(t * 0.05f);
                rightArm.xRot = sip > 0.6f ? -2.0f : -1.0f;
                rightArm.yRot = -0.4f;
                head.xRot = sip > 0.6f ? -0.3f : 0f;
            }
            case SMOKE -> {
                float puff = Mth.sin(t * 0.04f);
                rightArm.xRot = puff > 0.5f ? -1.9f : -0.6f;
                rightArm.yRot = -0.5f;
                leftArm.xRot = -0.2f;
                leftArm.zRot = -0.15f;
                head.xRot = puff > 0.5f ? -0.1f : 0.05f;
            }
            case WAVE -> {
                rightArm.xRot = -2.8f;
                rightArm.zRot = 0.3f + Mth.sin(t * 0.4f) * 0.35f;
            }
            case BOUNCE -> {
                float k = Mth.sin(t * 0.45f);
                rightArm.xRot = -2.7f + k * 0.3f;
                rightArm.zRot = 0.2f;
                leftArm.xRot = -0.5f - k * 0.4f;
                head.xRot = 0.2f + k * 0.2f;
                body.xRot = Math.abs(k) * 0.08f;
            }
            case DJ -> {
                rightArm.xRot = -1.1f + Mth.sin(t * 0.5f) * 0.15f;
                rightArm.yRot = -0.3f;
                leftArm.xRot = -2.2f + Mth.sin(t * 0.25f) * 0.3f;
                leftArm.zRot = -0.3f;
                head.xRot = 0.25f + Mth.sin(t * 0.5f) * 0.18f;
            }
            case POLE -> {
                float k = Mth.sin(t * 0.08f);
                rightArm.xRot = -2.9f;
                rightArm.zRot = 0.15f;
                leftArm.xRot = -0.4f;
                leftArm.zRot = -0.9f - k * 0.3f;
                rightLeg.xRot = -0.25f - Math.max(0, k) * 0.7f;
                leftLeg.xRot = 0.1f;
                body.zRot = k * 0.08f;
                head.xRot = -0.25f;
                head.zRot = -k * 0.15f;
            }
            case LOUNGE -> {
                float k = Mth.sin(t * 0.1f);
                rightArm.xRot = -0.3f;
                rightArm.zRot = 0.6f;
                leftArm.xRot = -0.2f;
                leftArm.zRot = -0.7f;
                body.zRot = k * 0.07f;
                head.zRot = k * 0.1f;
                rightLeg.xRot = -0.2f;
            }
            case COWER -> {
                // Ducked down, arms wrapped over the head, shaking a little.
                float shake = Mth.sin(t * 2.1f) * 0.03f;
                rightArm.xRot = -2.6f + shake;
                leftArm.xRot = -2.6f - shake;
                rightArm.zRot = 0.75f;
                leftArm.zRot = -0.75f;
                head.xRot = 0.6f;
            }
            case PRONE -> {
                // Flat on the floor (the renderer lays the body down), hands over the head.
                rightArm.xRot = -2.85f;
                leftArm.xRot = -2.85f;
                rightArm.zRot = 0.35f;
                leftArm.zRot = -0.35f;
                rightArm.yRot = 0;
                leftArm.yRot = 0;
                head.xRot = -0.2f;
                rightLeg.xRot = 0;
                leftLeg.xRot = 0;
                rightLeg.zRot = 0.05f;
                leftLeg.zRot = -0.05f;
            }
            default -> {
            }
        }
    }
}
