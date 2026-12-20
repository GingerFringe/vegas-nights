package com.casinocraft.boss;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Credits;
import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.registry.ModEntities;
import com.casinocraft.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/**
 * Starting the Jose fight: his doorman in the hotel penthouse takes the buy-in, Jose comes out,
 * and when the fight ends (he dies or everyone leaves) the doorman makes you wait before the next.
 */
public final class BossFight {
    private BossFight() {}

    /** Players who clicked once and are being asked to confirm, and when. */
    private static final Map<UUID, Long> confirming = new HashMap<>();

    public static void request(ServerPlayer p, CasinoNpc gate) {
        CasinoConfig.Boss cfg = CasinoConfig.get().boss;
        ServerLevel level = p.level();
        long now = level.getGameTime();
        if (!cfg.enabled) {
            say(p, "Mr. Jose isn't seeing anyone. (The boss fight is turned off in the settings.)");
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            say(p, "Mr. Jose doesn't do business on Peaceful. Come back on Easy or harder.");
            return;
        }
        Entity jose = gate.bossId == null ? null : level.getEntity(gate.bossId);
        if (jose != null && jose.isAlive()) {
            say(p, "He's busy with your friends. Go on in, if you dare.");
            return;
        }
        if (gate.bossCooldownUntil > now) {
            long secs = (gate.bossCooldownUntil - now) / 20;
            say(p, "Mr. Jose is resting. Come back in " + secs / 60 + "m " + String.format("%02d", secs % 60) + "s.");
            return;
        }
        long price = cfg.buyIn;
        Long asked = confirming.get(p.getUUID());
        if (asked == null || now - asked > 200) {
            confirming.put(p.getUUID(), now);
            say(p, "You want to see Mr. Jose? It'll cost you " + String.format("%,d", price) + " credits. Click me again to pay.");
            return;
        }
        confirming.remove(p.getUUID());
        if (!Credits.take(p, price)) {
            say(p, "You're short. " + String.format("%,d", price) + " credits, no less. Hit the cashier.");
            return;
        }
        start(level, p, gate);
    }

    private static void start(ServerLevel level, ServerPlayer payer, CasinoNpc gate) {
        Direction facing = Direction.fromYRot(gate.getYRot());
        int depth = depth(gate.role());
        BlockPos at = gate.blockPosition().relative(facing.getOpposite(), depth);
        JoseEntity jose = ModEntities.JOSE.create(level, EntitySpawnReason.EVENT);
        if (jose == null) return;
        jose.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, facing.toYRot(), 0);
        List<ServerPlayer> players = new ArrayList<>(level.getEntitiesOfClass(ServerPlayer.class, new AABB(at).inflate(32, 12, 32)));
        if (!players.contains(payer)) players.add(payer);
        jose.begin(gate.getUUID(), at, players);
        jose.setTarget(payer);
        level.addFreshEntity(jose);
        gate.bossId = jose.getUUID();
        say(payer, "Mr. Jose will see you now. Good luck.");
        level.playSound(null, at, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.2f, 1.2f);
        for (ServerPlayer p : players) {
            p.sendSystemMessage(Component.literal("<Jose> ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(payer.getName().getString() + " paid to see me? Bad investment.").withStyle(ChatFormatting.WHITE)));
        }
    }

    /** "boss_gate:12" means Jose comes out 12 blocks behind the doorman. */
    static int depth(String role) {
        int i = role.indexOf(':');
        if (i < 0) return 10;
        try {
            return Math.max(2, Math.min(30, Integer.parseInt(role.substring(i + 1))));
        } catch (NumberFormatException e) {
            return 10;
        }
    }

    /** Called when Jose dies or leaves: starts the doorman's cooldown. */
    static void ended(ServerLevel level, UUID gate, boolean won) {
        if (gate == null) return;
        Entity e = level.getEntity(gate);
        if (e instanceof CasinoNpc npc) {
            npc.bossId = null;
            npc.bossCooldownUntil = level.getGameTime() + CasinoConfig.get().boss.cooldownMinutes * 60L * 20L;
        }
    }

    private static void say(ServerPlayer p, String line) {
        p.sendSystemMessage(Component.literal("<Jose's Doorman> ").withStyle(ChatFormatting.DARK_RED)
                .append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
    }

    /** What Jose drops: his chip stash plus the rarest things in the game. */
    static List<ItemStack> rewards() {
        List<ItemStack> out = new ArrayList<>();
        out.addAll(com.casinocraft.economy.Chips.stacks(CasinoConfig.get().boss.rewardChips));
        out.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 4));
        out.add(new ItemStack(Items.NETHER_STAR));
        out.add(new ItemStack(Items.NETHERITE_INGOT, 2));
        out.add(new ItemStack(Items.TOTEM_OF_UNDYING));
        out.add(new ItemStack(Items.DIAMOND, 12));
        out.add(new ItemStack(Items.HEART_OF_THE_SEA));
        out.add(new ItemStack(Items.ECHO_SHARD, 4));
        out.add(new ItemStack(Items.ELYTRA));
        ItemStack pistol = new ItemStack(ModItems.PISTOL);
        pistol.set(DataComponents.CUSTOM_NAME, Component.literal("Jose's Golden Pistol").withStyle(ChatFormatting.GOLD));
        pistol.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        out.add(pistol);
        out.add(new ItemStack(ModItems.PISTOL_AMMO, 32));
        ItemStack beer = new ItemStack(ModItems.BEER);
        beer.set(DataComponents.CUSTOM_NAME, Component.literal("Jose's Last Beer").withStyle(ChatFormatting.GOLD));
        out.add(beer);
        return out;
    }
}
