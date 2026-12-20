package com.casinocraft.client.render;

import com.casinocraft.CasinoCraft;
import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Map;

public class CasinoNpcRenderer extends HumanoidMobRenderer<CasinoNpc, CasinoNpcRenderState, CasinoNpcModel> {
    private static final Map<NpcLook, Identifier> TEXTURES = new EnumMap<>(NpcLook.class);

    static {
        for (NpcLook l : NpcLook.values()) TEXTURES.put(l, CasinoCraft.id("textures/entity/npc/" + l.textureName() + ".png"));
    }

    public CasinoNpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CasinoNpcModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public CasinoNpcRenderState createRenderState() {
        return new CasinoNpcRenderState();
    }

    @Override
    public void extractRenderState(CasinoNpc npc, CasinoNpcRenderState s, float partialTick) {
        super.extractRenderState(npc, s, partialTick);
        s.look = npc.look();
        s.pose = npc.npcPose();
        s.isPassenger = s.pose == NpcPose.SIT;
        int h = npc.getUUID().hashCode();
        s.phase = (h & 0xff) * 0.7f;
        // A little variety in height so the crowd doesn't look cloned
        s.scale *= 0.94f + ((h >>> 8) & 0xf) / 150f;
        if (s.pose != NpcPose.STAND) s.walkAnimationSpeed = 0;
        if (s.pose == NpcPose.COWER) s.isCrouching = true;
        if (s.pose == NpcPose.PRONE || s.pose == NpcPose.COWER) s.nameTagAttachment = null;
    }

    @Override
    protected void setupRotations(CasinoNpcRenderState s, com.mojang.blaze3d.vertex.PoseStack pose, float bodyRot, float scale) {
        super.setupRotations(s, pose, bodyRot, scale);
        if (s.pose == NpcPose.POLE) {
            // Circle slowly around the pole, holding it at arm's length.
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((s.ageInTicks + s.phase) * 1.5f));
            pose.translate(0, 0, -0.32);
        }
        if (s.pose == NpcPose.PRONE) {
            // Face down on the floor, like a swimmer on dry land.
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90f));
            pose.translate(0, -1.0, 0.14);
        }
        if (s.pose == NpcPose.COWER) pose.translate(0, -0.25, 0);
    }

    @Override
    public Identifier getTextureLocation(CasinoNpcRenderState s) {
        return TEXTURES.get(s.look);
    }
}
