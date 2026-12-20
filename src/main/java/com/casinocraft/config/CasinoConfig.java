package com.casinocraft.config;

import com.casinocraft.CasinoCraft;
import com.casinocraft.math.OddsConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The mod's config file, config/casinocraft.json: currency item values and every game rule.
 * Server-side; clients receive a copy only to edit it in the settings screen.
 */
public final class CasinoConfig {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** The config format; older files are upgraded when loaded. */
    public int configVersion;
    public static final int VERSION = 5;

    /** World-wide options: protection, items, generation. */
    public General general = new General();
    /** What managers (the world host, ops, and players they appoint) and other players may do. */
    public Permissions permissions = new Permissions();
    /** Credits each item is worth at the cashier, in the order the cashier lists them. */
    public Map<String, Long> currency = defaultCurrency();
    /** Shop prices in dollars (cash); an item missing here is not sold. */
    public Map<String, Long> prices = defaultPrices();
    /** Jose, the mob boss in the hotel-casino penthouse. */
    public Boss boss = new Boss();
    /** Robbing the strip bank's vault. */
    public Heist heist = new Heist();
    /** The loan shark in the pawn shop and the black market alley. */
    public Loans loans = new Loans();
    /** The free scratch-off ticket every player gets now and then. */
    public Lottery lottery = new Lottery();
    /** How tough Jose, guards, enforcers and the police are, and when the police come. */
    public Combat combat = new Combat();
    /** The decorative crowd: how many, how many walk about, panic. */
    public Crowd crowd = new Crowd();
    /** Rules and payouts for every game. */
    public OddsConfig odds = new OddsConfig();

    public static final class General {
        /** Credits every player gets the first time they join. */
        public long startingCredits = 0;
        /** Players who are not managers cannot break or place blocks inside generated casinos and strips. */
        public boolean protectCasinos = true;
        /** Hostile mobs never spawn inside casinos and strip buildings. */
        public boolean noHostileSpawns = true;
        /** Give the Casino Manager's Handbook to the world host (and ops) the first time they join. */
        public boolean giveHandbookToHost = true;
        /** Shopkeeper NPCs sell items. */
        public boolean shopsEnabled = true;
        /** The black market dealer sells weapons and ammo. */
        public boolean blackMarketEnabled = true;
        /** Drinks and smokables give their effects (drunk, high, buzzed). */
        public boolean intoxicationEffects = true;
        /** Multiplies how long drunk and high effects last. */
        public double intoxicationDuration = 1.0;
        /** Guns can fire. */
        public boolean gunsEnabled = true;
        /** Multiplies all gun damage. */
        public double gunDamage = 1.0;
        /** Bullets can hurt other players (needs PvP on as well). */
        public boolean gunsHurtPlayers = true;
        /** Multiplies every shop price. */
        public double shopPriceMultiplier = 1.0;
        /** Casinos generate in new chunks. */
        public boolean generateCasinos = true;
        /** Vegas strips generate in new chunks. */
        public boolean generateStrips = true;
        /** New worlds start with a Vegas strip 50-100 blocks from spawn. */
        public boolean stripAtSpawn = true;
        /** Shopkeepers show their job above their head. */
        public boolean shopkeeperNameTags = true;
    }

    public static final class Heist {
        /** The bank vault can be robbed. */
        public boolean enabled = true;
        /** Seconds the thermal drill needs to get through the vault door. */
        public int drillSeconds = 90;
        /** Minutes before the same bank can be robbed again. */
        public int cooldownMinutes = 40;
        /** Dollars in the vault. */
        public long cashReward = 75000;
        /** Only at night (the bank is closed). */
        public boolean nightOnly = true;
        /** Seconds between waves of guards. */
        public int waveSeconds = 12;
    }

    public static final class Loans {
        /** The loan shark lends credits. */
        public boolean enabled = true;
        /** The loans he offers, in credits. */
        public long[] amounts = {5000, 25000, 100000};
        /** His cut, added up front: 20 means you owe 120 for every 100 borrowed. */
        public int interestPercent = 20;
        /** Minecraft days (20 minutes each) to pay it back. */
        public int dueDays = 3;
        /** Added for every day the loan is late, as a percent of what was borrowed. */
        public int lateFeePercentPerDay = 10;
        /** His enforcers come after players who are late. */
        public boolean enforcers = true;
    }

    public static final class Lottery {
        /** Players get free scratch-off tickets. */
        public boolean enabled = true;
        /** Minecraft days (20 minutes each) between tickets. */
        public int daysBetweenTickets = 2;
        /** Prizes and their chances. */
        public com.casinocraft.math.ScratchOff.Rules odds = new com.casinocraft.math.ScratchOff.Rules();
    }

