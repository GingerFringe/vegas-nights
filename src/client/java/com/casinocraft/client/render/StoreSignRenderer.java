package com.casinocraft.client.render;

import com.casinocraft.block.StoreSignBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws a storefront sign's name in glowing letters, centered across its row of panels. */
public class StoreSignRenderer implements BlockEntityRenderer<StoreSignBlockEntity, StoreSignRenderer.State> {
    public static class State extends BlockEntityRenderState {
        String text = "";
        int color, span;
        Direction facing = Direction.SOUTH;
    }

    private final Font font;

    public StoreSignRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StoreSignBlockEntity be, State s, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(be, s, partial, camera, crumbling);
        s.text = be.text;
        s.color = be.color;
        s.span = be.span;
        s.facing = be.getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)
                ? be.getBlockState().getValue(HorizontalDirectionalBlock.FACING) : Direction.SOUTH;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (s.text.isEmpty()) return;
        FormattedCharSequence line = Component.literal(s.text).getVisualOrderText();
        int w = Math.max(1, font.width(line));
        float scale = Math.min(s.span * 0.86f / w, 0.62f / 9f);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-s.facing.toYRot()));
        pose.translate((s.span - 1) / 2.0, 0, -0.5 + 3 / 16.0 + 0.012);
        pose.scale(scale, -scale, scale);
        int dark = (s.color & 0xFF000000) | ((s.color >> 2) & 0x3F3F3F);
        out.submitText(pose, -w / 2f, -4.5f, line, false, Font.DisplayMode.POLYGON_OFFSET, 15728880, s.color, 0, dark);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
