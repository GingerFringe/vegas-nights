# Changelog

## 2.7.0

- **New name:** CasinoCraft is now **Vegas Nights**, because another mod already uses the old name. The mod ID stays `casinocraft`, so worlds, credits and settings carry over. Every command also works as `/vegas`.
- **Two editions:** the full edition (GitHub) and a clean edition (CurseForge) without the cannabis items, the dispensary or the pole dancers. Build it with `./gradlew build -Pedition=clean`.
- **A trail from spawn:** new worlds lay a dirt trail from spawn to the strip and clear the trees along it. Spawn always faces the strip, and players land on the trail instead of being scattered up to 10 blocks around (the `respawn_radius` game rule is set to 0 in new worlds).
- **Renamed race cars:** "#7 Viper GT", "#5 Mirage" and "#77 Lucky Strike" are now "#7 Venom GT", "#5 Sandstorm" and "#77 Lucky Streak", because the old names belong to real brands.
- **Legal:** added a license (all rights reserved, modpacks and videos allowed), terms of use, a privacy note and full mod metadata.

## 2.6

- **The whole Vegas experience by spawn:** the strip next to spawn in a new world now always has all five casinos (Grand, Desert Neon, Oasis hotel-casino, Saloon and Lucky 7). The boulevard runs past the Desert Neon and Grand, then carries on west to the Oasis, the Saloon and the Lucky 7, with parking and billboards in between. Hillsides that used to hang over buildings are cut back.
- **A trail to the strip:** in a new world you spawn at the head of a dirt trail that leads straight to the strip, with the trees along it cleared so you can see where you're going. Everyone lands on the same spot instead of being scattered up to 10 blocks around it (the world's `respawn_radius` game rule is set to 0; change it back with `/gamerule respawn_radius 10` if you like).
- **Brighter everywhere:** every casino, store, hotel room and street on the strip is lit with hidden light, so the whole strip glows at night and there are no dark corners inside.
- **No monsters on the strip:** hostile mobs no longer spawn on any casino or strip lot, inside or out, or within about 10 blocks of one, and phantoms leave you alone while you're on the strip. Turn it off with **Settings → General → No monster spawns on casino & strip lots**.
- **Smaller crowds:** about 70 fewer NPCs per strip, mostly the ones who only sat or stood still. Walkers, gamblers, dealers, staff and anyone you can talk to stay. Tune it with **Settings → Crowd → Density** and the new **Seated** slider. It also thins strips and casinos you've already found, the first time they load.
- **Club music:** the nightclub DJ plays house and electro, and the gentleman's club has its own slow lounge track. The music fades out as you walk away and follows the **Jukebox/Note Blocks** volume slider in Minecraft's sound settings.
- **Dancers talk:** right-click a dancer at the gentleman's club or the nightclub for a cheeky line, or hold a dollar bill to tip her.
- **Mob audit:** `/casinocraft audit mobs` counts the monsters near you, split into those on casino or strip lots and those elsewhere.

**Updating from 2.5:** you and your friend both replace the old CasinoCraft jar in `%appdata%\.minecraft\mods` with `vegas-nights-2.7.0.jar`. Worlds, credits and settings carry over. The lighting, the extra casinos by spawn and the cut-back hillsides only apply to newly generated land, so your current spawn strip keeps its old layout. Build any casino next to it with `/casinocraft build hotel_casino` (or `grand`, `desert_neon`, `saloon`, `rundown`). The monster rules, crowd thinning, music and dancers work everywhere straight away.

## 2.5

- **A strip by spawn:** every new world starts with a Vegas strip 50-100 blocks from where you spawn, and you spawn facing it. The mod picks the flattest, driest spot it can find near the vanilla spawn (preferring plains, desert, savanna and forest over snow, jungle and mountains) and moves the world spawn next to it, on open ground with a view of the strip and no water to cross where possible. Turn it off with **Settings → General → New worlds get a strip by spawn**.
- **Rarer strips everywhere else:** strips are now usually 1,000 to 2,500 blocks apart (about six in a 10,000 × 10,000 block area), and no other strip generates within about 380 blocks of the spawn strip.
- **C-Hua:** Jose's right-hand man now leads his goons in every fight, with his own look: black hair, dark shades, a black bomber jacket, a gold chain and a revolver. He shows up with the first wave, once per fight, and has the same health and damage as the rest of the crew.

**Updating from 2.4:** you and your friend both replace the old CasinoCraft jar in `%appdata%\.minecraft\mods` with `vegas-nights-2.7.0.jar`. Worlds, credits and settings carry over. The strip by spawn only applies to worlds created with 2.5; existing worlds keep their spawn. The new spacing applies to land you haven't explored yet, so strips you've already found stay where they are.

## 2.4

