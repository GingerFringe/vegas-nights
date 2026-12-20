package com.casinocraft.client.screen;

import com.casinocraft.game.ServerGames;
import com.casinocraft.net.CasinoPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The Casino Handbook: a guide to the mod for everyone, plus the manager's tools (credits,
 * managers, building, teleporting) and the settings button for whoever may use them.
 */
public class HandbookScreen extends CasinoScreen {
    private static final int INK = 0xFF3B2A1A, INK_SOFT = 0xFF6B5638, INK_TITLE = 0xFF7A1F1F;
    private static final int NAV_X = 10, NAV_W = 82, TEXT_X = 102, TEXT_W = 206, TEXT_Y = 26;

    private record Page(String title, String body) {}

    private static final List<Page> GUIDE = List.of(
            new Page("Welcome", "Vegas Nights fills your world with casinos and whole Vegas strips.\n\n"
                    + "Five casinos generate on flat, dry land: the Grand, Desert Neon, the Frontier Saloon, the Oasis "
                    + "Hotel & Casino and the run-down Lucky 7. Strips are rarer: whole streets of "
                    + "casinos, hotels, clubs, bars, shops and restaurants.\n\n"
                    + "Right-click a table or machine to play and press Esc to leave. Your credits are always "
                    + "saved. Everything here is fictional: credits, chips and cash have no real-world value."),
            new Page("Credits & Chips", "Credits are your casino balance on this world.\n\n"
                    + "At a cashier cage, cash in iron, gold, emeralds, diamonds, ancient debris, netherite, nether stars, "
                    + "echo shards or hearts of the sea, and cash out to any of them.\n\n"
                    + "The Chips tab swaps credits for real chips (5 up to 25,000). Chips can be traded or dropped.\n\n"
                    + "The Cash tab turns credits into dollar bills, $1 each, and back. Shops, bars and dealers only take cash; "
                    + "credits only work inside the casino.\n\n"
                    + "Gold-looking decor is Gilded Block: the cashier won't take it."),
            new Page("Table Games", "Blackjack: beat the dealer without going over 21. Blackjack pays 3 to 2.\n\n"
                    + "Roulette: bet numbers, splits, corners, columns, dozens, red or black.\n\n"
                    + "Baccarat: back the Player, the Banker or a Tie.\n\n"
                    + "Three Card Poker: Ante and Play against the dealer, with Pair Plus.\n\n"
                    + "Craps and Crapless Craps: pass and don't pass, come, odds, place, field, hardways and one-roll bets.\n\n"
                    + "Tables are shared: friends at the same table play the same round. Hover the green line at the top to see them."),
            new Page("Slots & Keno", "Slots: pick a bet and spin. Line up symbols on the pay line; the pay table is on the machine.\n\n"
                    + "Video Poker: Jacks or Better. Hold the cards you want and draw once.\n\n"
                    + "Big Six: bet on the symbol the wheel stops on. Rarer symbols pay more.\n\n"
                    + "Keno: mark up to 10 numbers and see how many of the 20 drawn you catch.\n\n"
                    + "Race book: up to seven runners with real odds. Bet win, place, show or an exacta, then watch the race. "
                    + "Horses run only at the Frontier Saloon, race cars only at the Grand."),
            new Page("Casinos", "Grand: every game, plus the race cars and a high-limit room.\n"
                    + "Oasis Hotel & Casino: every game but the race books, a high-limit room, suites, an elevator and a rooftop pool.\n"
                    + "Desert Neon: the classics, a nightclub and a pool deck.\n"
                    + "Frontier Saloon: the horses, blackjack, roulette, craps, keno and video poker.\n"
                    + "Lucky 7: slots, blackjack, roulette and both crapses, and a corner store.\n\n"
                    + "High-limit rooms: click the velvet rope. You need 150,000 credits (chips count) to go in; "
                    + "bets there run 1,000 to 250,000 a hand. Casino games can't be broken."),
            new Page("Jose", "Jose runs things from the penthouse of every hotel. Take the elevator (right-click the "
                    + "floor plate, sneak to go down) to the top and talk to his doorman twice to pay 100,000 credits.\n\n"
                    + "He shoots, calls his goons (led by his right-hand man, C-Hua), and twice drinks his beer to heal when he's hurt; after that he "
                    + "pulls a knife. Bring friends and armor, and use the pillars for cover.\n\n"
                    + "Win: 300,000 in chips, enchanted golden apples, a nether star, netherite, an elytra and more. "
                    + "He's back 25 minutes after the fight ends. Not on Peaceful."),
            new Page("Heist & Loans", "Bank heist: at night, bring a Vault Keycard, a Thermal Drill (both from the black "
                    + "market) and a gun to the First Casino Bank. Use the staff door behind the counter and right-click the "
                    + "vault door. Hold the vault while the drill works and guards pour in, then grab the loot and beat the "
                    + "Head of Security.\n\n"
                    + "Loan shark (pawn shop, back alley): borrow at 20%, repay within 3 days or his enforcers come.\n\n"
                    + "Scratch-offs: a free ticket every 2 days, up to 100,000 chips."),
            new Page("Police & ER", "Fire a gun near people and they scatter: guests run, staff hit the floor. "
                    + "Keep shooting (or shoot a person) and the police come: squad cars pull up, two officers at a time, "
                    + "with pistols and Kevlar vests. Lose them for a minute and they give up. A bank heist brings them "
                    + "for the whole job and the getaway.\n\n"
                    + "Strip General Hospital, on the back street: the nurse sells bandages, first aid kits (full heal), "
                    + "IV drips (+10 hearts for 10 minutes), painkillers (regeneration, resistance), antidotes and golden apples; "
                    + "the pharmacist sells "
                    + "adrenaline (speed, strength, haste), eye drops (night vision) and burn gel (fire resistance); the "
                    + "cafeteria sells soup and jello. The ER doctor patches you up on the spot."),
            new Page("The Strip", "The boulevard: the Grand Casino, a hotel tower with a rooftop pool, a nightclub "
                    + "and a wedding chapel on one side; a second casino, the Lucky Pour bar, " + (com.casinocraft.Edition.CLEAN ? "a pizzeria" : "a dispensary") + ", a smoke "
                    + "shop, the back alley and the Velvet Lounge on the other.\n\n"
                    + "A side street turns off by the billboards: a diner, a pawn shop, the bank (with cashier "
                    + "windows), a cafe, a pizzeria, a taco truck, a steakhouse, a sushi bar, a car dealer, a gas station and a hospital, around a little park.\n\n"
                    + "Every new world starts with a strip by spawn. Others are rare: usually 1,000 to 2,500 blocks apart."),
            new Page("Shops", "Shopkeepers wear a gold name tag. Right-click one to buy; they take cash from your inventory.\n\n"
                    + "Bars: beer, wine, champagne, liquor and cocktails. " + (com.casinocraft.Edition.CLEAN ? "" : "Budtenders: weed, joints, blunts, bongs, "
                    + "THC pens, edibles and seeds. ") + "Smoke shop: vapes, cigars, lighters.\n"
                    + "Restaurants sell steak, pizza, sushi, tacos, coffee and donuts; the gas station sells snacks; "
                    + "the pawn shop sells odds and ends.\n\n"
                    + (com.casinocraft.Edition.CLEAN ? "" : "Club dancers chat and take tips in cash. ") + "Someone at the back of the alley sells things the others won't."),
            new Page("Drinks & Smoke", "Every drink or hit adds a level, up to five. Drunk: tipsy, buzzed, drunk, "
                    + "hammered, blackout. The view sways, you hiccup and stumble; shots count double. "
                    + "An energy drink sobers you up.\n\n"
                    + (com.casinocraft.Edition.CLEAN ? "Vapes and cigars give a quick buzz.\n\nHold right-click to smoke. Milk clears it all."
                    : "High: relaxed, high, baked, stoned, couch-locked. Colors shift and you slow down, "
                    + "but you heal and see in the dark. Vapes and cigars give a quick buzz.\n\n"
                    + "Hold right-click to smoke. Bongs burn weed from your inventory. Grow cannabis seeds on farmland. Milk clears it all.")),
            new Page("Cars", "The salesman at the car dealer sells cars in six colors. Use one on the ground to park it.\n\n"
                    + "Right-click a car to get in. It seats two; the first one in drives. W and S drive and brake "
                    + "(and reverse), A and D steer, Space honks and sneak gets you out.\n\n"
                    + "Sneak and right-click your car to put it back in your pocket. Only you or the host can."),
            new Page("Weapons", "The black market sells knives, brass knuckles, bats, pistols, revolvers, SMGs, "
                    + "shotguns, assault rifles, sniper rifles, ammo and kevlar vests.\n\n"
                    + "Hold right-click to fire; automatics keep firing while held. Guns reload from ammo in your "
                    + "inventory; sneak and right-click to reload early.\n\n"
                    + "Guns only hurt players when PvP is on. Hosts can turn guns off in Settings.\n\n"
                    + "Street performers and down-on-their-luck gamblers take tips: hold a bill and right-click them. "
                    + "Many people on the strip will chat if you click them."));

