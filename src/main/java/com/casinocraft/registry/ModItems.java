package com.casinocraft.registry;

import com.casinocraft.CasinoCraft;
import com.casinocraft.item.ChipItem;
import com.casinocraft.item.DrinkItem;
import com.casinocraft.item.EdibleItem;
import com.casinocraft.item.GunItem;
import com.casinocraft.item.HandbookItem;
import com.casinocraft.item.LuckyDiceItem;
import com.casinocraft.item.SmokeItem;
import com.casinocraft.item.SmokeItem.Kind;
import com.casinocraft.item.WeddingRingItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.core.component.DataComponents;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class ModItems {
    private ModItems() {}

    /** Every item in creative-tab order. */
    public static final List<Item> ALL = new ArrayList<>();
    public static final List<ChipItem> CHIPS = new ArrayList<>();
    /** Dollar bills and bundles, smallest first. */
    public static final List<com.casinocraft.item.MoneyItem> MONEY = new ArrayList<>();

    private static <T extends Item> T reg(String name, Function<Item.Properties, T> f, Item.Properties p) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CasinoCraft.id(name));
        T item = Registry.register(BuiltInRegistries.ITEM, key, f.apply(p.setId(key)));
        ALL.add(item);
        return item;
    }

    private static Item reg(String name, Item.Properties p) {
        return reg(name, Item::new, p);
    }

    /** Registered only in the full build; null in the clean build (see {@link com.casinocraft.Edition}). */
    private static <T extends Item> T full(String name, Function<Item.Properties, T> f, Item.Properties p) {
        return com.casinocraft.Edition.CLEAN ? null : reg(name, f, p);
    }

    private static Item full(String name, Item.Properties p) {
        return com.casinocraft.Edition.CLEAN ? null : reg(name, p);
    }

    // ---- Casino
    public static final HandbookItem HANDBOOK = reg("casino_handbook", HandbookItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final ChipItem CHIP_5 = chip(5), CHIP_10 = chip(10), CHIP_25 = chip(25), CHIP_50 = chip(50), CHIP_100 = chip(100),
            CHIP_1000 = chip(1000), CHIP_5000 = chip(5000), CHIP_25000 = chip(25000);
    public static final com.casinocraft.item.MoneyItem CASH_1 = cash(1), CASH_5 = cash(5), CASH_10 = cash(10), CASH_20 = cash(20),
            CASH_50 = cash(50), CASH_100 = cash(100), CASH_1000 = cash(1000), CASH_10000 = cash(10000);
    public static final Item LUCKY_DICE = reg("lucky_dice", LuckyDiceItem::new, new Item.Properties().stacksTo(1));
    public static final Item WEDDING_RING = reg("wedding_ring", WeddingRingItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    private static ChipItem chip(long value) {
        ChipItem c = reg("chip_" + value, p -> new ChipItem(p, value), new Item.Properties().stacksTo(64));
        CHIPS.add(c);
        return c;
    }

    private static com.casinocraft.item.MoneyItem cash(long value) {
        var m = reg("cash_" + value, p -> new com.casinocraft.item.MoneyItem(p, value),
                new Item.Properties().stacksTo(64).rarity(value >= 1000 ? Rarity.UNCOMMON : Rarity.COMMON));
        MONEY.add(m);
        return m;
    }

    // ---- Drinks
    private static Item.Properties drink(float seconds) {
        return new Item.Properties().stacksTo(16).usingConvertsTo(Items.GLASS_BOTTLE)
                .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().consumeSeconds(seconds).build());
    }

    public static final Item BEER = reg("beer", p -> new DrinkItem(p, 1), drink(1.6f));
    public static final Item WINE = reg("wine", p -> new DrinkItem(p, 1), drink(1.6f));
    public static final Item CHAMPAGNE = reg("champagne", p -> new DrinkItem(p, 2), drink(1.6f).rarity(Rarity.UNCOMMON));
    public static final Item WHISKEY = reg("whiskey", p -> new DrinkItem(p, 3), drink(0.8f));
    public static final Item VODKA = reg("vodka", p -> new DrinkItem(p, 3), drink(0.8f));
    public static final Item TEQUILA = reg("tequila", p -> new DrinkItem(p, 3), drink(0.8f));
    public static final Item RUM = reg("rum", p -> new DrinkItem(p, 3), drink(0.8f));
    public static final Item MARTINI = reg("martini", p -> new DrinkItem(p, 2), drink(1.2f));
    public static final Item MARGARITA = reg("margarita", p -> new DrinkItem(p, 2), drink(1.2f));
    public static final Item LUCKY_SEVEN = reg("lucky_seven", p -> new DrinkItem(p, 2), drink(1.2f).rarity(Rarity.UNCOMMON));
    public static final Item ENERGY_DRINK = reg("energy_drink", p -> new DrinkItem(p, -1), drink(1.2f));
    public static final Item COFFEE = reg("coffee", p -> new DrinkItem(p, -1), drink(1.2f));

    // ---- Food
    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build());
    }

    public static final Item HOT_DOG = reg("hot_dog", food(6, 0.6f));
    public static final Item PIZZA_SLICE = reg("pizza_slice", food(5, 0.6f));
    public static final Item BURGER = reg("burger", food(9, 0.8f));
    public static final Item SHRIMP_COCKTAIL = reg("shrimp_cocktail", food(6, 1.0f));
    public static final Item TACO = reg("taco", food(6, 0.7f));
    public static final Item SUSHI = reg("sushi", food(4, 0.9f));
    public static final Item DONUT = reg("donut", food(3, 0.4f));

    // ---- Dispensary
    public static final Item CANNABIS_SEEDS = full("cannabis_seeds", p -> new BlockItem(ModBlocks.CANNABIS_CROP, p), new Item.Properties().useItemDescriptionPrefix());
    public static final Item WEED = full("weed", new Item.Properties());
    public static final Item ROLLING_PAPERS = full("rolling_papers", new Item.Properties());
    public static final Item JOINT = full("joint", p -> new SmokeItem(p, Kind.JOINT), new Item.Properties().stacksTo(16));
    public static final Item BLUNT = full("blunt", p -> new SmokeItem(p, Kind.BLUNT), new Item.Properties().stacksTo(16));
    public static final Item BONG = full("bong", p -> new SmokeItem(p, Kind.BONG), new Item.Properties().durability(64));
    public static final Item THC_VAPE_PEN = full("thc_vape_pen", p -> new SmokeItem(p, Kind.THC_PEN), new Item.Properties().durability(100));
    public static final Item WEED_GUMMIES = full("weed_gummies", p -> new EdibleItem(p),
            new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2f).alwaysEdible().build()));
    public static final Item WEED_BROWNIE = full("weed_brownie", p -> new EdibleItem(p),
            new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.4f).alwaysEdible().build()));

    // ---- Smoke shop
    public static final Item VAPE = reg("vape", p -> new SmokeItem(p, Kind.VAPE), new Item.Properties().durability(200));
    public static final Item CIGAR = reg("cigar", p -> new SmokeItem(p, Kind.CIGAR), new Item.Properties().stacksTo(16));
    public static final Item LIGHTER = reg("lighter", FlintAndSteelItem::new, new Item.Properties().durability(64));

    // ---- Black market
    public static final Item COMBAT_KNIFE = reg("combat_knife", new Item.Properties().sword(ToolMaterial.IRON, 2.5f, -1.6f));
    public static final Item BRASS_KNUCKLES = reg("brass_knuckles", new Item.Properties().sword(ToolMaterial.IRON, 1.0f, -1.0f));
    public static final Item BASEBALL_BAT = reg("baseball_bat", new Item.Properties().sword(ToolMaterial.WOOD, 4.0f, -3.0f));

    public static final Item PISTOL_AMMO = reg("pistol_ammo", new Item.Properties());
    public static final Item RIFLE_AMMO = reg("rifle_ammo", new Item.Properties());
    public static final Item SHOTGUN_SHELLS = reg("shotgun_shells", new Item.Properties());

    private static GunItem gun(String name, GunItem.Stats s) {
        return reg(name, p -> new GunItem(p, s), new Item.Properties().stacksTo(1));
    }

    public static final GunItem PISTOL = gun("pistol", new GunItem.Stats(6, 1, 1.2f, 60, 5, 12, 30, false, () -> PISTOL_AMMO, () -> ModSounds.PISTOL, 0.2f));
    public static final GunItem REVOLVER = gun("revolver", new GunItem.Stats(11, 1, 0.8f, 70, 12, 6, 50, false, () -> PISTOL_AMMO, () -> ModSounds.REVOLVER, 0.4f));
    public static final GunItem SMG = gun("smg", new GunItem.Stats(4, 1, 3.5f, 45, 2, 30, 45, true, () -> PISTOL_AMMO, () -> ModSounds.SMG, 0.05f));
    public static final GunItem ASSAULT_RIFLE = gun("assault_rifle", new GunItem.Stats(6.5f, 1, 1.8f, 90, 3, 30, 55, true, () -> RIFLE_AMMO, () -> ModSounds.RIFLE, 0.1f));
    public static final GunItem SHOTGUN = gun("shotgun", new GunItem.Stats(3.5f, 8, 7f, 30, 18, 6, 70, false, () -> SHOTGUN_SHELLS, () -> ModSounds.SHOTGUN, 0.15f));
    public static final GunItem SNIPER_RIFLE = gun("sniper_rifle", new GunItem.Stats(26, 1, 0.1f, 200, 30, 5, 70, false, () -> RIFLE_AMMO, () -> ModSounds.SNIPER, 0.6f));

    public static final ResourceKey<EquipmentAsset> KEVLAR_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, CasinoCraft.id("kevlar"));
    public static final ArmorMaterial KEVLAR = new ArmorMaterial(25, Map.of(ArmorType.CHESTPLATE, 8), 5, SoundEvents.ARMOR_EQUIP_LEATHER, 2.0f, 0.0f,
            TagKey.create(Registries.ITEM, CasinoCraft.id("repairs_kevlar")), KEVLAR_ASSET);
    public static final Item KEVLAR_VEST = reg("kevlar_vest", new Item.Properties().humanoidArmor(KEVLAR, ArmorType.CHESTPLATE));

    // ---- Heist gear and the lottery
    public static final Item VAULT_KEYCARD = reg("vault_keycard", p -> new com.casinocraft.item.HeistItem(p,
            "Opens the First Casino Bank vault controls", "Used up when the heist starts", "Right-click the vault door at night"),
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item THERMAL_DRILL = reg("thermal_drill", p -> new com.casinocraft.item.HeistItem(p,
            "Burns through a vault door in 90 seconds", "Used up when the heist starts", "Keep it in your inventory with the keycard"),
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item SCRATCH_TICKET = reg("scratch_ticket", com.casinocraft.item.ScratchTicketItem::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    // ---- Hospital
    private static com.casinocraft.item.MedicalItem medical(String name, com.casinocraft.item.MedicalItem.Kind kind, float seconds,
            net.minecraft.world.item.ItemUseAnimation anim, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound, Rarity rarity) {
        var consumable = net.minecraft.world.item.component.Consumable.builder().consumeSeconds(seconds).animation(anim).sound(sound)
                .hasConsumeParticles(false).build();
        return reg(name, p -> new com.casinocraft.item.MedicalItem(p, kind),
                new Item.Properties().stacksTo(16).rarity(rarity).component(DataComponents.CONSUMABLE, consumable));
    }

    public static final Item BANDAGE = medical("bandage", com.casinocraft.item.MedicalItem.Kind.BANDAGE, 1.2f,
            net.minecraft.world.item.ItemUseAnimation.BRUSH, SoundEvents.ARMOR_EQUIP_LEATHER, Rarity.COMMON);
    public static final Item FIRST_AID_KIT = medical("first_aid_kit", com.casinocraft.item.MedicalItem.Kind.FIRST_AID_KIT, 1.6f,
            net.minecraft.world.item.ItemUseAnimation.BRUSH, SoundEvents.ARMOR_EQUIP_LEATHER, Rarity.UNCOMMON);
    public static final Item IV_DRIP = medical("iv_drip", com.casinocraft.item.MedicalItem.Kind.IV_DRIP, 2.0f,
            net.minecraft.world.item.ItemUseAnimation.DRINK, SoundEvents.GENERIC_DRINK, Rarity.RARE);
    public static final Item PAINKILLERS = medical("painkillers", com.casinocraft.item.MedicalItem.Kind.PAINKILLERS, 0.8f,
            net.minecraft.world.item.ItemUseAnimation.EAT, SoundEvents.GENERIC_EAT, Rarity.COMMON);
    public static final Item ADRENALINE_SHOT = medical("adrenaline_shot", com.casinocraft.item.MedicalItem.Kind.ADRENALINE_SHOT, 0.8f,
            net.minecraft.world.item.ItemUseAnimation.BOW, net.minecraft.core.Holder.direct(SoundEvents.BOTTLE_EMPTY), Rarity.UNCOMMON);
    public static final Item ANTIDOTE = medical("antidote", com.casinocraft.item.MedicalItem.Kind.ANTIDOTE, 1.2f,
            net.minecraft.world.item.ItemUseAnimation.DRINK, SoundEvents.GENERIC_DRINK, Rarity.COMMON);
    public static final Item EYE_DROPS = medical("eye_drops", com.casinocraft.item.MedicalItem.Kind.EYE_DROPS, 0.8f,
            net.minecraft.world.item.ItemUseAnimation.DRINK, net.minecraft.core.Holder.direct(SoundEvents.BOTTLE_EMPTY), Rarity.COMMON);
    public static final Item BURN_GEL = medical("burn_gel", com.casinocraft.item.MedicalItem.Kind.BURN_GEL, 1.0f,
            net.minecraft.world.item.ItemUseAnimation.BRUSH, SoundEvents.HONEY_DRINK, Rarity.COMMON);
    public static final Item JELLO_CUP = reg("jello_cup", new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.5f)
            .alwaysEdible().build()));
    public static final Item CHICKEN_SOUP = reg("chicken_soup", new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(8)
            .saturationModifier(0.9f).build()));

    // ---- Cars
    public static final java.util.Map<com.casinocraft.entity.CarColor, com.casinocraft.item.CarItem> CARS = cars();

    private static java.util.Map<com.casinocraft.entity.CarColor, com.casinocraft.item.CarItem> cars() {
        var m = new java.util.EnumMap<com.casinocraft.entity.CarColor, com.casinocraft.item.CarItem>(com.casinocraft.entity.CarColor.class);
        for (var c : com.casinocraft.entity.CarColor.values())
            if (c != com.casinocraft.entity.CarColor.POLICE) m.put(c, reg("car_" + c.id(), p -> new com.casinocraft.item.CarItem(p, c), new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
        return m;
    }

    public static void init() {
        ALL.addAll(ModBlocks.DECOR_ITEMS);
    }

}
