package com.casinocraft.entity;

import com.casinocraft.economy.Cash;
import com.casinocraft.item.MoneyItem;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

/** What talkable NPCs say, and tipping beggars and street performers with cash. */
public final class NpcTalk {
    private NpcTalk() {}

    /** Dancers in the lounge and the club: cheeky, harmless banter. */
    private static final String[] DANCER = {
            "Well hello, high roller. Is that a stack of chips in your pocket, or are you just happy to see me?",
            "Careful, sugar. Lady Luck gets jealous.",
            "You've got lucky eyes. I bet you hear that a lot. You don't? Huh.",
            "Compliments are free. Tips are... strongly encouraged.",
            "I'd tell you my real name, but then I'd have to charge you double.",
            "Rule number one: no touching. Rule number two: tip like it's your last night in Vegas.",
            "Did you just wink at me, or is that the tequila?",
            "Ooh, is that diamond armor? You really know how to dress for a girl.",
            "Keep looking at me like that and I'll start charging by the minute.",
            "My eyes are up here, cowboy.",
            "You're cute. Broke, but cute.",
            "The last guy who stared that long walked straight into the fountain.",
            "Honey, you're the best thing I've seen all night. Don't tell the bouncer.",
            "You dance like a Creeper: lots of hissing, then everyone leaves.",
            "Buy me a drink? Something pink. With an umbrella. And a sparkler.",
            "If you win big tonight, remember who was your lucky charm.",
            "Shh, don't tell anyone, but I've seen Jose dance. It's a war crime.",
            "Is it hot in here, or did somebody light another blunt?"};
    private static final String[] DANCER_NAMES = {"Candy", "Roxy", "Destiny", "Star", "Cherry", "Diamond", "Bambi", "Jade", "Raven", "Coco"};

    /** Who answers a click: the NPC's talk role, or "dancer" for the dancers, who have none. */
    static String talkRole(CasinoNpc npc) {
        String role = npc.role();
        if (!role.isEmpty()) return role;
        NpcLook l = npc.look();
        if (l == NpcLook.LOUNGE_DANCER_RED || l == NpcLook.LOUNGE_DANCER_BLACK || l == NpcLook.LOUNGE_DANCER_SILVER || l == NpcLook.GO_GO_DANCER)
            return "dancer";
        return "";
    }

    private static final Map<String, String[]> LINES = Map.ofEntries(
            Map.entry("dancer", DANCER),
            Map.entry("tourist", new String[]{
                    "First time in Vegas! Which way to the buffet?",
                    "I put a quarter in a slot machine and it ate my whole paycheck.",
                    "Have you seen the fountain show? I could watch it all night.",
                    "My wife's at the roulette table. I'm hiding from her credit card.",
                    "They say what happens here stays here. My phone disagrees.",
                    "The horses at the saloon? I lost on a pony called Tumbleweed. Twice."}),
            Map.entry("gambler", new String[]{
                    "Never split tens. Never.",
                    "The house always wins... but not tonight, baby!",
                    "I've got a system for craps. It's called hope.",
                    "High limit room? You need deep pockets just to get past the rope.",
                    "Always bet the pass line and take the odds. Trust me.",
                    "Heard there's a guy named Jose in a penthouse. Big boss. Bigger temper."}),
            Map.entry("local", new String[]{
                    "Watch your wallet on the side street after dark.",
                    "Best tacos in town are at the truck out back.",
                    "The bank will swap credits for cash, same as any cashier.",
                    "Don't go up to the penthouse unless you can handle yourself.",
                    "Black market's down the alley. You didn't hear it from me.",
                    "Pawn shop pays nothing and charges everything. Classic."}),
            Map.entry("security", new String[]{
                    "Keep it moving, folks.",
                    "No photos at the tables, please.",
                    "Cash out at the cage. Have a good night.",
                    "I've got my eye on you."}),
            Map.entry("beggar", new String[]{
                    "Spare some change? Anything helps.",
                    "Lost it all on red. Was so sure it was red.",
                    "Hold a bill and give me a hand? Bless you.",
                    "I used to be a high roller, you know."}),
            Map.entry("performer", new String[]{
                    "Tips appreciated! Hold a bill and click to tip.",
                    "Thank you, thank you! I'm here all week.",
                    "Request a song? I only know one.",
                    "Every dollar keeps the show going!"}),
            Map.entry("staff", new String[]{
                    "Fresh towels are on the way.",
                    "Checkout is at noon, but nobody here checks out before three.",
                    "The penthouse? Private party. Very private.",
                    "Need anything, just ask at the front desk."}),
            Map.entry("patient", new String[]{
                    "Don't ask. It involved a mechanical bull and a bachelor party.",
                    "Doc says I'm fine. My wallet's in critical condition though.",
                    "Never shoot the slot machine. Trust me.",
                    "The jello here is better than the buffet."}),
            Map.entry("henchman", new String[]{
                    "Boss doesn't like visitors.",
                    "You lost, pal?",
                    "Keep walking."}));

    private static final Map<UUID, Long> lastTalk = new HashMap<>();

