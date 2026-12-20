# Vegas Nights

A Fabric mod for **Minecraft Java 1.21.11** that brings a Las Vegas experience to your world. Furnished casinos and whole Vegas strips generate across the world: twelve playable casino games (shared between friends at the same table), five casino styles, a mob boss to beat, a bank vault heist, a loan shark, police, a hospital, free scratch-off tickets, drivable cars, a cashier, casino chips, bars, a nightclub, a hotel, a lounge, a wedding chapel, a diner, a weed dispensary, a smoke shop and a back-alley black market. Hundreds of guests, dealers, performers and shopkeepers fill them, and many of them walk around and gamble.

![The Vegas strip from above](docs/screenshots/strip-from-above.png)

> **Mature content.** Vegas Nights is meant for adults. It has simulated casino gambling, alcohol, tobacco and nicotine, guns and crime, and (in the full edition) cannabis and a gentleman's club. Everything is fictional and nothing in it is worth real money. See [TERMS_OF_USE.md](TERMS_OF_USE.md).

## Editions

| | Full edition | Clean edition |
|---|---|---|
| File | `vegas-nights-<version>.jar` | `vegas-nights-clean-<version>.jar` |
| Where | GitHub releases | CurseForge |
| Contents | Everything | Everything except the cannabis items, the dispensary (a second pizzeria takes its lot) and the pole dancers (singers, sax players and dancers in street clothes take their place) |

Both editions use the same mod ID, `casinocraft`, so worlds open in either one. Everyone on a server needs the **same** edition and version. Opening a world made with the full edition in the clean edition drops the cannabis items and blocks, which the clean edition doesn't have.

Vegas Nights was called CasinoCraft up to version 2.6. It's the same mod with the same ID, so existing worlds, credits and settings carry over.

## What you need

| | Version |
|---|---|
| Minecraft Java Edition | 1.21.11 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.141.7+1.21.11 or newer |
| Java | 21 or newer (the official Minecraft launcher already includes it) |

The mod is a single `.jar` file. Java runs it the same way on Windows, macOS and Linux, so there's no separate Windows build.

## Install on Windows (singleplayer)

1. Download the Fabric installer from <https://fabricmc.net/use/installer/>. Run the Windows `.exe`, or the universal `.jar`.
2. In the installer, choose **Client**, Minecraft version **1.21.11**, and the latest loader. Click **Install**.
3. Download **Fabric API** for 1.21.11 from <https://modrinth.com/mod/fabric-api> or <https://www.curseforge.com/minecraft/mc-mods/fabric-api>.
4. Open your mods folder. Press `Win + R`, type `%appdata%\.minecraft\mods` and press Enter. Create the `mods` folder if it doesn't exist.
5. Copy `vegas-nights-2.7.0.jar` and the Fabric API jar into that folder.
6. Open the Minecraft Launcher, choose the **fabric-loader-1.21.11** profile and press **Play**.

Casinos and strips only generate in chunks that haven't been explored yet, so start a new world or travel to new land. In an existing world you can build one with the handbook or `/casinocraft build`.

**Upgrading from 1.0:** replace the old jar with the new one. Your credits carry over. Casinos that 1.0 already generated keep their old layout, including their real gold trim.

## Play with other people (multiplayer)

**Everyone needs Vegas Nights and Fabric API**, the same versions on every computer. All game logic, credits and payouts run on the host or server, and each player's client draws the screens, blocks and NPCs.

### Option A: host from singleplayer with e4mc (players anywhere)
1. Everyone installs the mod as described above. The host also adds **e4mc** for 1.21.11 (the Fabric version, not "fabric-modern") from <https://modrinth.com/mod/e4mc/versions>.
2. The host loads a world, presses `Esc`, chooses **Open to LAN**, sets **Allow Cheats** to **On** and clicks **Start LAN World**.
3. A link ending in `.e4mc.link` appears in chat. The host clicks it to copy it and sends it to the others.
4. Everyone else goes to **Multiplayer**, then **Direct Connection**, pastes the link and joins.

Without e4mc, the same steps work for players on the same home network: the game shows up in their Multiplayer list.

### Option B: dedicated server (works on Windows too)
1. Create a folder for the server. Download the Fabric **server launcher** for 1.21.11 from <https://fabricmc.net/use/server/> into it.
2. Run it once: `java -Xmx4G -jar fabric-server-mc.1.21.11-loader.0.20.1-launcher.1.1.2.jar nogui` (use the actual file name you downloaded). Open `eula.txt` and set `eula=true`, then run it again.
3. Put `vegas-nights-2.7.0.jar` and the Fabric API jar into the server's `mods` folder and restart the server.
4. Give yourself operator rights from the server console: `op <yourname>`. Operators always count as casino managers. Run `/casinocraft handbook` to get a handbook.
5. Players outside your network connect to your public IP on port 25565, so you'll need to forward that port on your router. Alternatively, use a hosting service that supports Fabric.

