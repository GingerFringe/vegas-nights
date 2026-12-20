package com.casinocraft.client.render;

import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public class CasinoNpcRenderState extends HumanoidRenderState {
    public NpcLook look = NpcLook.GUEST_CASUAL;
    public NpcPose pose = NpcPose.STAND;
    public float phase;
}
