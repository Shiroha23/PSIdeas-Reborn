# PSIdeas Reborn

1.21.1 NeoForge port of Random PSIdeas (Psi add-on). Mod id `rpsideas`, package `io.github.shiroha23.rpsideas`.

## Build and test
- Needs JDK 21: set `JAVA_HOME` to it (the machine's default `java` may be newer).
- Psi `1.21.1-110` from Modrinth Maven. The GitHub master of Psi differs from that jar, so check APIs with `javap` on the jar in the Gradle cache.
- Dev runs use NeoForge 21.1.257; the mod declares `[21.1.207,)`.
- Botania Revived comes from CurseMaven (packages `velrondevs.botania`). JEI and Jade are dev-only runtime mods.
- Commands:
  - `./gradlew build test`
  - `./gradlew runGameTestServer`, and again with `-PnoBotania`
  - `./gradlew runVisualTest` (screenshots in `runs/visual/screenshots`; look at them)
  - `scripts/mp-test.sh` (dedicated server + scripted client)
  - `./gradlew runData` after changing datagen
- GameTests, the visual and multiplayer tests, and test structures live in `src/gametest`, never in `src/main`. The jar must contain no test code.

## Code conventions
- Psi pieces: `ModSpellPieces` (groups are datapack JSON). CAD component stats: `data/rpsideas/psi/cad_component`. Psi events: `PsiEvents.register`.
- Data component values must be immutable (e.g. `ItemContainerContents`, not `ItemStack`).
- Botania code stays in `compat/botania`, gated by `Compat.botania()`. Its data uses the `rpsideas:botania` condition.
- zh_cn uses Psi's terms: 启动式:/运算符:/选择符: (ASCII colon), 施术者, 魔法式, Psi能量, 矢量. No spaces between CJK and Latin text.
- Book pages: `assets/psi/patchouli_books/encyclopaedia_psionica/en_us/entries/rpsideas`, with `"flag": "mod:rpsideas"` (`mod:botania` for Botania pages).

## Releases
- Bump `mod_version`, write `docs/release-notes/v<version>.md` (English, then Chinese), commit, push `main`, then push tag `v<version>`.
- `release.yml` builds and publishes the jars. A version with `-` becomes a pre-release.
- CI skips commits that only touch docs (`**.md`, `docs/**`, `LICENSE*`).

## Working rules
- Ask before pushing, tagging or publishing, unless the user's current message says to.
- Compatibility issues with other mods: test with them temporarily, then commit only the fix and a neutral test. No build options or docs for other mods.
- Propose a new session for a new, independent task, instead of growing this one.
- Keep README.md and README.zh-CN.md in sync.