    private static final String[] BUILDS_ALL = {"grand", "desert_neon", "saloon", "hotel_casino", "rundown", "hotel", "nightclub", "lounge", "bar",
            "dispensary", "smoke_shop", "chapel", "diner", "alley", "billboard", "bank", "pawn_shop", "gas_station", "pizzeria",
            "coffee_shop", "steakhouse", "sushi_bar", "taco_truck", "car_dealer", "parking_lot", "strip"};
    private static final String[] BUILD_LABELS_ALL = {"Grand", "Desert Neon", "Saloon", "Oasis", "Lucky 7", "Hotel", "Nightclub", "Lounge", "Bar",
            "Dispensary", "Smoke Shop", "Chapel", "Diner", "Alley", "Billboard", "Bank", "Pawn Shop", "Gas Station", "Pizzeria",
            "Coffee Shop", "Steakhouse", "Sushi Bar", "Taco Truck", "Car Dealer", "Parking Lot", "Whole Strip"};
    private static final String[] SHOPS_ALL = {"bar", "club_bar", "dispensary", "smoke_shop", "black_market", "food", "concierge", "chapel", "gift_shop",
            "steakhouse", "pizzeria", "sushi_bar", "taco_truck", "coffee_shop", "pawn_shop", "gas_station"};
    private static final String[] SHOP_LABELS_ALL = {"Bartender", "Club Bartender", "Budtender", "Smoke Shop", "Black Market",
            "Chef", "Concierge", "Officiant", "Gift Shop", "Steakhouse", "Pizza Chef", "Sushi Chef", "Taco Vendor", "Barista",
            "Pawnbroker", "Gas Station"};
    // The clean build has no dispensary to build or open.
    private static final String[] BUILDS = drop(BUILDS_ALL, BUILDS_ALL, "dispensary");
    private static final String[] BUILD_LABELS = drop(BUILDS_ALL, BUILD_LABELS_ALL, "dispensary");
    private static final String[] SHOPS = drop(SHOPS_ALL, SHOPS_ALL, "dispensary");
    private static final String[] SHOP_LABELS = drop(SHOPS_ALL, SHOP_LABELS_ALL, "dispensary");