    public static final class Combat {
        /** Health of Jose, his crew, bank guards, enforcers and police (x). */
        public double enemyHealth = 1.0;
        /** Damage they deal (x). */
        public double enemyDamage = 1.0;
        /** Police answer bank robberies. */
        public boolean policeAtHeists = true;
        /** Police answer gunfire near people on the strip. */
        public boolean policeAtShootings = true;
        /** Most police on the scene at once, per player they're after. */
        public int maxPolicePerPlayer = 4;
        /** Seconds between police cars. */
        public int policeEverySeconds = 25;
    }

    public static final class Crowd {
        /** Share of the decorative crowd kept (0 to 1). Lower is fewer NPCs and less lag; applies as areas load. */
        public double density = 0.42;
        /** Share of standing guests who walk around their store, the sidewalk or the park. */
        public double walkers = 0.6;
        /** Share of seated guests kept who just sit there (at bars, restaurants and the slots). */
        public double seated = 0.35;
        /** Share of casino guests who go from game to game. */
        public double gamblers = 0.6;
        /** People panic at gunfire and during bank robberies. */
        public boolean panic = true;
    }

    public static final class Boss {
        /** Jose's doorman lets players start the fight. */
        public boolean enabled = true;
        /** Credits it costs to start the fight. */
        public long buyIn = 100000;
        /** Minutes after a fight ends before the next can start. */
        public int cooldownMinutes = 25;
        /** Chips Jose drops when he's beaten (plus rare loot). */
        public long rewardChips = 300000;
    }

    public static final class Permissions {
        /** Managers can open the settings screen. If false only the host and ops can. */
        public boolean managersCanChangeSettings = true;
        /** Managers can give, take and set credits from the handbook. */
        public boolean managersCanEditCredits = true;
        /** Managers can build casinos, strips and shopkeepers from the handbook. */
        public boolean managersCanBuild = true;
        /** Managers can teleport to the nearest casino or strip from the handbook. */
        public boolean managersCanTeleport = true;
        /** Managers can break and place blocks in protected casinos. */
        public boolean managersBypassProtection = true;
        /** Every player can use the cashier. */
        public boolean playersCanUseCashier = true;
        /** Every player can play the games. */
        public boolean playersCanGamble = true;
        /** Every player can buy from shops. */
        public boolean playersCanShop = true;
        /** Every player can buy from the black market. */
        public boolean playersCanBuyWeapons = true;
    }

    public static Map<String, Long> defaultPrices() {
        Map<String, Long> m = new LinkedHashMap<>();
        String c = "casinocraft:";
        // drinks
        m.put(c + "beer", 5L);
        m.put(c + "wine", 10L);
        m.put(c + "champagne", 25L);
        m.put(c + "whiskey", 10L);
        m.put(c + "vodka", 10L);
        m.put(c + "tequila", 10L);
        m.put(c + "rum", 10L);
        m.put(c + "martini", 10L);
        m.put(c + "margarita", 10L);
        m.put(c + "lucky_seven", 25L);
        m.put(c + "energy_drink", 5L);
        // food
        m.put(c + "hot_dog", 5L);
        m.put(c + "pizza_slice", 5L);
        m.put(c + "burger", 10L);
        m.put(c + "shrimp_cocktail", 25L);
        m.put(c + "taco", 5L);
        m.put(c + "sushi", 10L);
        m.put(c + "donut", 5L);
        m.put(c + "coffee", 5L);
        // dispensary (full build only)
        if (!com.casinocraft.Edition.CLEAN) {
        m.put(c + "cannabis_seeds", 25L);
        m.put(c + "weed", 10L);
        m.put(c + "rolling_papers", 5L);
        m.put(c + "joint", 10L);
        m.put(c + "blunt", 25L);
        m.put(c + "bong", 100L);
        m.put(c + "thc_vape_pen", 50L);
        m.put(c + "weed_gummies", 25L);
        m.put(c + "weed_brownie", 25L);
        }
        // smoke shop
        m.put(c + "vape", 25L);
        m.put(c + "cigar", 25L);
        m.put(c + "lighter", 5L);
        // black market
        m.put(c + "combat_knife", 100L);
        m.put(c + "brass_knuckles", 50L);
        m.put(c + "baseball_bat", 50L);
        m.put(c + "pistol", 750L);
        m.put(c + "revolver", 1125L);
        m.put(c + "smg", 1500L);
        m.put(c + "shotgun", 1500L);
        for (String color : new String[]{"red", "blue", "black", "white", "yellow"}) m.put(c + "car_" + color, 4000L);
        m.put(c + "car_pink", 5000L);
        m.put(c + "assault_rifle", 3750L);
        m.put(c + "sniper_rifle", 7500L);
        m.put(c + "pistol_ammo", 50L);
        m.put(c + "rifle_ammo", 100L);
        m.put(c + "shotgun_shells", 50L);
        m.put(c + "kevlar_vest", 1000L);
        m.put(c + "vault_keycard", 15000L);
        // hospital
        m.put(c + "bandage", 25L);
        m.put(c + "first_aid_kit", 250L);
        m.put(c + "iv_drip", 2500L);
        m.put(c + "painkillers", 150L);
        m.put(c + "adrenaline_shot", 400L);
        m.put(c + "antidote", 75L);
        m.put(c + "eye_drops", 50L);
        m.put(c + "burn_gel", 100L);
        m.put(c + "jello_cup", 5L);
        m.put(c + "chicken_soup", 10L);
        m.put("minecraft:golden_apple", 500L);
        m.put("minecraft:milk_bucket", 10L);
        m.put("minecraft:apple", 5L);
        m.put(c + "thermal_drill", 25000L);
        // gifts, hotel and chapel
        m.put(c + "lucky_dice", 10L);
        m.put(c + "wedding_ring", 500L);
        m.put("minecraft:firework_rocket", 5L);
        m.put("minecraft:cake", 25L);
        m.put("minecraft:peony", 5L);
        m.put("minecraft:cooked_beef", 10L);
        m.put("minecraft:golden_carrot", 25L);
        m.put("minecraft:baked_potato", 5L);
        m.put("minecraft:cooked_salmon", 10L);
        m.put("minecraft:cooked_cod", 5L);
        m.put("minecraft:cookie", 5L);
        m.put("minecraft:bread", 5L);
        m.put("minecraft:clock", 50L);
        m.put("minecraft:compass", 50L);
        m.put("minecraft:spyglass", 100L);
        m.put("minecraft:name_tag", 100L);
        return m;
    }

