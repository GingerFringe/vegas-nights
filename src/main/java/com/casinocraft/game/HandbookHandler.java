package com.casinocraft.game;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Credits;
import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.perm.CasinoRegions;
import com.casinocraft.perm.Managers;
import com.casinocraft.registry.ModEntities;
import com.casinocraft.registry.ModItems;
import com.casinocraft.shop.Shop;
import com.casinocraft.world.Builds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/** The handbook's manager tools. Every action re-checks the player's permissions. */
final class HandbookHandler extends GameHandler {
    HandbookHandler() {
        super(null);
    }

    @Override
    public CompoundTag state(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        var perm = CasinoConfig.get().permissions;
        boolean manager = Managers.isManager(p), owner = Managers.isOwner(p);
        t.putBoolean("manager", manager);
        t.putBoolean("owner", owner);
        t.putBoolean("canSettings", Managers.canChangeSettings(p));
        t.putBoolean("canCredits", Managers.can(p, perm.managersCanEditCredits));
        t.putBoolean("canBuild", Managers.can(p, perm.managersCanBuild));
        t.putBoolean("canTeleport", Managers.can(p, perm.managersCanTeleport));
        if (manager) {
            ListTag players = new ListTag();
            for (ServerPlayer o : p.level().getServer().getPlayerList().getPlayers()) {
                CompoundTag c = new CompoundTag();
                c.putString("name", o.getName().getString());
                c.putString("uuid", o.getUUID().toString());
                c.putLong("credits", Credits.get(o));
                c.putBoolean("manager", Managers.isManager(o));
                c.putBoolean("owner", Managers.isOwner(o));
                players.add(c);
            }
            t.put("players", players);
        }
        return t;
    }

    private static ServerPlayer target(ServerPlayer p, CompoundTag args) {
        try {
            ServerPlayer o = p.level().getServer().getPlayerList().getPlayer(UUID.fromString(args.getStringOr("uuid", "")));
            if (o == null) throw new GameError("That player is offline");
            return o;
        } catch (IllegalArgumentException e) {
            throw new GameError("Unknown player");
        }
    }

    @Override
    public String action(ServerPlayer p, String action, CompoundTag args) {
        if ("load".equals(action)) return null;
        if (!Managers.isManager(p)) throw new GameError("Only casino managers can use these tools");
        var perm = CasinoConfig.get().permissions;
        ServerLevel level = p.level();
        switch (action) {
            case "credits" -> {
                if (!Managers.can(p, perm.managersCanEditCredits)) throw new GameError("Managers can't edit credits on this world");
                ServerPlayer o = target(p, args);
                long amount = args.getLongOr("amount", 0);
                switch (args.getStringOr("op", "add")) {
                    case "set" -> Credits.set(o, amount);
                    default -> Credits.add(o, amount);
                }
                if (o != p) o.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        p.getName().getString() + " set your casino balance to " + Credits.get(o) + " credits"));
                return o.getName().getString() + " now has " + Credits.get(o) + " credits";
            }
            case "manager" -> {
                if (!Managers.isOwner(p)) throw new GameError("Only the host or an op can appoint managers");
                ServerPlayer o = target(p, args);
                if (Managers.isOwner(o)) throw new GameError(o.getName().getString() + " is the host or an op and is always a manager");
                boolean on = args.getBooleanOr("on", true);
                Managers.setManager(o, on);
                o.sendSystemMessage(net.minecraft.network.chat.Component.literal(on
                        ? "You are now a casino manager. Ask for a handbook with /casinocraft handbook."
                        : "You are no longer a casino manager."));
                return o.getName().getString() + (on ? " is now a manager" : " is no longer a manager");
            }
            case "build" -> {
                if (!Managers.can(p, perm.managersCanBuild)) throw new GameError("Managers can't build on this world");
                String what = args.getStringOr("what", "");
                var job = Builds.build(level, what, p.blockPosition(), p.getYRot());
                if (job == null) throw new GameError("Unknown building");
                if (job.isDone()) return "Built " + Builds.label(what) + " in front of you";
                job.whenComplete((ok, e) -> p.sendSystemMessage(net.minecraft.network.chat.Component.literal(e == null
                        ? "Built " + Builds.label(what) + " in front of you" : "Building failed: " + e.getMessage())));
                return "Loading the area for " + Builds.label(what) + "...";
            }
            case "npc" -> {
                if (!Managers.can(p, perm.managersCanBuild)) throw new GameError("Managers can't build on this world");
                Shop shop = Shop.byId(args.getStringOr("shop", ""));
                if (shop == null) throw new GameError("Unknown shop");
                CasinoNpc npc = ModEntities.NPC.create(level, EntitySpawnReason.COMMAND);
                if (npc == null) throw new GameError("Could not place the shopkeeper");
                var look = p.getLookAngle();
                double x = p.getX() + look.x * 2, z = p.getZ() + look.z * 2;
                float yaw = p.getYRot() + 180;
                npc.snapTo(Math.floor(x) + 0.5, p.getY(), Math.floor(z) + 0.5, yaw, 0);
                npc.face(yaw);
                npc.setLook(Builds.lookFor(shop));
                npc.setNpcPose(NpcPose.STAND);
                npc.setShop(shop);
                level.addFreshEntity(npc);
                return "Placed a " + shop.title;
            }
            case "tp" -> {
                if (!Managers.can(p, perm.managersCanTeleport)) throw new GameError("Managers can't teleport on this world");
                String what = args.getStringOr("what", "casino");
                if (!Builds.teleportToNearest(p, what)) throw new GameError("None found within range");
                return "Teleported to the nearest " + ("strip".equals(what) ? "Vegas strip" : "casino");
            }
            case "book" -> {
                ItemStack book = new ItemStack(ModItems.HANDBOOK);
                if (!p.getInventory().add(book)) p.drop(book, false);
                return "Here's a fresh handbook";
            }
            case "unprotect" -> {
                if (!Managers.can(p, perm.managersCanBuild)) throw new GameError("Managers can't build on this world");
                int n = CasinoRegions.get(level).removeAt(p.blockPosition());
                return n > 0 ? "Removed protection from the building you're standing in" : "No hand-built casino here (generated ones follow the Protect casinos setting)";
            }
            default -> throw new GameError("Unknown action");
        }
    }
}