    private static String[] drop(String[] ids, String[] values, String id) {
        if (!com.casinocraft.Edition.CLEAN) return values;
        java.util.List<String> out = new java.util.ArrayList<>();
        for (int i = 0; i < ids.length; i++) if (!ids[i].equals(id)) out.add(values[i]);
        return out.toArray(new String[0]);
    }

    private int page;
    private int shopIndex;
    private String pendingBuild;
    private String amountText = "100";
    private int playerScroll;

    public HandbookScreen(BlockPos pos) {
        super("handbook", pos, Component.literal("Casino Handbook"));
    }

    private boolean manager() {
        return data.getBooleanOr("manager", false);
    }

    private int pageCount() {
        return GUIDE.size() + (manager() ? 3 : 0);
    }

    @Override
    protected void onState(boolean first) {
        if (page >= pageCount()) page = 0;
    }

    @Override
    protected void addWidgets() {
        // 13 guide pages plus 3 manager pages have to fit above the Settings button
        int y = top + 22;
        for (int i = 0; i < pageCount(); i++) {
            int idx = i;
            String label = i < GUIDE.size() ? GUIDE.get(i).title() : switch (i - GUIDE.size()) {
                case 0 -> "Players";
                case 1 -> "Build";
                default -> "Tools";
            };
            var b = button(label, left + NAV_X, y, NAV_W, () -> {
                page = idx;
                pendingBuild = null;
                rebuildWidgets();
            });
            b.setHeight(9);
            b.active = i != page;
            y += 10;
        }
        if (data.getBooleanOr("canSettings", false)) {
            button("Settings", left + NAV_X, top + 186, NAV_W, () ->
                    ClientPlayNetworking.send(new CasinoPayloads.Action(ServerGames.SETTINGS, pos, "load", new CompoundTag())))
                    .setHeight(14);
        }
        if (page < GUIDE.size()) return;
        switch (page - GUIDE.size()) {
            case 0 -> playersWidgets();
            case 1 -> buildWidgets();
            default -> toolWidgets();
        }
    }