    private static CasinoConfig current = new CasinoConfig();

    public static CasinoConfig get() {
        return current;
    }

    public static Map<String, Long> defaultCurrency() {
        // Values respect crafting: a block is worth exactly nine of its items, a netherite ingot
        // is four scrap plus four gold, and ancient debris is worth the scrap it smelts into,
        // so nobody can profit by crafting between deposits and withdrawals.
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("minecraft:iron_ingot", 10L);
        m.put("minecraft:iron_block", 90L);
        m.put("minecraft:gold_ingot", 25L);
        m.put("minecraft:gold_block", 225L);
        m.put("minecraft:emerald", 50L);
        m.put("minecraft:emerald_block", 450L);
        m.put("minecraft:diamond", 200L);
        m.put("minecraft:diamond_block", 1800L);
        m.put("minecraft:ancient_debris", 800L);
        m.put("minecraft:netherite_scrap", 800L);
        m.put("minecraft:netherite_ingot", 3300L);
        m.put("minecraft:netherite_block", 29700L);
        m.put("minecraft:echo_shard", 300L);
        m.put("minecraft:heart_of_the_sea", 2500L);
        m.put("minecraft:totem_of_undying", 1500L);
        m.put("minecraft:heavy_core", 4000L);
        m.put("minecraft:enchanted_golden_apple", 5000L);
        m.put("minecraft:nether_star", 10000L);
        return m;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("casinocraft.json");
    }

    public static void load() {
        Path p = path();
        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
                CasinoConfig c = GSON.fromJson(r, CasinoConfig.class);
                if (c != null) {
                    current = ConfigValidator.sanitize(c);
                    save(); // writes back any newly added defaults
                    return;
                }
            } catch (IOException | JsonParseException e) {
                CasinoCraft.LOGGER.error("Could not read {}; using defaults", p, e);
                current = fresh();
                return; // keep the broken file for the admin to fix
            }
        }
        current = fresh();
        save();
    }

    /** A brand-new config with every default. */
    public static CasinoConfig fresh() {
        CasinoConfig c = new CasinoConfig();
        c.configVersion = VERSION;
        return c;
    }

    public static void save() {
        try {
            Files.createDirectories(path().getParent());
            try (Writer w = Files.newBufferedWriter(path())) {
                GSON.toJson(current, w);
            }
        } catch (IOException e) {
            CasinoCraft.LOGGER.error("Could not save CasinoCraft config", e);
        }
    }

    public static String toJson() {
        return GSON.toJson(current);
    }

    /** Parses, validates and applies a config sent from the settings screen. Throws on bad input. */
    public static void apply(String json) {
        CasinoConfig c = GSON.fromJson(json, CasinoConfig.class);
        if (c == null) throw new JsonParseException("empty config");
        c.configVersion = VERSION; // the screen edits the current settings: nothing to migrate
        current = ConfigValidator.sanitize(c);
        save();
    }

    public static void resetToDefaults() {
        current = fresh();
        save();
    }
}