    public static void interact(ServerPlayer p, CasinoNpc npc, InteractionHand hand) {
        String role = talkRole(npc);
        long now = p.level().getGameTime();
        Long last = lastTalk.get(p.getUUID());
        if (last != null && now - last < 10) return; // one line per click
        lastTalk.put(p.getUUID(), now);
        if (role.equals("high_limit_host")) {
            long need = com.casinocraft.config.CasinoConfig.get().odds.highLimitEntry;
            long have = com.casinocraft.game.HighLimit.funds(p);
            say(p, npc, have >= need
                    ? "Welcome back. Click the velvet rope and I'll let you through. Bets run up to "
                        + String.format("%,d", com.casinocraft.config.CasinoConfig.get().odds.highLimitMaxBet) + " a hand."
                    : "The high-limit room is for players holding " + String.format("%,d", need)
                        + " credits or more, chips included. You have " + String.format("%,d", have) + ".");
            return;
        }
        if (role.equals("loan_shark")) {
            com.casinocraft.loans.LoanShark.talk(p, npc.blockPosition());
            return;
        }
        if (role.equals("doctor")) {
            treat(p, npc);
            return;
        }
        if (role.startsWith("boss_gate")) {
            com.casinocraft.boss.BossFight.request(p, npc);
            return;
        }
        ItemStack held = p.getItemInHand(hand);
        if ((role.equals("beggar") || role.equals("performer") || role.equals("dancer")) && held.getItem() instanceof MoneyItem m) {
            held.shrink(1);
            String who = role.equals("beggar") ? "Thank you, friend! Lady Luck smiles on the generous."
                    : role.equals("dancer") ? new String[]{"Aww, big spender! You just became my favorite.", "Now THAT'S how you say hello. Mwah!",
                    "For that, I'll pretend your jokes are funny all night."}[npc.getRandom().nextInt(3)]
                    : "You're a star! This one's for you!";
            if (role.equals("dancer"))
                ((net.minecraft.server.level.ServerLevel) p.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                        npc.getX(), npc.getY() + 2.1, npc.getZ(), 3, 0.3, 0.2, 0.3, 0);
            say(p, npc, who);
            p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * (60 + (int) Math.min(m.value, 600)), 0));
            p.level().playSound(null, npc.getX(), npc.getY(), npc.getZ(),
                    role.equals("beggar") ? SoundEvents.VILLAGER_YES : SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 1f, 1.2f);
            if (!role.equals("dancer")) npc.setNpcPose(NpcPose.CHEER); // dancers keep dancing
            return;
        }
        String[] lines = LINES.getOrDefault(role, LINES.get("tourist"));
        say(p, npc, lines[npc.getRandom().nextInt(lines.length)]);
        if (role.equals("performer")) {
            p.level().playSound(null, npc.getX(), npc.getY(), npc.getZ(), SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.NEUTRAL, 1f,
                    0.8f + npc.getRandom().nextFloat() * 0.6f);
        }
    }

    /** The ER doctor patches you up on the spot, for the price of a first aid kit. */
    private static void treat(ServerPlayer p, CasinoNpc npc) {
        long price = com.casinocraft.config.CasinoConfig.get().prices.getOrDefault("casinocraft:first_aid_kit", 250L);
        boolean hurt = p.getHealth() < p.getMaxHealth() || p.getActiveEffects().stream()
                .anyMatch(e -> e.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL);
        if (!hurt) {
            say(p, npc, "You look healthy to me. Come back when you've been shot. Full treatment is $" + String.format("%,d", price) + ".");
            return;
        }
        if (!com.casinocraft.economy.Cash.pay(p, price)) {
            say(p, npc, "Treatment is $" + String.format("%,d", price) + " in cash. Insurance doesn't cover gunshot wounds.");
            return;
        }
        java.util.List<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> bad = new java.util.ArrayList<>();
        for (var e : p.getActiveEffects())
            if (e.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) bad.add(e.getEffect());
        bad.forEach(p::removeEffect);
        p.clearFire();
        p.setHealth(p.getMaxHealth());
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6f, 1.6f);
        ((net.minecraft.server.level.ServerLevel) p.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                p.getX(), p.getY() + 1.2, p.getZ(), 6, 0.4, 0.4, 0.4, 0);
        say(p, npc, "All patched up. That'll be $" + String.format("%,d", price) + ". Try not to come back tonight.");
    }

    static void say(ServerPlayer p, CasinoNpc npc, String line) {
        String role = talkRole(npc).startsWith("boss_gate") ? "boss_gate" : talkRole(npc);
        String name = switch (role) {
            case "dancer" -> DANCER_NAMES[Math.floorMod(npc.getUUID().hashCode(), DANCER_NAMES.length)];
            case "boss_gate" -> "Jose's Doorman";
            case "beggar" -> "Busted Gambler";
            case "performer" -> "Street Performer";
            case "security" -> "Security";
            case "gambler" -> "Gambler";
            case "local" -> "Local";
            case "high_limit_host" -> "High Limit Host";
            case "staff" -> "Hotel Staff";
            case "henchman" -> "Henchman";
            case "loan_shark" -> "Loan Shark";
            case "doctor" -> "ER Doctor";
            case "patient" -> "Patient";
            default -> "Tourist";
        };
        p.sendSystemMessage(Component.literal("<" + name + "> ").withStyle(ChatFormatting.GOLD).append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
    }

    /** For other features: pay cash, or say why not. */
    static boolean payCash(ServerPlayer p, long amount) {
        return Cash.pay(p, amount);
    }
}