Every player's credits are saved separately. Two players can use the same table or machine at once, and each plays their own hand.

## Finding casinos and strips

| Structure | Biomes |
|---|---|
| Vegas strip | plains, sunflower plains, desert, savanna, meadow, badlands, forests |
| Grand casino (white quartz, gilded trim) | plains, sunflower plains, meadow, forests, cherry grove |
| Desert neon casino (glowing sign, pools, palms) | desert, badlands |
| Saloon (Old West timber hall) | savanna, plains, wooded badlands |
| Oasis hotel-casino (resort tower, rooftop pool) | plains, sunflower plains, meadow, beach, savanna, desert |
| Lucky 7 (run-down casino) | plains, savanna, forest, taiga, badlands, desert |

Casinos turn up roughly every 500 to 2,000 blocks and strips usually 1,000 to 2,500 blocks apart (plus the one by spawn in new worlds, which has all five casinos), on fairly level land. Managers can teleport to the nearest one from the handbook's **Tools** page. With cheats or op you can also run:

```
/locate structure casinocraft:vegas_strip
/locate structure casinocraft:grand_casino
/locate structure casinocraft:desert_neon_casino
/locate structure casinocraft:saloon_casino
/locate structure casinocraft:hotel_casino
/locate structure casinocraft:rundown_casino
```

## How to play

1. **Cashier cage:** right-click it to trade items for credits. In **Items** mode, use **+1** or **All** to cash items in, and **1**, **10** or **Max** to cash credits out as any listed item. Switch to **Chips** mode to buy 5, 10, 25, 50 or 100 chips with credits, or to cash all your chips back in.
2. **Games:** right-click a table, machine or wheel to open it. Use **−/+** to choose a chip size. Left-click a betting area to add a chip, and right-click to take it back. Press `Esc` to leave. A round you leave in progress waits for you.
   - **Playing together:** players at the same table share a round. Once someone bets, the others have 15 seconds to get their bets in, and the round starts early when everyone's ready. **Take back** returns your bet before the round starts. At blackjack, each player has 30 seconds a turn. Walk away and you stand after 5 seconds; you're still paid when the hand ends.
3. **Cash:** the cashier's **Cash** tab turns credits into dollar bills, $1 per credit, and bills back into credits.
4. **Shops:** right-click a shopkeeper (the NPCs with a name tag) to buy. Shops take dollar bills from your inventory and give change in bills.
5. **High-limit room:** walk up to the velvet rope with 150,000 credits or more to be let in.
6. **Jose:** right-click the doorman outside the penthouse, then again to confirm and pay the 100,000-credit buy-in.
7. Credits are stored per player, and you keep them when you die. Money, chips and items drop like any other item.

**Default item values at the cashier (credits):**
| Item | Credits |
|---|---|
| Iron ingot / block | 10 / 90 |
| Gold ingot / block | 25 / 225 |
| Emerald / block | 50 / 450 |
| Diamond / block | 200 / 1,800 |
| Ancient debris | 800 |
| Netherite scrap | 800 |
| Netherite ingot / block | 3,300 / 29,700 |
| Echo shard | 300 |
| Totem of undying | 1,500 |
| Heart of the sea | 2,500 |
| Heavy core | 4,000 |
| Enchanted golden apple | 5,000 |
| Nether star | 10,000 |

### The games and their default rules

| Game | Rules (defaults) | House edge |
|---|---|---|
| Slots | 3 reels; three diamonds pay 2500× | about 4.9% |
| Blackjack | 6 decks; dealer stands on soft 17; blackjack pays 3:2; double after split; late surrender; insurance | 0.43% with basic strategy |
| Roulette | single zero; inside and outside bets, splits, corners, streets | 2.70% |
| Baccarat | banker pays 1:1 less 5%; tie pays 8:1; pairs pay 11:1 | banker 1.06%, player 1.24% |
| Three card poker | ante bonus 5/4/1; Pair Plus 40/30/6/4/1; dealer qualifies with Q-high | ante 3.37%, Pair Plus 2.32% |
| Craps | pass, don't pass, come, don't come, 3-4-5× odds, place bets, field (2× / 3×), props, hardways | pass line 1.41% |
| Crapless craps | as craps, but 2, 3, 11 and 12 become points | pass line 5.38% |
| Video poker | 9/6 Jacks or Better; royal flush pays 4000 at max coins | 0.54% |
| Big Six wheel | 54 segments; pays 1, 2, 5, 10, 20 and 40 to 1 | 11–24% |
| Keno | 80 balls, 20 drawn; play 1–10 spots | 24–33% |
| Horse racing / car racing | 5–7 runners; win, place, show and exacta | about 17% (exacta about 21%), like a real track's takeout |

