# Publishing checklist

## 1. Fill in your details (once)

- [x] Author (`GingerFringe`) and repository (`GingerFringe/vegas-nights`) are filled in, in `gradle.properties`, `LICENSE`, `README.md` and `publish/CURSEFORGE.md`. To show a different author name, change all four and rebuild.
- [ ] Make the GitHub repository **public** before publishing on CurseForge, so the source and issues links work.

## 2. Build both editions

```
./gradlew build                  # build/libs/vegas-nights-<version>.jar        (full, for GitHub)
./gradlew build -Pedition=clean  # build/libs/vegas-nights-clean-<version>.jar  (clean, for CurseForge)
```

Build the full edition last if you also run the game from the IDE: both builds share the same resources folder.

## 3. GitHub (full edition)

- [ ] Push the source to your repository.
- [ ] Create a release named `v<version>`. Attach **both** jars, and paste the version's section from `CHANGELOG.md` with this line on top: "For adults 18+. See TERMS_OF_USE.md."
- [ ] In the repository settings, add a short description and the topics `minecraft`, `fabric`, `minecraft-mod`.

## 4. CurseForge (clean edition only)

- [ ] Follow `publish/CURSEFORGE.md`.
- [ ] Wait for moderation. New projects are usually reviewed within a few days. If a moderator asks for changes, reply on the project's moderation page.

## 5. Don't

- Don't upload to Modrinth. Its content rules (section 6, in force since September 27, 2026) ban projects that are mostly AI-generated, and require honest disclosure. This mod's code and assets were mostly written by an AI assistant.
- Don't upload the full edition to CurseForge, or link to it from the CurseForge page.
- Don't sell the mod, or let a server sell credits, chips or cash for real money.

## 6. Every update

- [ ] Bump `version` in `gradle.properties`.
- [ ] Add a section at the top of `CHANGELOG.md`.
- [ ] Build both editions, test them, and upload as above.
