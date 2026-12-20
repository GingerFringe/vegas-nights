package com.casinocraft;

import com.casinocraft.command.CasinoCommands;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Credits;
import com.casinocraft.game.ServerGames;
import com.casinocraft.net.CasinoPayloads;
import com.casinocraft.registry.ModBlocks;
import com.casinocraft.registry.ModEntities;
import com.casinocraft.registry.ModTab;
import com.casinocraft.world.ModStructures;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CasinoCraft implements ModInitializer {
    public static final String MOD_ID = "casinocraft";
    public static final Logger LOGGER = LoggerFactory.getLogger("CasinoCraft");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        CasinoConfig.load();
        Credits.init();
        com.casinocraft.registry.ModSounds.init();
        com.casinocraft.registry.ModComponents.init();
        com.casinocraft.registry.ModEffects.init();
        ModBlocks.init();
        com.casinocraft.registry.ModItems.init();
        ModEntities.init();
        ModTab.init();
        ModStructures.init();
        CasinoPayloads.register();
        com.casinocraft.world.Builds.init();
        ServerGames.init();
        com.casinocraft.lottery.ScratchTickets.init();
        com.casinocraft.loans.LoanShark.init();
        com.casinocraft.heist.Heist.init();
        com.casinocraft.police.Police.init();
        com.casinocraft.perm.Managers.init();
        com.casinocraft.perm.Protection.init();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> com.casinocraft.perm.Managers.onJoin(handler.getPlayer())));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, env) -> CasinoCommands.register(dispatcher));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ServerGames.abandonAll(handler.getPlayer()));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            CasinoConfig.load();
            com.casinocraft.world.SpawnStrip.serverStarting(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(com.casinocraft.world.SpawnStrip::serverStarted);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> com.casinocraft.world.SpawnStrip.serverStopped());
        com.casinocraft.CasinoCraft.LOGGER.debug("Strip placement {}", com.casinocraft.world.StripPlacement.TYPE);
        LOGGER.info("CasinoCraft loaded: {} games ready", GameType.values().length - 1);
    }
}
