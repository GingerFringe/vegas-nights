package com.casinocraft.client;

import com.casinocraft.client.render.CasinoNpcRenderer;
import com.casinocraft.client.screen.BaccaratScreen;
import com.casinocraft.client.screen.BigSixScreen;
import com.casinocraft.client.screen.BlackjackScreen;
import com.casinocraft.client.screen.CashierScreen;
import com.casinocraft.client.screen.CasinoScreen;
import com.casinocraft.client.screen.CrapsScreen;
import com.casinocraft.client.screen.KenoScreen;
import com.casinocraft.client.screen.RouletteScreen;
import com.casinocraft.client.screen.SettingsScreen;
import com.casinocraft.client.screen.SlotsScreen;
import com.casinocraft.client.screen.ThreeCardPokerScreen;
import com.casinocraft.client.screen.VideoPokerScreen;
import com.casinocraft.net.CasinoPayloads;
import com.casinocraft.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public class CasinoCraftClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRenderers.register(ModEntities.NPC, CasinoNpcRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(
                com.casinocraft.client.render.CarModel.LAYER, com.casinocraft.client.render.CarModel::createLayer);
        EntityRenderers.register(ModEntities.CAR, com.casinocraft.client.render.CarRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(
                com.casinocraft.client.render.GangsterRenderer.JOSE_LAYER, com.casinocraft.client.render.GangsterRenderer::createJoseLayer);
        EntityRenderers.register(ModEntities.JOSE, com.casinocraft.client.render.GangsterRenderer::jose);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(com.casinocraft.registry.ModBlocks.STORE_SIGN_ENTITY, com.casinocraft.client.render.StoreSignRenderer::new);
        EntityRenderers.register(ModEntities.GOON, com.casinocraft.client.render.GangsterRenderer::new);
        if (com.casinocraft.registry.ModBlocks.CANNABIS_CROP != null)
        net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(com.casinocraft.registry.ModBlocks.CANNABIS_CROP,
                net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT);
        IntoxicationOverlay.register();
        ClubMusic.init();
        ClientPlayNetworking.registerGlobalReceiver(CasinoPayloads.State.TYPE, (payload, ctx) -> {
            Minecraft mc = ctx.client();
            if (payload.open()) {
                CasinoScreen s = create(payload.screen(), payload.pos());
                if (s == null) return;
                s.update(payload.data());
                mc.setScreen(s);
            } else if (mc.screen instanceof CasinoScreen cs && cs.screenId().equals(payload.screen())) {
                cs.update(payload.data());
            }
        });
    }

    private static CasinoScreen create(String id, BlockPos pos) {
        return switch (id) {
            case "slots" -> new SlotsScreen(pos);
            case "blackjack" -> new BlackjackScreen(pos);
            case "roulette" -> new RouletteScreen(pos);
            case "baccarat" -> new BaccaratScreen(pos);
            case "three_card_poker" -> new ThreeCardPokerScreen(pos);
            case "craps" -> new CrapsScreen("craps", pos, false);
            case "crapless_craps" -> new CrapsScreen("crapless_craps", pos, true);
            case "video_poker" -> new VideoPokerScreen(pos);
            case "big_six" -> new BigSixScreen(pos);
            case "keno" -> new KenoScreen(pos);
            case "cashier" -> new CashierScreen(pos);
            case "horse_racing", "car_racing" -> new com.casinocraft.client.screen.RacingScreen(id, pos);
            case "settings" -> new SettingsScreen(pos);
            case "shop" -> new com.casinocraft.client.screen.ShopScreen(pos);
            case "handbook" -> new com.casinocraft.client.screen.HandbookScreen(pos);
            case "scratch" -> new com.casinocraft.client.screen.ScratchScreen(pos);
            case "loan_shark" -> new com.casinocraft.client.screen.LoanScreen(pos);
            case "vault" -> new com.casinocraft.client.screen.VaultScreen(pos);
            default -> null;
        };
    }
}
