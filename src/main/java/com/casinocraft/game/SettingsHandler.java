package com.casinocraft.game;

import com.casinocraft.config.CasinoConfig;
import com.google.gson.JsonParseException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** The in-game settings screen; only admins or the singleplayer owner can use it. */
final class SettingsHandler extends GameHandler {
    SettingsHandler() {
        super(null);
    }

    @Override
    public CompoundTag state(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        if (ServerGames.isAdmin(p)) t.putString("json", CasinoConfig.toJson());
        return t;
    }

    @Override
    public String action(ServerPlayer p, String action, CompoundTag args) {
        if (!ServerGames.isAdmin(p)) throw new GameError("Only admins can change Vegas Nights settings");
        switch (action) {
            case "save" -> {
                try {
                    CasinoConfig.apply(args.getStringOr("json", ""));
                } catch (JsonParseException | IllegalStateException | NumberFormatException e) {
                    throw new GameError("Invalid settings: " + e.getMessage());
                }
                return "Settings saved";
            }
            case "reset" -> {
                CasinoConfig.resetToDefaults();
                return "Settings reset to casino defaults";
            }
            case "load" -> {
                return null;
            }
            default -> throw new GameError("Unknown action");
        }
    }
}
