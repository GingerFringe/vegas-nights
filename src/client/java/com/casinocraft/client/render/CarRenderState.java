package com.casinocraft.client.render;

import com.casinocraft.entity.CarColor;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CarRenderState extends LivingEntityRenderState {
    public CarColor color = CarColor.RED;
    public float wheelSpin;
    public float steer;
}