- **Lighter, livelier crowds:** a strip used to hold about 740 NPCs, all standing still. Now it's about 430, and about 130 of them are on the move. Guests who would only stand around are gone; the rest walk around stores, the park and the sidewalks, and in the casinos some become **active gamblers**: they walk from table to table, stand and play a while (placing bets, pulling levers), cheer when they win, and move on. Some slot players get up and roam too. Dealers, shopkeepers and performers stay put. Players in the world see NPCs from up to 80 blocks away instead of 160, and the ones standing still now cost almost nothing to run. You can tune all of it in the new **Crowd** settings tab (how many guests, how many walk, how many gamble, whether they panic).
- **Panic:** fire a gun near people and they react. Guests run for the exits (out the doors and down the street), staff and anyone seated drop to the floor and cover their heads, then everyone gets back up and returns to their place once it's quiet. During a **bank heist** the whole bank panics: tellers hit the floor, customers run.
- **Police:** two shots near people (or one at a person, or hitting an officer) and you're wanted. A squad car pulls up 16 to 28 blocks away with its lights flashing and a siren, and two officers get out: pistols, Kevlar vests, a zombie's health. More units arrive every 25 seconds, up to four officers on you at once. Lose them for a minute and they give up; die and the slate is wiped. A bank heist brings them for the whole job and the getaway. Creative players and shooting monsters don't count. Officers now and then drop a vest or ammo.
- **Tougher fights, built for full gear:** enemy bullets are now armor-piercing. Armor only takes off up to 35% (full netherite), a Kevlar vest another 25%, and Protection enchantments still count. Fully geared players still feel every hit; unarmored ones go down fast.
  - **Jose:** 600 health (+50% for each extra player), heavy armor, heals a quarter of his health with each beer. His SMG bursts and goon waves are tuned so a geared solo player can win with cover and healing; it should take a solid minute or more of shooting.
  - **Bank guards:** 60 health plus a vest. **Head of Security:** 280 health plus a vest, and a harder-hitting shotgun. Jose's goons: 60 health.
  - New **Combat & Police** settings tab: enemy health and damage multipliers, police at heists and shootings on or off, officers per player and how often units arrive.
- **Strip General Hospital** on the back street of every new strip (or `/casinocraft build hospital`):
  - Lobby with reception, waiting area and an ER doctor who patches you up on the spot (full heal and clears bad effects, for the price of a first aid kit).
  - **Nurse:** bandages, first aid kits (instant full heal), IV drips (+10 hearts for 10 minutes and a full heal), painkillers (regeneration and resistance), antidotes (cure every bad effect and sober you up) and golden apples.
  - **Pharmacist:** adrenaline shots (speed, strength, haste), eye drops (night vision), burn gel (fire resistance), painkillers, antidotes, bandages and milk.
  - **Cafeteria:** chicken soup, jello, baked potatoes, golden carrots, apples, burgers, coffee.
  - A hallway to a patient ward, two exam rooms and an operating room, plus an ambulance bay out front and a helipad on the roof.
- **New faces:** a doctor, a nurse, a pharmacist and a patient, plus eight new guests (sundress, jumpsuit, denim, purple dress, polo, blazer, jersey, flannel) mixed into crowds everywhere. Police officers have two looks. The nightclub's go-go dancers now wear the same swimsuits as the lounge dancers.
- **Handbook:** a new Police & Hospital page.
- **Command:** `/casinocraft audit crowd` counts the NPCs around you and what they're doing. NPCs you place with `/casinocraft npc` are never thinned out.

**Updating from 2.3:** you and your friend both replace the old CasinoCraft jar in `%appdata%\.minecraft\mods` with `vegas-nights-2.7.0.jar`. Worlds, credits and settings carry over. The crowd thinning and walking also apply to strips and casinos you've already found, the first time they load. The hospital and its shops appear on new strips; build one anywhere with `/casinocraft build hospital`.

## 2.3

- **Bank vault heist:** the First Casino Bank on every strip's side street now has a real vault behind the counter. Go through the staff door at the end of the counter and right-click the vault door. A screen lists what you need, with a check or a cross next to each:
  - it's night,
  - a **Vault Keycard** and a **Thermal Drill** in your inventory (both from the black market dealer, $15,000 and $25,000; both are used up),
  - a gun,
  - the bank hasn't been hit in the last 40 minutes,
  - heists are on in the settings and the world isn't on Peaceful.

  Start it and the alarm goes off. The drill takes 90 seconds, but only while someone stays within 10 blocks of the door; walk away and it stalls. Security guards come in through the back every 15 seconds. Solo you face one or two at a time and at most four at once; each friend in the crew adds more. When the drill burns through, the door blows open, **$75,000 in cash, 24 gold ingots, 8 diamonds, 24 emeralds and 2 golden apples** (sometimes netherite scrap) spill out of the vault, and the **Head of Security** arrives with a shotgun and a boss health bar. Beat him (or hold out for 3 minutes) and you got away with it. If the whole crew goes down or runs off, the heist fails, the guards stand down and the bank stays on alert for 10 minutes. The vault door is put back when the 40 minutes are up.
