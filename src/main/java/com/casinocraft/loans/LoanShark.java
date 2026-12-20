package com.casinocraft.loans;

import com.casinocraft.CasinoCraft;
import com.casinocraft.boss.GoonEntity;
import com.casinocraft.config.CasinoConfig;
import com.casinocraft.economy.Cash;
import com.casinocraft.economy.Credits;
import com.casinocraft.game.GameError;
import com.casinocraft.game.GameHandler;
import com.casinocraft.game.ServerGames;
import com.casinocraft.registry.ModEntities;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.UUID;

/**
 * The loan shark lends credits at a steep rate. Pay on time and all is well; pay late and a fee
 * is added every day, and once a day his enforcers come to find you. If they put you down, they
 * take what they can from your casino balance.
 */
public final class LoanShark {
    private LoanShark() {}

    public static final String SCREEN = "loan_shark";

    /** A player's loan. Times are overworld day times. */
    public record Loan(long owed, long borrowed, long due, int feeDays, long nextVisit) {
        public static final Codec<Loan> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("owed").forGetter(Loan::owed),
                Codec.LONG.fieldOf("borrowed").forGetter(Loan::borrowed),
                Codec.LONG.fieldOf("due").forGetter(Loan::due),
                Codec.INT.fieldOf("feeDays").forGetter(Loan::feeDays),
                Codec.LONG.fieldOf("nextVisit").forGetter(Loan::nextVisit)).apply(i, Loan::new));

        Loan owing(long v) {
            return new Loan(v, borrowed, due, feeDays, nextVisit);
        }
    }

    public static final AttachmentType<Loan> LOAN = AttachmentRegistry.create(CasinoCraft.id("loan"),
            b -> b.persistent(Loan.CODEC).copyOnDeath());

    public static void init() {
        ServerGames.register(SCREEN, new Handler());
        ServerTickEvents.END_SERVER_TICK.register(LoanShark::tick);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p && source.getEntity() instanceof GoonEntity g
                    && g.isEnforcer() && p.getUUID().equals(g.quarry())) collect(p);
        });
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getDayTime();
    }

    public static Loan loan(ServerPlayer p) {
        Loan l = p.getAttached(LOAN);
        return l == null || l.owed() <= 0 ? null : l;
    }

    /** True while this player owes and is late, so enforcers keep after them. */
    public static boolean wanted(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p == null || !CasinoConfig.get().loans.enforcers) return false;
        Loan l = loan(p);
        return l != null && now(server) > l.due();
    }

    private static void say(ServerPlayer p, String line) {
        p.sendSystemMessage(Component.literal("<Loan Shark> ").withStyle(ChatFormatting.DARK_PURPLE)
                .append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
    }

    private static String money(long v) {
        return String.format("%,d", v);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 100 != 37) return;
        var cfg = CasinoConfig.get().loans;
        long now = now(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Loan l = loan(p);
            if (l == null) continue;
            if (l.due() > now + 24000L * 200) {
                // The clock was set back a long way: restart the term from now.
                l = new Loan(l.owed(), l.borrowed(), now + 24000L * cfg.dueDays, 0, now + 24000L * cfg.dueDays);
                p.setAttached(LOAN, l);
            }
            if (now <= l.due()) continue;
            int late = (int) Math.min(1000, (now - l.due()) / 24000);
            if (late > l.feeDays()) {
                long fee = l.borrowed() * cfg.lateFeePercentPerDay / 100 * (late - l.feeDays());
                l = new Loan(l.owed() + fee, l.borrowed(), l.due(), late, l.nextVisit());
                p.setAttached(LOAN, l);
                if (fee > 0) say(p, "Another day late. That's " + money(fee) + " more. You owe me " + money(l.owed()) + ".");
            }
            if (cfg.enforcers && now >= l.nextVisit() && !p.isCreative() && !p.isSpectator()
                    && p.level().getDifficulty() != Difficulty.PEACEFUL) {
                if (sendEnforcers(p)) {
                    p.setAttached(LOAN, new Loan(l.owed(), l.borrowed(), l.due(), l.feeDays(), now + 24000));
                    say(p, "You're late on the " + money(l.owed()) + " you owe me. My boys are coming to collect.");
                }
            }
        }
    }

    /** Two enforcers turn up a short walk away. */
    static boolean sendEnforcers(ServerPlayer p) {
        ServerLevel level = p.level();
        int sent = 0;
        for (int tries = 0; tries < 20 && sent < 2; tries++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 10 + p.getRandom().nextInt(6);
            int x = (int) Math.floor(p.getX() + Math.cos(a) * r), z = (int) Math.floor(p.getZ() + Math.sin(a) * r);
            if (!level.isLoaded(new BlockPos(x, 0, z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - p.getY()) > 12) y = (int) Math.floor(p.getY());
            BlockPos at = new BlockPos(x, y, z);
            if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()
                    || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) continue;
            GoonEntity g = ModEntities.GOON.create(level, EntitySpawnReason.EVENT);
            if (g == null) continue;
            g.snapTo(x + 0.5, y, z + 0.5, p.getRandom().nextFloat() * 360, 0);
            g.armEnforcer(p.getRandom(), p.getUUID());
            g.setTarget(p);
            level.addFreshEntity(g);
            sent++;
        }
        if (sent > 0) level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PILLAGER_AMBIENT, SoundSource.HOSTILE, 1f, 0.8f);
        return sent > 0;
    }

    /** The enforcers got their man: they take what they can from the casino balance. */
    private static void collect(ServerPlayer p) {
        Loan l = loan(p);
        if (l == null) return;
        long take = Math.min(Credits.get(p), l.owed());
        if (take > 0) Credits.add(p, -take);
        settle(p, l, take);
        say(p, take > 0 ? "My boys took " + money(take) + " off you." + (loan(p) == null ? " We're square." : " You still owe " + money(l.owed() - take) + ".")
                : "Nothing in your account? You still owe me " + money(l.owed()) + ".");
    }

    private static void settle(ServerPlayer p, Loan l, long paid) {
        long left = l.owed() - paid;
        if (left <= 0) p.removeAttached(LOAN);
        else p.setAttached(LOAN, l.owing(left));
    }

    static final class Handler extends GameHandler {
        Handler() {
            super(null);
        }

        @Override
        public CompoundTag state(ServerPlayer p) {
            var cfg = CasinoConfig.get().loans;
            CompoundTag t = new CompoundTag();
            t.putBoolean("enabled", cfg.enabled);
            t.putLongArray("amounts", cfg.amounts.clone());
            t.putInt("interest", cfg.interestPercent);
            t.putInt("dueDays", cfg.dueDays);
            t.putInt("lateFee", cfg.lateFeePercentPerDay);
            t.putLong("cash", Cash.value(p));
            Loan l = loan(p);
            if (l != null) {
                t.putLong("owed", l.owed());
                t.putLong("borrowed", l.borrowed());
                t.putLong("dueIn", l.due() - now(p.level().getServer()));
            }
            return t;
        }

        @Override
        public String action(ServerPlayer p, String action, CompoundTag args) {
            var cfg = CasinoConfig.get().loans;
            Loan l = loan(p);
            switch (action) {
                case "borrow" -> {
                    if (!cfg.enabled) throw new GameError("The loan shark isn't lending right now");
                    if (l != null) throw new GameError("Pay back what you owe first");
                    int i = args.getIntOr("i", -1);
                    if (i < 0 || i >= cfg.amounts.length) throw new GameError("Pick an amount");
                    long amount = cfg.amounts[i];
                    long owed = amount + amount * cfg.interestPercent / 100;
                    long due = now(p.level().getServer()) + 24000L * cfg.dueDays;
                    p.setAttached(LOAN, new Loan(owed, amount, due, 0, due));
                    Credits.add(p, amount);
                    CasinoCraft.LOGGER.info("{} borrowed {} from the loan shark", p.getName().getString(), amount);
                    return "Here's " + money(amount) + " credits. You owe me " + money(owed) + " in " + cfg.dueDays + " days.";
                }
                case "repay_credits", "repay_cash" -> {
                    if (l == null) throw new GameError("You don't owe anything");
                    boolean cash = action.equals("repay_cash");
                    long want = Math.min(l.owed(), Math.max(1, args.getLongOr("amount", l.owed())));
                    long pay = Math.min(want, cash ? Cash.value(p) : Credits.get(p));
                    if (pay <= 0) throw new GameError(cash ? "You have no cash on you" : "You have no credits");
                    if (cash ? !Cash.pay(p, pay) : !Credits.take(p, pay)) throw new GameError("Payment failed");
                    settle(p, l, pay);
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8f, 0.7f);
                    if (loan(p) == null) {
                        for (GoonEntity g : p.level().getEntitiesOfClass(GoonEntity.class, p.getBoundingBox().inflate(96),
                                g -> p.getUUID().equals(g.quarry()))) g.discard();
                        return "Paid in full. Pleasure doing business.";
                    }
                    return "Paid " + money(pay) + ". You still owe " + money(l.owed() - pay) + ".";
                }
                case "load" -> {
                    return null;
                }
                default -> throw new GameError("Unknown action");
            }
        }
    }

    /** Opens the loan shark's screen when someone talks to him. */
    public static void talk(ServerPlayer p, BlockPos at) {
        Loan l = loan(p);
        String msg = l == null ? null : now(p.level().getServer()) > l.due() ? "You're late. Pay up." : null;
        ServerGames.openScreen(p, SCREEN, at, msg);
    }
}