Every bet's default edge was checked by simulating millions of rounds. The report is in `house-edge-report.txt`, and you can rerun it with `./gradlew simulate`.

## Shops and items

Prices are in dollars, paid with money from the cashier, and are all adjustable in the settings.

| Where | Sells |
|---|---|
| Bars (casino bars, the Lucky Pour, the Velvet Lounge) | beer 5, wine 10, whiskey, vodka, tequila, rum, martini or margarita 10, champagne 25, Lucky Seven cocktail 25, energy drink 5 |
| Nightclub bar | beer, vodka, tequila, margarita, champagne, Lucky Seven, energy drinks, nicotine vapes |
| Dispensary | weed (4 for 10), joint 10, blunt 25, rolling papers (8 for 5), weed gummies (4 for 25), weed brownies (2 for 25), THC vape pen 50, bong 100, cannabis seeds (4 for 25), lighter 5 |
| Smoke shop | nicotine vape 25, cigar 25, lighter 5, rolling papers, beer, whiskey, vodka, energy drinks |
| Diner chef | hot dog 5, pizza slice 5, burger 10, shrimp cocktail 25, steak, golden carrots, cake |
| Steakhouse waiter | steak, baked potatoes, shrimp cocktail, wine, champagne, whiskey, martini |
| Pizzeria, sushi bar, taco truck | pizza slices 5, sushi (2 for 10), tacos 5, with beer, wine, tequila or margaritas |
| Coffee shop | coffee 5, donuts (2 for 5), cookies |
| Gas station and the Lucky 7's corner store | snacks, coffee, donuts, hot dogs, beer, bread, cigars, vapes, lighters (plus two slot machines) |
| Pawn shop | lucky dice, wedding rings, bats, brass knuckles, knives, lighters, clocks, compasses, spyglasses, name tags |
| Bank | no shopkeeper: its teller windows are working cashier windows |
| Hospital nurse | bandages (4 for 25), first aid kit 250, IV drip 2,500, painkillers 150, antidote 75, golden apple 500 |
| Hospital pharmacist | painkillers, adrenaline shot 400, antidote, eye drops 50, burn gel 100, bandages, milk 10 |
| Hospital cafeteria | chicken soup 10, jello cups (2 for 5), baked potatoes, golden carrots, apples, burgers, coffee |
| Hospital ER doctor | not a shop: right-click him to be patched up for the price of a first aid kit |
| Hotel concierge and gift shop | lucky dice 10, fireworks, champagne, cigars, cake, wedding rings |
| Wedding chapel | wedding ring 500, champagne, flowers, cake, fireworks |
| Car dealership salesman | cars: red, blue, black, white or taxi yellow 4,000, pink 5,000 |
| Black market dealer (in the strip's back alley) | combat knife 100, brass knuckles 50, baseball bat 50, pistol 750, revolver 1,125, SMG 1,500, shotgun 1,500, assault rifle 3,750, sniper rifle 7,500, pistol ammo (16 for 50), rifle ammo (16 for 100), shotgun shells (8 for 50), kevlar vest 1,000 |

**Drinks** make you **Drunk**, in five levels: tipsy, buzzed, drunk, hammered and blackout drunk. Each beer, wine or cocktail adds a level and each shot adds two, and the action bar tells you how far gone you are. The world rolls and sways, your aim drifts, the screen edges glow amber and your vision closes in, you hiccup, walk slower, hit harder and stumble. At blackout the screen keeps fading to black. Milk, coffee or an energy drink sobers you up.

**Weed** (joints, blunts, the bong, the THC pen, gummies and brownies) makes you **High**, also in five levels: relaxed, high, baked, stoned and couch-locked. Joints and pen hits add a level; blunts, bong rips and edibles add two. Your view breathes in and out and gently sways, colors slowly cycle, a rainbow haze rings the screen, smoke curls around you and little lights float in the air. You also get a little regeneration, night vision, the munchies, and you move a bit slower the higher you are. The bong burns one weed from your inventory per hit. Plant cannabis seeds on farmland to grow your own weed. A ripe plant drops 1 to 3 weed. You can also craft joints, blunts, rolling papers and brownies.

**Nicotine vapes and cigars** give a short **Buzzed** boost to walking and swinging speed. Vapes run out after 200 puffs.

**Cars** seat two: whoever gets in first drives. W/S accelerate and brake, and hold S to reverse; A/D steer; Space honks; sneak gets you out. Cars climb one-block steps, take no damage, and let you out if they roll into deep water. Sneak + right-click your car to put it back in your inventory.

**Guns** fire instantly where you aim. Right-click to fire (hold it for the SMG and assault rifle). They reload by themselves from ammo in your inventory, or sneak + right-click to reload early. The kevlar vest is chestplate armor. Guns can be turned off, made weaker or stronger, or kept from hurting players in the settings.

## The Casino Manager's Handbook, settings and permissions

The host of a singleplayer or LAN world gets the **Casino Manager's Handbook** the first time they join. Right-click it to open it. Anyone with a handbook can read the guide pages. **Managers** (the host, server operators and players the host appoints) also get these pages:

- **Settings:** every item value, shop price, game rule and payout, and the options below.
- **Players:** give, take or set a player's credits, and appoint or dismiss managers (host or operators only).
- **Build:** place any casino, strip building or a whole Vegas strip in front of you.
- **Tools:** teleport to the nearest casino or strip, place a shopkeeper, remove protection from a building you built, or get a fresh handbook.

**General settings:** starting credits, no monster spawns inside casinos, protect casinos, give the host a handbook, shops on or off, black market on or off, intoxication effects and how long they last, guns on or off, gun damage, guns hurt players, shop price multiplier, generate casinos, generate strips, shopkeeper name tags.

**Jose and the high-limit room:** turn the boss on or off; set his buy-in, cooldown and chip reward; set the high-limit room's entry balance and minimum and maximum bets.

**Permissions:** whether managers can change settings, edit credits, build, teleport or break protected blocks, and whether ordinary players can use the cashier, gamble, shop or buy weapons.

**Protection:** while "Protect casinos" is on, only managers can break or place blocks in casinos and strips, and explosions don't damage them.

The settings are also in `config/casinocraft.json`, in your `.minecraft` folder or the server folder. Edit it, then run `/casinocraft reload`. Values out of range are clamped to safe limits.

## Commands

| Command | Who | What it does |
|---|---|---|
| `/casinocraft credits` | everyone | Shows your balance |
| `/casinocraft handbook` | managers | Gives you a handbook |
| `/casinocraft settings` | managers | Opens the settings screen |
| `/casinocraft credits set <player> <amount>` | operators | Sets a player's balance |
| `/casinocraft credits add <player> <amount>` | operators | Adds to a player's balance |
| `/casinocraft build <building>` | operators | Builds a casino or strip building in front of you. Use `strip` for a whole Vegas strip (it loads the area first, which takes a few seconds) |
| `/casinocraft tp <casino\|strip>` | operators | Teleports you to the nearest casino or strip |
| `/casinocraft npc <look> <pose>` | operators | Places a decorative NPC |
| `/casinocraft open <x y z>` | operators | Opens the game block at that position |
| `/casinocraft reload` | operators | Reloads `casinocraft.json` |
| `/casinocraft audit mobs` | operators | Counts the monsters within 160 blocks, on casino or strip lots and elsewhere |
| `/casinocraft audit crowd` | operators | Counts the NPCs within 160 blocks and how many are standing, walking, gambling or panicking |
| `/casinocraft audit designs` / `audit here` | operators | Checks the building designs, or compares the buildings around you with their designs, and writes the results to the server log |

Every command also works as `/vegas ...` (for example `/vegas credits`).

In singleplayer and LAN worlds, turn on **Allow Cheats** to use the operator commands.

## Building from source

The build needs JDK 25, because the Loom build plugin requires it. The mod itself targets Java 21.

```
./gradlew build                  # full edition: build/libs/vegas-nights-2.7.0.jar
./gradlew build -Pedition=clean  # clean edition: build/libs/vegas-nights-clean-2.7.0.jar
./gradlew test                   # unit tests, including the house-edge checks
./gradlew simulate               # full house-edge report (-Prounds=2000000)
```

Set `mod_author` and `mod_repo` in `gradle.properties` before building a release; they're shown in the mod list.

The textures, sounds and music are generated by the Python scripts in `tools/` (they need Pillow, NumPy and ffmpeg), so every asset in the mod can be rebuilt from source.

All game math lives in `com.casinocraft.math` and doesn't depend on Minecraft.


## License and legal

- **License:** All rights reserved, with permission to play, make videos and streams, and include the mod in modpacks. See [LICENSE](LICENSE).
- **Terms of use:** [TERMS_OF_USE.md](TERMS_OF_USE.md), including the rule against using the mod for real-money gambling.
- **Privacy:** the mod collects nothing. See [PRIVACY.md](PRIVACY.md).
- **History:** [CHANGELOG.md](CHANGELOG.md).

Vegas Nights is not an official Minecraft product. It is not approved by or associated with Mojang or Microsoft. "Minecraft" is a trademark of Mojang Synergies AB. Las Vegas place names are used only to describe the setting; every business, brand and character in the mod is fictional.

## Credits

Designed by GingerFringe and friends. Built with substantial help from an AI coding assistant (Anthropic's Claude), which wrote most of the code and generated the textures, sounds and music from scripts in this repository.