    // ---------------------------------------------------------------- manager pages

    private void playersWidgets() {
        boolean canCredits = data.getBooleanOr("canCredits", false), owner = data.getBooleanOr("owner", false);
        if (canCredits) {
            EditBox box = new EditBox(font, left + TEXT_X + 50, top + 24, 70, 14, Component.literal("Amount"));
            box.setMaxLength(12);
            box.setValue(amountText);
            box.setFilter(s -> s.matches("\\d{0,12}"));
            box.setResponder(s -> amountText = s);
            addRenderableWidget(box);
        }
        ListTag players = data.getListOrEmpty("players");
        int rows = 7;
        playerScroll = Math.max(0, Math.min(playerScroll, players.size() - rows));
        for (int r = 0; r < rows && r + playerScroll < players.size(); r++) {
            CompoundTag c = players.getCompoundOrEmpty(r + playerScroll);
            String uuid = c.getStringOr("uuid", "");
            int y = top + 56 + r * 19;
            if (canCredits) {
                button("+", left + 214, y, 16, () -> credits(uuid, "add", 1));
                button("-", left + 232, y, 16, () -> credits(uuid, "add", -1));
                button("=", left + 250, y, 16, () -> credits(uuid, "set", 1));
            }
            if (owner && !c.getBooleanOr("owner", false)) {
                boolean m = c.getBooleanOr("manager", false);
                button(m ? "Fire" : "Hire", left + 270, y, 38, () -> {
                    CompoundTag t = new CompoundTag();
                    t.putString("uuid", uuid);
                    t.putBoolean("on", !m);
                    send("manager", t);
                });
            }
        }
        if (players.size() > rows) {
            button("▲", left + TEXT_X, top + 190, 20, () -> { playerScroll--; rebuildWidgets(); }).active = playerScroll > 0;
            button("▼", left + TEXT_X + 22, top + 190, 20, () -> { playerScroll++; rebuildWidgets(); }).active = playerScroll + rows < players.size();
        }
    }

    private void credits(String uuid, String op, int sign) {
        long amount;
        try {
            amount = Long.parseLong(amountText.isEmpty() ? "0" : amountText);
        } catch (NumberFormatException e) {
            return;
        }
        CompoundTag t = new CompoundTag();
        t.putString("uuid", uuid);
        t.putString("op", op);
        t.putLong("amount", amount * sign);
        send("credits", t);
    }

    private void buildWidgets() {
        if (!data.getBooleanOr("canBuild", false)) return;
        if (pendingBuild != null) {
            button("Build it", left + TEXT_X + 20, top + 120, 80, () -> {
                CompoundTag t = new CompoundTag();
                t.putString("what", pendingBuild);
                pendingBuild = null;
                send("build", t);
                onClose();
            });
            button("Cancel", left + TEXT_X + 108, top + 120, 80, () -> {
                pendingBuild = null;
                rebuildWidgets();
            });
            return;
        }
        for (int i = 0; i < BUILDS.length; i++) {
            int col = i % 3, row = i / 3;
            String id = BUILDS[i];
            button(BUILD_LABELS[i], left + TEXT_X + col * 70, top + 49 + row * 17, 66, () -> {
                pendingBuild = id;
                rebuildWidgets();
            }).setHeight(15);
        }
    }

    private void toolWidgets() {
        int x = left + TEXT_X, y = top + 52;
        if (data.getBooleanOr("canTeleport", false)) {
            button("Nearest casino", x, y, 100, () -> tp("casino"));
            button("Nearest strip", x + 104, y, 100, () -> tp("strip"));
        }
        if (data.getBooleanOr("canBuild", false)) {
            button("◀", x, y + 44, 16, () -> { shopIndex = Math.floorMod(shopIndex - 1, SHOPS.length); rebuildWidgets(); });
            button(SHOP_LABELS[shopIndex], x + 18, y + 44, 100, () -> {
                CompoundTag t = new CompoundTag();
                t.putString("shop", SHOPS[shopIndex]);
                send("npc", t);
            });
            button("▶", x + 120, y + 44, 16, () -> { shopIndex = Math.floorMod(shopIndex + 1, SHOPS.length); rebuildWidgets(); });
            button("Unprotect building here", x, y + 88, 160, () -> send("unprotect"));
        }
        button("New handbook", x, y + 120, 100, () -> send("book"));
    }