- **The loan shark:** he sits at the end of the pawn shop counter and in the black market alley. Borrow 5,000, 25,000 or 100,000 credits at 20% interest, due in 3 Minecraft days. Pay back in credits or cash, all at once or 1,000 at a time. Late, and 10% of the loan is added every day, and once a day two of his enforcers (bats and knives) come to find you wherever you are. If they take you down, they take what they can from your casino balance. Pay in full and they go home.
- **Scratch-off tickets:** every player gets a free ticket on first join and another every 2 Minecraft days. Right-click it and drag across the nine silver panels to scratch them (or press Reveal all). Three matching symbols win: cherry 25, bell 100, bar 250, star 1,000, seven 5,000, diamond 25,000, crown **100,000 chips**. About 1 in 2 tickets wins something; the crown is 1 in 5,000. Wins of 25,000 or more are announced to everyone.
- **Jose's new look:** messy hair, stubble, a wild grin, a stained white T-shirt that doesn't quite cover his beer belly (his model now has a real belly), a gold chain, and ripped jeans.
- **Entrances:** a new audit walks into every building on the strip from the street and checks each doorway is open and connected to its walls, and that every game table can be reached. The saloon's hitching rails no longer block the bank and store doors, and the bank now has a staff door through the counter to the vault. The only doors it still flags are restroom stall doors, which is on purpose.
- **Settings:** new Bank Heist, Loan Shark and Tickets tabs (drill time, cooldown, cash reward, night only, loan amounts, interest, due days, late fees, enforcers, ticket frequency, prizes and chances). The tabs now wrap onto two rows.
- **Handbook:** a new Heist & Loans page.

**Updating from 2.2:** you and your friend both replace the old CasinoCraft jar in `%appdata%\.minecraft\mods` with `vegas-nights-2.7.0.jar`. Worlds, credits and settings carry over. Banks that already generated keep their old decorative vault, so the heist works in banks on strips you haven't found yet, or build one with `/casinocraft build bank` (or a whole strip with `/casinocraft build strip`). The loan shark appears in newly generated pawn shops and alleys. Everyone gets their first scratch-off ticket as soon as they join.

## 2.2.1

- **Glass-bottom rooftop pools:** in the Oasis and the strip hotels you can now look up from Jose's penthouse into the pool. This also stops water dripping through the penthouse ceiling.
- **Handbook:** the page list no longer hides the Build button behind Settings when you're a manager.

**Updating from 2.2.0:** swap `casinocraft-2.2.0.jar` for `casinocraft-2.2.1.jar`. Hotels that already generated keep their old pool.

## 2.2

- **Jose, the mob boss:** he waits in the penthouse of the Oasis hotel-casino and of every strip hotel. Talk to the doorman outside the penthouse to start the fight: it costs **100,000 credits**, and after a fight ends nobody can start another for **25 minutes**. Jose has a boss health bar and three phases. First he shoots from behind his desk with a pistol. At 60% health he switches to an SMG and calls in his goons. In the last phase he closes in with a knife. He keeps a beer in his left hand, and twice, when he gets low, he drinks it to heal a fifth of his health, like the wither's regeneration. Beat him and he drops **300,000 credits in chips**, 4 enchanted golden apples, a nether star, 2 netherite ingots, a totem of undying, an elytra, a heart of the sea, diamonds, echo shards, **Jose's Golden Pistol** with ammo, and Jose's Last Beer. In testing, one player in Protection II diamond armor with a Sharpness III sword and golden apples beat him in about 40 seconds and finished with a few hearts left.
- **High-limit rooms:** the grand casino and the Oasis have a room behind a velvet rope that only lets you in with **150,000 credits or more**. Every game is inside, with bets from 1,000 up to **250,000 a hand**.
- **Horse racing (saloon only):** up to 7 horses a race, each with its own odds. Bet to win (first), place (first or second), show (top three) or an exacta (first and second in order). Watch the race, and winners are paid at the odds shown.
- **Car racing (grand casino only):** the same game with race cars instead of horses.
- **Each casino has its own games:**
  | Casino | Games |
  |---|---|
  | Grand casino | every game, plus car racing (exclusive) and a high-limit room |
  | Oasis hotel-casino (new) | every game except the exclusives, plus a high-limit room |
  | Desert neon casino | slots, blackjack, roulette, baccarat, three card poker, both crap games, video poker, Big Six, keno |
  | Saloon | slots, blackjack, roulette, craps, crapless craps, video poker, keno and horse racing (exclusive); no three card poker, baccarat or Big Six |
  | Lucky 7 (new, run-down) | slots, blackjack, roulette, craps and crapless craps, plus a corner-store counter with gas station goods |
