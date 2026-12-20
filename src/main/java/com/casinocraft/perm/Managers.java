package com.casinocraft.perm;

import com.casinocraft.CasinoCraft;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Credits;
import com.casinocraft.registry.ModItems;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;

/**
 * Who runs the casino. The host (owner of a singleplayer or LAN world) and ops are always
 * managers; they can appoint other players from the handbook.
 */
public final class Managers {
    private Managers() {}

    public static final AttachmentType<Boolean> MANAGER = AttachmentRegistry.create(CasinoCraft.id("manager"),
            b -> b.persistent(Codec.BOOL).initializer(() -> false).copyOnDeath());
    public static final AttachmentType<Boolean> WELCOMED = AttachmentRegistry.create(CasinoCraft.id("welcomed"),
            b -> b.persistent(Codec.BOOL).initializer(() -> false).copyOnDeath());

    public static void init() {}

    /** The world host or an operator. */
    public static boolean isOwner(ServerPlayer p) {
        return p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                || p.level().getServer().isSingleplayerOwner(p.nameAndId());
    }

    public static boolean isManager(ServerPlayer p) {
        return isOwner(p) || Boolean.TRUE.equals(p.getAttached(MANAGER));
    }

    public static void setManager(ServerPlayer p, boolean on) {
        p.setAttached(MANAGER, on);
    }

    public static boolean canChangeSettings(ServerPlayer p) {
        return isOwner(p) || (isManager(p) && CasinoConfig.get().permissions.managersCanChangeSettings);
    }

    public static boolean can(ServerPlayer p, boolean managerPermission) {
        return isOwner(p) || (isManager(p) && managerPermission);
    }

    /** First join: starting credits, and the handbook for the host. */
    public static void onJoin(ServerPlayer p) {
        if (Boolean.TRUE.equals(p.getAttached(WELCOMED))) return;
        p.setAttached(WELCOMED, true);
        CasinoConfig.General g = CasinoConfig.get().general;
        if (g.startingCredits > 0) {
            Credits.add(p, g.startingCredits);
            p.sendSystemMessage(Component.literal("Welcome to Vegas Nights! You start with " + g.startingCredits + " credits."));
        }
        if (g.giveHandbookToHost && isOwner(p)) {
            ItemStack book = new ItemStack(ModItems.HANDBOOK);
            if (!p.getInventory().add(book)) p.drop(book, false);
            p.sendSystemMessage(Component.literal("You're the casino manager. Open the Casino Manager's Handbook for the guide, settings and manager tools."));
        }
    }
}
