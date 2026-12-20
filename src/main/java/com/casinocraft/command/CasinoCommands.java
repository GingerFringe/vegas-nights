package com.casinocraft.command;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Credits;
import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.game.ServerGames;
import com.casinocraft.registry.ModEntities;
import com.casinocraft.world.CasinoPlacer;
import com.casinocraft.world.design.CasinoDesign;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Arrays;
import java.util.Locale;

/**
 * /casinocraft settings | credits [player] | credits set|add <player> <amount> |
 * open <pos> | build <design|strip> | tp casino|strip | handbook | npc <look> <pose> | reload
 */
public final class CasinoCommands {
    private CasinoCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        var root = d.register(Commands.literal("casinocraft")
                .then(Commands.literal("settings").executes(c -> {
                    ServerGames.openSettings(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("open").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            BlockPos pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(c, "pos");
                            if (!(p.level().getBlockState(pos).getBlock() instanceof com.casinocraft.block.GameBlock g)) {
                                c.getSource().sendFailure(Component.literal("No casino game at that position"));
                                return 0;
                            }
                            ServerGames.open(p, g.gameType(), pos);
                            return 1;
                        })))
                .then(Commands.literal("credits")
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            c.getSource().sendSuccess(() -> Component.literal("You have " + Credits.get(p) + " casino credits"), false);
                            return 1;
                        })
                        .then(Commands.literal("set").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", LongArgumentType.longArg(0)).executes(c -> {
                                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                            long amt = LongArgumentType.getLong(c, "amount");
                                            Credits.set(p, amt);
                                            c.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + " now has " + amt + " credits"), true);
                                            return 1;
                                        }))))
                        .then(Commands.literal("add").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", LongArgumentType.longArg()).executes(c -> {
                                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                            Credits.add(p, LongArgumentType.getLong(c, "amount"));
                                            c.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + " now has " + Credits.get(p) + " credits"), true);
                                            return 1;
                                        }))))
                        .then(Commands.argument("player", EntityArgument.player()).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(c -> {
                                    ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                    c.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + " has " + Credits.get(p) + " credits"), false);
                                    return 1;
                                })))
                .then(Commands.literal("build").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("design", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(Arrays.stream(CasinoDesign.values()).map(CasinoDesign::id), java.util.stream.Stream.of("strip")), b))
                                .executes(c -> build(c.getSource(), StringArgumentType.getString(c, "design")))))
                .then(Commands.literal("npc").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("look", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(NpcLook.values()).map(NpcLook::textureName), b))
                                .then(Commands.argument("pose", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(NpcPose.values()).map(p -> p.name().toLowerCase(Locale.ROOT)), b))
                                        .executes(c -> npc(c.getSource(), StringArgumentType.getString(c, "look"), StringArgumentType.getString(c, "pose"))))))
                .then(Commands.literal("handbook").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!com.casinocraft.perm.Managers.isManager(p)) {
                        c.getSource().sendFailure(Component.literal("Only the host, ops and casino managers get a handbook"));
                        return 0;
                    }
                    var book = new net.minecraft.world.item.ItemStack(com.casinocraft.registry.ModItems.HANDBOOK);
                    if (!p.getInventory().add(book)) p.drop(book, false);
                    return 1;
                }))
                .then(Commands.literal("tp").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("casino").executes(c -> tp(c.getSource(), "casino")))
                        .then(Commands.literal("strip").executes(c -> tp(c.getSource(), "strip"))))
                .then(Commands.literal("audit").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("designs").executes(c -> {
                            var l = com.casinocraft.world.Audit.designs();
                            l.forEach(x -> com.casinocraft.CasinoCraft.LOGGER.info("[audit] {}", x));
                            c.getSource().sendSuccess(() -> Component.literal(l.isEmpty() ? "All designs OK" : l.size() + " designs with problems (see log)"), false);
                            return 1;
                        }))
                        .then(Commands.literal("doors").executes(c -> {
                            var l = com.casinocraft.world.Audit.doors();
                            l.forEach(x -> com.casinocraft.CasinoCraft.LOGGER.info("[doors] {}", x));
                            c.getSource().sendSuccess(() -> Component.literal(l.size() + " doors listed in the log"), false);
                            return 1;
                        }))
                        .then(Commands.literal("crowd").executes(c -> {
                            var src = c.getSource();
                            int[] n = new int[5];
                            for (var e : src.getLevel().getEntities(com.casinocraft.registry.ModEntities.NPC,
                                    new net.minecraft.world.phys.AABB(src.getPosition(), src.getPosition()).inflate(160), x -> true)) {
                                n[0]++;
                                n[1 + e.brain().mode()]++;
                                if (e.brain().panicking()) n[4]++;
                            }
                            String m = n[0] + " NPCs within 160: " + n[1] + " still, " + n[2] + " walking, " + n[3] + " gambling, " + n[4] + " panicking";
                            com.casinocraft.CasinoCraft.LOGGER.info("[crowd] {}", m);
                            src.sendSuccess(() -> Component.literal(m), false);
                            return 1;
                        }))
                        .then(Commands.literal("mobs").executes(c -> {
                            var src = c.getSource();
                            int on = 0, off = 0;
                            for (var e : src.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                                    new net.minecraft.world.phys.AABB(src.getPosition(), src.getPosition()).inflate(160),
                                    x -> x instanceof net.minecraft.world.entity.monster.Enemy)) {
                                boolean lot = com.casinocraft.perm.Protection.mobFree(src.getLevel(), e.blockPosition());
                                if (lot) {
                                    on++;
                                    com.casinocraft.CasinoCraft.LOGGER.info("[mobs] {} on a casino lot at {}", e.getType().toShortString(), e.blockPosition().toShortString());
                                } else off++;
                            }
                            String m = on + " monsters on casino or strip lots within 160, " + off + " elsewhere";
                            com.casinocraft.CasinoCraft.LOGGER.info("[mobs] {}", m);
                            src.sendSuccess(() -> Component.literal(m), false);
                            return 1;
                        }))
                        .then(Commands.literal("here").executes(c -> {
                            var l = com.casinocraft.world.Audit.world(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
                            l.forEach(x -> com.casinocraft.CasinoCraft.LOGGER.info("[audit] {}", x));
                            c.getSource().sendSuccess(() -> Component.literal(l.get(0)), false);
                            return 1;
                        })))
                .then(Commands.literal("reload").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> {
                    CasinoConfig.load();
                    c.getSource().sendSuccess(() -> Component.literal("Vegas Nights config reloaded"), true);
                    return 1;
                })));
        // Short alias that matches the mod's public name.
        d.register(Commands.literal("vegas").redirect(root));
    }

    private static int build(CommandSourceStack src, String id) {
        ServerLevel level = src.getLevel();
        BlockPos at = BlockPos.containing(src.getPosition());
        float yaw = src.getRotation().y;
        java.util.concurrent.CompletableFuture<Void> job;
        try {
            job = com.casinocraft.world.Builds.build(level, id, at, yaw);
        } catch (RuntimeException e) {
            com.casinocraft.CasinoCraft.LOGGER.error("Building {} failed", id, e);
            src.sendFailure(Component.literal("Building " + id + " failed: " + e));
            return 0;
        }
        if (job == null) {
            src.sendFailure(Component.literal("Unknown building. Press Tab to see the list, or use strip for a whole Vegas strip."));
            return 0;
        }
        String label = com.casinocraft.world.Builds.label(id);
        if (!job.isDone()) src.sendSuccess(() -> Component.literal("Loading the area for " + label + "..."), false);
        job.whenComplete((ok, e) -> {
            if (e == null) src.sendSuccess(() -> Component.literal("Built " + label), true);
            else {
                com.casinocraft.CasinoCraft.LOGGER.error("Building {} failed", id, e);
                src.sendFailure(Component.literal("Building " + id + " failed: " + e.getMessage()));
            }
        });
        return 1;
    }

    private static int tp(CommandSourceStack src, String what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (!com.casinocraft.world.Builds.teleportToNearest(src.getPlayerOrException(), what)) {
            src.sendFailure(Component.literal("None found nearby"));
            return 0;
        }
        return 1;
    }

    private static int npc(CommandSourceStack src, String lookId, String poseId) {
        NpcLook look = null;
        for (NpcLook l : NpcLook.values()) if (l.textureName().equals(lookId)) look = l;
        NpcPose pose = null;
        for (NpcPose p : NpcPose.values()) if (p.name().equalsIgnoreCase(poseId)) pose = p;
        if (look == null || pose == null) {
            src.sendFailure(Component.literal("Unknown look or pose"));
            return 0;
        }
        CasinoNpc npc = ModEntities.NPC.create(src.getLevel(), EntitySpawnReason.COMMAND);
        if (npc == null) return 0;
        var pos = src.getPosition();
        float yaw = src.getEntity() != null ? src.getEntity().getYRot() + 180 : src.getRotation().y;
        npc.snapTo(pos.x, pos.y, pos.z, yaw, 0);
        npc.face(yaw);
        npc.setLook(look);
        npc.setNpcPose(pose);
        npc.markPlaced();
        src.getLevel().addFreshEntity(npc);
        return 1;
    }
}
