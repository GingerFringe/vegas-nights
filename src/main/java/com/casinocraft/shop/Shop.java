package com.casinocraft.shop;

import java.util.List;
import java.util.Locale;

/** Every kind of shopkeeper and what they sell (item id and amount per purchase). Prices live in the config. */
public enum Shop {
    BAR("Bartender", List.of(o("beer"), o("wine"), o("champagne"), o("whiskey"), o("vodka"), o("tequila"), o("rum"),
            o("martini"), o("margarita"), o("lucky_seven"), o("energy_drink"))),
    CLUB_BAR("Club Bartender", List.of(o("vodka"), o("tequila"), o("champagne"), o("lucky_seven"), o("margarita"), o("beer"),
            o("energy_drink"), o("vape"))),
    DISPENSARY("Budtender", List.of(o("weed", 4), o("joint"), o("blunt"),
            o("rolling_papers", 8), o("bong"), o("thc_vape_pen"), o("weed_gummies", 4), o("weed_brownie", 2), o("cannabis_seeds", 4), o("lighter"))),
    SMOKE_SHOP("Smoke Shop Clerk", List.of(o("vape"), o("cigar"), o("lighter"),
            o("rolling_papers", 8), o("beer", 6), o("whiskey"), o("vodka"), o("energy_drink"))),
    BLACK_MARKET("Black Market Dealer", List.of(o("combat_knife"), o("brass_knuckles"), o("baseball_bat"), o("pistol"), o("revolver"),
            o("smg"), o("shotgun"), o("assault_rifle"), o("sniper_rifle"), o("pistol_ammo", 16), o("rifle_ammo", 16),
            o("shotgun_shells", 8), o("kevlar_vest"), o("vault_keycard"), o("thermal_drill"))),
    FOOD("Chef", List.of(o("hot_dog"), o("pizza_slice"), o("burger"), o("shrimp_cocktail"), mc("cooked_beef", 4), mc("golden_carrot", 4), mc("cake"))),
    CONCIERGE("Concierge", List.of(o("champagne"), o("shrimp_cocktail"), o("burger"), mc("firework_rocket", 8), mc("cake"), o("lucky_dice"))),
    CHAPEL("Chapel Officiant", List.of(o("wedding_ring"), o("champagne"), mc("peony", 4), mc("cake"), mc("firework_rocket", 16))),
    GIFT_SHOP("Gift Shop Clerk", List.of(o("lucky_dice"), mc("firework_rocket", 8), o("energy_drink"), o("cigar"), o("wedding_ring"))),
    STEAKHOUSE("Steakhouse Waiter", List.of(mc("cooked_beef", 2), mc("baked_potato", 2), o("shrimp_cocktail"), o("wine"), o("champagne"),
            o("whiskey"), o("martini"))),
    PIZZERIA("Pizza Chef", List.of(o("pizza_slice"), o("pizza_slice", 4), o("beer"), o("wine"), o("energy_drink"))),
    SUSHI_BAR("Sushi Chef", List.of(o("sushi", 2), mc("cooked_salmon", 2), mc("cooked_cod", 2), o("champagne"), o("beer"))),
    TACO_TRUCK("Taco Vendor", List.of(o("taco"), o("taco", 4), o("tequila"), o("margarita"), o("beer"))),
    COFFEE_SHOP("Barista", List.of(o("coffee"), o("donut", 2), mc("cookie", 4), o("energy_drink"))),
    PAWN_SHOP("Pawnbroker", List.of(o("lucky_dice"), o("wedding_ring"), o("baseball_bat"), o("brass_knuckles"), o("combat_knife"),
            o("lighter"), mc("clock"), mc("compass"), mc("spyglass"), mc("name_tag"))),
    CAR_DEALER("Car Salesman", List.of(o("car_red"), o("car_blue"), o("car_black"), o("car_white"), o("car_yellow"), o("car_pink"))),
    HOSPITAL("Nurse", List.of(o("bandage", 4), o("first_aid_kit"), o("iv_drip"), o("painkillers"), o("antidote"), mc("golden_apple"))),
    PHARMACY("Pharmacist", List.of(o("painkillers", 2), o("adrenaline_shot"), o("antidote", 2), o("eye_drops"), o("burn_gel"), o("bandage", 8),
            mc("milk_bucket"))),
    CAFETERIA("Cafeteria Cook", List.of(o("chicken_soup"), o("jello_cup", 2), mc("baked_potato", 4), mc("golden_carrot", 4), mc("apple", 4),
            o("burger"), o("coffee"))),
    GAS_STATION("Gas Station Clerk", List.of(o("energy_drink"), o("coffee"), o("donut", 2), o("hot_dog"), o("beer", 6), mc("bread", 4),
            o("cigar"), o("vape"), o("lighter")));

    public record Offer(String item, int count) {}

    public final String title;
    public final List<Offer> offers;

    Shop(String title, List<Offer> offers) {
        this.title = title;
        this.offers = offers;
    }

    private static Offer o(String id) {
        return new Offer("casinocraft:" + id, 1);
    }

    private static Offer o(String id, int n) {
        return new Offer("casinocraft:" + id, n);
    }

    private static Offer mc(String id) {
        return new Offer("minecraft:" + id, 1);
    }

    private static Offer mc(String id, int n) {
        return new Offer("minecraft:" + id, n);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Shop byId(String id) {
        for (Shop s : values()) if (s.id().equals(id)) return s;
        return null;
    }
}
