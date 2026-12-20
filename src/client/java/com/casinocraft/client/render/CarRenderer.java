package com.casinocraft.client.render;

import com.casinocraft.CasinoCraft;
import com.casinocraft.entity.CarColor;
import com.casinocraft.entity.CarEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

public class CarRenderer extends MobRenderer<CarEntity, CarRenderState, CarModel> {
    private static final Map<CarColor, Identifier> TEXTURES = new EnumMap<>(CarColor.class);

    static {
        for (CarColor c : CarColor.values()) TEXTURES.put(c, CasinoCraft.id("textures/entity/car/" + c.id() + ".png"));
    }

    public CarRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CarModel(ctx.bakeLayer(CarModel.LAYER)), 1.3f);
    }

    @Override
    public CarRenderState createRenderState() {
        return new CarRenderState();
    }

    @Override
    public void extractRenderState(CarEntity car, CarRenderState s, float partialTick) {
        super.extractRenderState(car, s, partialTick);
        s.color = car.color();
        s.wheelSpin = Mth.lerp(partialTick, car.wheelSpinO, car.wheelSpin);
        s.steer = car.steer;
        s.walkAnimationSpeed = 0;
    }

    @Override
    public Identifier getTextureLocation(CarRenderState s) {
        return TEXTURES.get(s.color);
    }
}
