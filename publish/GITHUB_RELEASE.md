# GitHub release: v2.7.0

On the repository page: **Releases → Draft a new release**. Tag `v2.7.0` on `main`, title **Vegas Nights 2.7.0**, attach `vegas-nights-2.7.0.jar` and `vegas-nights-clean-2.7.0.jar`, and paste everything below the line as the description.

---

**For adults 18+.** Simulated gambling, alcohol, tobacco, weapons and crime; the full edition also has cannabis and a gentleman's club. Nothing in the mod has real-world value. See [TERMS_OF_USE.md](TERMS_OF_USE.md).

**Which file?** `vegas-nights-2.7.0.jar` is the full edition. `vegas-nights-clean-2.7.0.jar` leaves out the cannabis items, the dispensary and the pole dancers. Install one, not both, plus [Fabric API](https://modrinth.com/mod/fabric-api) for Minecraft 1.21.11. Everyone on a server needs the same file.

**Updating from CasinoCraft 2.6:** delete `casinocraft-2.6.0.jar` from your mods folder first. Worlds, credits and settings carry over.

## What's new

- **New name:** CasinoCraft is now **Vegas Nights**, because another mod already uses the old name. The mod ID stays `casinocraft`, so worlds, credits and settings carry over. Every command also works as `/vegas`.
- **Two editions:** the full edition (GitHub) and a clean edition (CurseForge) without the cannabis items, the dispensary or the pole dancers. Build it with `./gradlew build -Pedition=clean`.
- **A trail from spawn:** new worlds lay a dirt trail from spawn to the strip and clear the trees along it. Spawn always faces the strip, and players land on the trail instead of being scattered up to 10 blocks around (the `respawn_radius` game rule is set to 0 in new worlds).
- **Renamed race cars:** "#7 Viper GT", "#5 Mirage" and "#77 Lucky Strike" are now "#7 Venom GT", "#5 Sandstorm" and "#77 Lucky Streak", because the old names belong to real brands.
- **Legal:** added a license (all rights reserved, modpacks and videos allowed), terms of use, a privacy note and full mod metadata.
