package com.casinocraft.lottery;

import com.casinocraft.CasinoCraft;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Chips;
import com.casinocraft.game.GameError;
import com.casinocraft.game.GameHandler;
import com.casinocraft.game.ServerGames;
import com.casinocraft.math.ScratchOff;
import com.casinocraft.registry.ModItems;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Free scratch-off tickets: one every few Minecraft days, scratched for a small chance at a big chip prize. */
public final class ScratchTickets {
    private ScratchTickets() {}

    public static final String SCREEN = "scratch";

    /** The day time at which the player's next free ticket is due; -1 before their first. */
    public static final AttachmentType<Long> NEXT = AttachmentRegistry.create(CasinoCraft.id("next_ticket"),
            b -> b.persistent(Codec.LONG).initializer(() -> -1L).copyOnDeath());

    /** The last card each player scratched, for the screen. */
    private static final Map<UUID, ScratchOff.Card> LAST = new HashMap<>();

    public static void init() {
        ServerGames.register(SCREEN, new Handler());
        ServerTickEvents.END_SERVER_TICK.register(ScratchTickets::tick);
    }

    private static long interval() {
        return 24000L * Math.max(1, CasinoConfig.get().lottery.daysBetweenTickets);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 100 != 0 || !CasinoConfig.get().lottery.enabled) return;
        long now = server.overworld().getDayTime();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) continue;
            Long next = p.getAttached(NEXT);
            long due = next == null ? -1 : next;
            // Someone set the clock back: start counting again from now.
            if (due > now + interval()) due = now;
            if (due >= 0 && now < due) continue;
            p.setAttached(NEXT, now + interval());
            ItemStack t = new ItemStack(ModItems.SCRATCH_TICKET);
            if (!p.getInventory().add(t) && !t.isEmpty()) p.drop(t, false);
            p.sendSystemMessage(Component.literal("You got a free scratch-off ticket! ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Right-click it to scratch. Match three to win up to "
                            + String.format("%,d", top()) + " chips.").withStyle(ChatFormatting.YELLOW)));
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.4f);
        }
    }

    private static long top() {
        long[] prizes = CasinoConfig.get().lottery.odds.prizes;
        long m = 0;
        for (long v : prizes) m = Math.max(m, v);
        return m;
    }

    /** Scratches the ticket in hand: the prize is drawn and paid at once, the screen shows the card. */
    public static void scratch(ServerPlayer p, ItemStack ticket) {
        if (ticket.isEmpty()) return;
        ScratchOff.Card card = ScratchOff.draw(CasinoConfig.get().lottery.odds, ServerGames.RNG);
        ticket.shrink(1);
        LAST.put(p.getUUID(), card);
        if (card.prize() > 0) {
            Chips.give(p, card.prize());
            CasinoCraft.LOGGER.info("{} won {} chips on a scratch-off", p.getName().getString(), card.prize());
        }
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1.3f);
        ServerGames.openScreen(p, SCREEN, p.blockPosition(), null);
    }

    static final class Handler extends GameHandler {
        Handler() {
            super(null);
        }

        @Override
        public CompoundTag state(ServerPlayer p) {
            CompoundTag t = new CompoundTag();
            ScratchOff.Card c = LAST.get(p.getUUID());
            if (c == null) return t;
            t.put("panels", new IntArrayTag(c.panels()));
            t.putInt("winner", c.winner());
            t.putLong("prize", c.prize());
            long[] prizes = CasinoConfig.get().lottery.odds.prizes;
            t.putLongArray("prizes", prizes.clone());
            return t;
        }

        @Override
        public String action(ServerPlayer p, String action, CompoundTag args) {
            ScratchOff.Card c = LAST.get(p.getUUID());
            if (!"revealed".equals(action) || c == null) throw new GameError("No ticket to scratch");
            LAST.remove(p.getUUID());
            if (c.prize() <= 0) return "No match this time. Another ticket in a couple of days!";
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                    c.prize() >= 5000 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1f);
            if (c.prize() >= 25_000) {
                Component m = Component.literal(p.getName().getString() + " just won " + String.format("%,d", c.prize())
                        + " chips on a scratch-off!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
                p.level().getServer().getPlayerList().broadcastSystemMessage(m, false);
            }
            return "Winner! " + String.format("%,d", c.prize()) + " chips are in your inventory.";
        }
    }
}
