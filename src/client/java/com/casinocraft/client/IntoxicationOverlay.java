package com.casinocraft.client;

import com.casinocraft.CasinoCraft;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * The screen side of being drunk or high (the camera side is {@link IntoxicationFx}).
 * Drunk: an amber glow at the edges, vision that closes in from level 2, and from level 4 the screen
 * keeps fading toward black. High: a green haze that turns into a slowly cycling rainbow ring, and
 * the whole screen drifts through colors.
 */
final class IntoxicationOverlay {
    private IntoxicationOverlay() {}

    static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, CasinoCraft.id("intoxication"), IntoxicationOverlay::render);
        IntoxicationFx.register();
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float t = mc.player.tickCount + partial;
        float d = IntoxicationFx.drunk(partial), h = IntoxicationFx.high(partial);
        int w = g.guiWidth(), hh = g.guiHeight();
        if (h > 0) {
            // The whole view drifts through colors, and a rainbow ring breathes at the edges
            int tint = Mth.hsvToRgb((t * 0.004f) % 1f, 0.7f, 1f) & 0xFFFFFF;
            g.fill(0, 0, w, hh, ((int) (255 * Math.min(0.24f, 0.05f * h)) << 24) | tint);
            haze(g, 0x50D070, h * 0.11f, t * 0.03f + 2f);
            if (h > 1.5f) {
                int ring = Mth.hsvToRgb((t * 0.007f + 0.5f) % 1f, 0.8f, 1f) & 0xFFFFFF;
                haze(g, ring, (h - 1.5f) * 0.08f, t * 0.05f);
            }
        }
        if (d > 0) {
            // A warm, beer-goggle glow over everything that swells and fades
            float glow = Math.min(0.2f, 0.04f * d) * (0.8f + 0.2f * Mth.sin(t * 0.06f));
            g.fill(0, 0, w, hh, ((int) (255 * glow) << 24) | 0xE09A3A);
            haze(g, 0xD08A30, d * 0.13f, t * 0.05f);
            if (d > 1.5f) haze(g, 0x000000, (d - 1.5f) * 0.16f * (0.75f + 0.25f * Mth.sin(t * 0.07f)), 0f);
            if (d > 4f) {
                float s = Mth.sin(t * 0.017f);
                float black = (float) Math.pow(Math.max(0, s), 6) * 0.9f * Math.min(1f, d - 4f);
                if (black > 0.01f) g.fill(0, 0, w, hh, ((int) (255 * black) << 24));
            }
        }
    }

    private static void haze(GuiGraphics g, int rgb, float strength, float phase) {
        if (strength <= 0) return;
        int w = g.guiWidth(), h = g.guiHeight();
        float pulse = 0.75f + 0.25f * Mth.sin(phase);
        int bands = 12;
        int edge = Math.min(w, h) / 3;
        for (int i = 0; i < bands; i++) {
            float k = 1f - i / (float) bands;
            int a = (int) (255 * Mth.clamp(strength * pulse * k * k, 0f, 0.75f));
            if (a <= 0) continue;
            int c = (a << 24) | rgb;
            int d = edge * i / bands, d2 = edge * (i + 1) / bands;
            g.fill(d, d, w - d, d2, c);                  // top
            g.fill(d, h - d2, w - d, h - d, c);          // bottom
            g.fill(d, d2, d2, h - d2, c);                // left
            g.fill(w - d2, d2, w - d, h - d2, c);        // right
        }
    }
}
