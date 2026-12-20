package com.casinocraft.world.design;

import com.casinocraft.world.Builder;

import java.util.Locale;

/** Every building CasinoCraft can place. Sizes are in blocks; y = 0 is the ground floor; the entrance faces local -z. */
public enum CasinoDesign {
    // Casinos (also generate on their own)
    GRAND(72, 24, 70, "Grand Casino"),
    DESERT_NEON(60, 22, 58, "Desert Neon Casino"),
    SALOON(58, 18, 48, "Frontier Saloon"),
    // Vegas strip buildings
    HOTEL(34, 47, 34, "Hotel Tower"),
    NIGHTCLUB(30, 15, 30, "Nightclub"),
    LOUNGE(28, 16, 28, "Velvet Lounge"),
    BAR(22, 11, 22, "Lucky Pour Bar"),
    DISPENSARY(20, 11, 20, "Green Leaf Dispensary"),
    SMOKE_SHOP(16, 10, 16, "Smoke & Liquor Shop"),
    CHAPEL(18, 25, 22, "Wedding Chapel"),
    DINER(20, 10, 20, "Diner"),
    ALLEY(10, 10, 24, "Black Market Alley"),
    BILLBOARD(14, 20, 6, "Billboard"),
    PLANTER(3, 6, 14, "Planter"),
    ROAD(206, 14, 30, "Strip Road"),
    // Side street (added later; keep new designs at the end so saved structures keep their ids)
    SIDE_STREET(172, 14, 124, "Side Street"),
    BANK(26, 14, 24, "First Casino Bank"),
    PAWN_SHOP(20, 10, 16, "Pawn Shop"),
    GAS_STATION(26, 14, 24, "Gas Station"),
    PIZZERIA(20, 10, 20, "Pizzeria"),
    COFFEE_SHOP(16, 10, 14, "Coffee Shop"),
    STEAKHOUSE(28, 14, 24, "Steakhouse"),
    SUSHI_BAR(20, 12, 20, "Sushi Bar"),
    TACO_TRUCK(16, 12, 12, "Taco Truck"),
    CAR_DEALER(32, 12, 24, "Car Dealership"),
    PARKING_LOT(24, 6, 20, "Parking Lot"),
    // 2.2 casinos
    HOTEL_CASINO(72, 46, 70, "Oasis Hotel & Casino"),
    RUNDOWN(52, 25, 46, "Lucky 7 Casino"),
    HOSPITAL(44, 16, 24, "Strip General Hospital"),
    /** The spawn strip's west extension of the boulevard. */
    ROAD_WEST(140, 14, 30, "Strip Road");

    public final int width, height, depth;
    public final String label;

    CasinoDesign(int width, int height, int depth, String label) {
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.label = label;
    }

    /** Blocks below the floor that the design fills as a foundation. */
    public static final int FOUNDATION = 4;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static CasinoDesign byId(String id) {
        for (CasinoDesign d : values()) if (d.id().equals(id)) return d;
        return null;
    }

    public boolean isCasino() {
        return this == GRAND || this == DESERT_NEON || this == SALOON || this == HOTEL_CASINO || this == RUNDOWN;
    }

    public void build(Builder b) {
        switch (this) {
            case GRAND -> GrandCasino.build(b, this);
            case DESERT_NEON -> DesertNeonCasino.build(b, this);
            case SALOON -> SaloonCasino.build(b, this);
            case HOTEL -> StripBuildings.hotel(b, this);
            case NIGHTCLUB -> StripBuildings.nightclub(b, this);
            case LOUNGE -> StripBuildings.lounge(b, this);
            case BAR -> StripBuildings.bar(b, this);
            case DISPENSARY -> {
                // The clean build has no dispensary; the lot gets a second pizzeria.
                if (com.casinocraft.Edition.CLEAN) SideStreet.pizzeria(b, PIZZERIA);
                else StripBuildings.dispensary(b, this);
            }
            case SMOKE_SHOP -> StripBuildings.smokeShop(b, this);
            case CHAPEL -> StripBuildings.chapel(b, this);
            case DINER -> StripBuildings.diner(b, this);
            case ALLEY -> StripBuildings.alley(b, this);
            case BILLBOARD -> StripBuildings.billboard(b, this);
            case PLANTER -> StripBuildings.planter(b, this);
            case ROAD, ROAD_WEST -> StripBuildings.road(b, this);
            case SIDE_STREET -> SideStreet.street(b, this);
            case BANK -> SideStreet.bank(b, this);
            case PAWN_SHOP -> SideStreet.pawnShop(b, this);
            case GAS_STATION -> SideStreet.gasStation(b, this);
            case PIZZERIA -> SideStreet.pizzeria(b, this);
            case COFFEE_SHOP -> SideStreet.coffeeShop(b, this);
            case STEAKHOUSE -> SideStreet.steakhouse(b, this);
            case SUSHI_BAR -> SideStreet.sushiBar(b, this);
            case TACO_TRUCK -> SideStreet.tacoTruck(b, this);
            case CAR_DEALER -> SideStreet.carDealer(b, this);
            case PARKING_LOT -> SideStreet.parkingLot(b, this);
            case HOTEL_CASINO -> HotelCasino.build(b, this);
            case RUNDOWN -> RundownCasino.build(b, this);
            case HOSPITAL -> Hospital.build(b, this);
        }
        b.finish();
    }
}