- **Oasis hotel-casino (new):** a huge resort with a casino floor, high-limit room, bars, a gift shop, a lobby with an elevator, guest suites, a rooftop pool and Jose's penthouse. Step on the elevator plates to ride between floors.
- **Lucky 7 Casino (new):** a run-down neighborhood casino with flickering signs, cracked walls and a corner store.
- **Hotel rooms redone:** fewer, bigger suites with a bathroom, a bed, a sitting area with a rug and table, wardrobes, lamps and art.
- **Money:** you now pay for things with dollar bills ($1, $5, $10, $20, $50, $100, $1,000 and $10,000). Credits are only for the casino. At the cashier's **Cash** tab, turn credits into money ($1 per credit) or money back into credits. Shops take money and give change. Money can't be crafted. Guns cost about 50% more.
- **New store signs:** strip stores have smaller, neater signs with the store's name and a tagline, on a new sign block.
- **More NPCs:** beggars, street performers, buskers and tourists line the strip. Some walk around, and many more can be talked to. The club dancers now wear swimsuits.
- **Sounds:** lighters flick, vapes click, every hit has an inhale and an exhale, bongs bubble, bottles pop open, chain-smoking makes you cough, and alcohol makes you burp.
- **Game blocks can't be broken** in survival, even by managers, and explosions can't move them. Creative mode can still break them, so you can rearrange a casino.
- **No monsters inside casinos:** hostile mobs no longer spawn inside any casino or strip building, even on dark nights. It's a setting ("No monster spawns inside casinos").
- **Roads:** the strip's existing boulevard, side street and back street already link everything, so no new roads were added.

**Updating from 2.1:** everyone replaces their old CasinoCraft jar in the `mods` folder with the newest one. The host and every player need the same version. Worlds, credits and settings carry over. The new casinos, Jose and the high-limit rooms only appear in land that hasn't been explored yet, or build them with `/casinocraft build hotel_casino`, `rundown`, `grand` or `strip`.

## 2.1

- **Shared tables:** friends at the same table now play the same round. Blackjack deals everyone in against one dealer and you take turns. Roulette, baccarat and the Big Six wheel spin or deal once for everyone, and you see each other's chips on the layout. Craps has one shooter, and every bet rides on the same roll. The green line at the top of a table shows who's there and the countdown; hover it to see what everyone is doing. Play alone and nothing changes.
- **Drivable cars:** buy one from the salesman at the car dealership in six colors (red, blue, black, white, taxi yellow and pink). Use it on the ground to park it. It seats two: W/S drive and brake (and reverse), A/D steer, Space honks and sneak gets out. Sneak + right-click picks it back up; only the owner or the host can.
- **Fixed missing blocks:** some buildings lost parts when they generated (awnings, entrances, signs, the strip's lamps and arches), and villages, trees and dirt patches could grow into them. Buildings now always generate whole, and strips and casinos keep away from villages. Buildings in land you've already explored stay as they are.
- **Fixed doors:** double doors now hinge on opposite sides, so they open clear of the doorway.
- **Fixed guns:** they are now held with the barrel pointing away from you, in first and third person.
- Hanging lanterns that had nothing to hang from now hang from chains.

**Updating from 2.0:** everyone replaces `casinocraft-2.0.0.jar` in their `mods` folder with `vegas-nights-2.7.0.jar`. The host and every player need the same version. Worlds, credits and settings carry over.

## 2.0

- **Vegas strips:** a 216-block boulevard with casinos on both sides, a hotel tower, the Lucky Pour bar, a nightclub, the Velvet Lounge, a wedding chapel, the dispensary, a vape shop, an alley with a black market dealer, and billboards. A side street turns off the boulevard and bends into a back street lined with a bank, a diner, a pawn shop, a coffee shop, a pizzeria, a taco truck, a steakhouse, a sushi bar, a car dealership, a gas station and parking lots around a little park with a fountain, with cars parked and in traffic. Every new world starts with one 50-100 blocks from spawn; beyond that strips are rare, usually 1,000 to 2,500 blocks apart.
- **Bigger casinos:** the three casino designs are larger, with hallways, side rooms and many more small details.
- **Better lighting:** casinos and strip buildings are lit so mobs don't spawn in dark corners. Hostile mobs also never spawn inside them.
- **No more free gold:** casino trim uses a gilded block that the cashier doesn't take. Casinos and strips are also protected from players and explosions.
- **Shops:** shopkeepers sell drinks, food, weed, vapes and weapons (paid with money since 2.2).
- **Casino chips:** 5, 10, 25, 50 and 100 chips that you can carry, trade and spend.
- **The Casino Manager's Handbook:** the host gets it on first join. It explains the mod and holds the settings and manager tools.
- **More settings and permissions**, including casino managers that the host appoints.