    private void tp(String what) {
        CompoundTag t = new CompoundTag();
        t.putString("what", what);
        send("tp", t);
        onClose();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (page == GUIDE.size() && dy != 0) {
            playerScroll += dy > 0 ? -1 : 1;
            rebuildWidgets();
        }
        return true;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        int x = left + TEXT_X;
        if (page < GUIDE.size()) {
            Page p = GUIDE.get(page);
            g.drawString(font, p.title(), x, top + TEXT_Y, INK_TITLE, false);
            int y = top + TEXT_Y + 14;
            for (String para : p.body().split("\n", -1)) {
                if (para.isEmpty()) {
                    y += 5;
                    continue;
                }
                for (FormattedCharSequence line : font.split(Component.literal(para), TEXT_W)) {
                    g.drawString(font, line, x, y, INK, false);
                    y += 10;
                }
            }
            String foot = (page + 1) + " / " + GUIDE.size();
            g.drawString(font, foot, left + W - 12 - font.width(foot), top + 196, INK_SOFT, false);
            return;
        }
        switch (page - GUIDE.size()) {
            case 0 -> renderPlayers(g, x);
            case 1 -> renderBuild(g, x);
            default -> renderTools(g, x);
        }
    }

    private void renderPlayers(GuiGraphics g, int x) {
        g.drawString(font, "Players", x, top + TEXT_Y, INK_TITLE, false);
        if (data.getBooleanOr("canCredits", false)) {
            g.drawString(font, "Amount", x, top + 27, INK, false);
            g.drawString(font, "+ give  - take  = set", x + 124, top + 27, INK_SOFT, false);
        } else {
            g.drawString(font, "Credit editing is off for managers.", x, top + 40, INK_SOFT, false);
        }
        ListTag players = data.getListOrEmpty("players");
        for (int r = 0; r < 7 && r + playerScroll < players.size(); r++) {
            CompoundTag c = players.getCompoundOrEmpty(r + playerScroll);
            int y = top + 56 + r * 19;
            g.fill(x - 2, y - 1, left + W - 10, y + 17, r % 2 == 0 ? 0x18000000 : 0x0C000000);
            String tag = c.getBooleanOr("owner", false) ? " (host)" : c.getBooleanOr("manager", false) ? " (mgr)" : "";
            drawFit(g, c.getStringOr("name", "?") + tag, x, y + 1, 108, INK, false);
            g.drawString(font, fmt(c.getLongOr("credits", 0)) + " cr", x, y + 9, INK_SOFT, false);
        }
    }

    private void renderBuild(GuiGraphics g, int x) {
        g.drawString(font, "Build", x, top + TEXT_Y, INK_TITLE, false);
        if (!data.getBooleanOr("canBuild", false)) {
            g.drawString(font, "Building is off for managers.", x, top + 44, INK_SOFT, false);
            return;
        }
        if (pendingBuild != null) {
            int i = java.util.Arrays.asList(BUILDS).indexOf(pendingBuild);
            String name = "grand".equals(pendingBuild) ? "Grand Casino" : i >= 0 ? BUILD_LABELS[i] : pendingBuild;
            List<String> lines = new ArrayList<>(List.of("Build the " + name + " right in front of you?", "",
                    "It replaces everything in its way. Face the open", "space you want it in; the entrance faces you."));
            if ("strip".equals(pendingBuild)) lines.addAll(List.of("The strip is about 216 x 248 blocks, with a side", "street; the main road starts here."));
            int y = top + 50;
            for (String l : lines) {
                g.drawString(font, l, x, y, INK, false);
                y += 11;
            }
            return;
        }
        g.drawString(font, "Places a building where you are looking.", x, top + 36, INK_SOFT, false);
    }

    private void renderTools(GuiGraphics g, int x) {
        g.drawString(font, "Tools", x, top + TEXT_Y, INK_TITLE, false);
        if (data.getBooleanOr("canTeleport", false)) g.drawString(font, "Teleport to the nearest:", x, top + 42, INK_SOFT, false);
        if (data.getBooleanOr("canBuild", false)) {
            g.drawString(font, "Place a shopkeeper (click the name):", x, top + 86, INK_SOFT, false);
            g.drawString(font, "Hand-built buildings are protected.", x, top + 130, INK_SOFT, false);
        }
    }
}
