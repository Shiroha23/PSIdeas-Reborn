# PSIdeas Reborn

English | [简体中文](README.zh-CN.md)

A Minecraft **1.21.1 NeoForge** port of [Random PSIdeas](https://github.com/Kamefrede/psitestaddon) by Kamefrede and wiresegal, an add-on for Vazkii's [Psi](https://github.com/VazkiiMods/Psi).

Requires NeoForge 21.1.207+ and Psi 1.21.1-110+ (with Patchouli). Mod id `rpsideas`.

## Features

| Content | Description |
|---|---|
| ~80 spell pieces | Bitwise and radix math, strings and comments (incl. math expressions), strong/weak raycasts and caster macros, entity queries, Forge Energy queries, conjured blocks (ethereal, gravity, pulsar, pulsar light, crackling star), freezing, rotating, planting, flashbang, soothe/riot, hail, conjured text, firework, silence, clairvoyance, broadcast/receive, keypad digit and more. Pieces are sorted into 17 spell piece groups. |
| Potion effects | Psionic Shock, Psionic Pulse, Unseeing, Flashbang, Toxic Psi, Intuition, plus brewable potions. |
| CAD components | Wide Band Socket, three cores, four special assemblies (cooldown, Toxic Psi / Intuition stacking), three batteries (unstable, twinflow, shielded), liquid, cyclic and creative colorizers. Stats are Psi `cad_component` data, like Psi's own parts. |
| CAD Case | 16 colours. Holds a CAD and a socketable item, opens by sneak-use or redstone, keeps its contents when broken. |
| Spell Magazine | A spare set of bullets sized by the socket it is built with. Load it in the CAD Assembler, sneak-use to swap with your CAD. |
| Inline Caster, Keypad, Psi-Cuffs | A pocket bullet that casts with your CAD; a 0-9 digit for spells; cuffs that stop a player from casting until the named key is used, drawn on their wrists with a glow in their CAD colour. |
| Flow gear | Ebony and ivory tools (pickaxe, shovel, axe, sword, hoe, shears, rod) and exosuits, made from Psi's psimetal gear while keeping its bullets; psimetal hoe, shears, fishing rod and shield; Biotic Sensor; Integrated Battlecaster. |
| Gauss Rifle | Fires disruptive pulses using Psi or Gauss Rounds. |

### Differences from the original

- Pieces and items Psi now ships itself are not added again (tau, list operations, block property operators, entity health, directional place block, night vision, play sound, trigger sensor, drained colorizer, psimetal plates).
- Evaluate Comment uses EvalEx 3; bitwise operations are the functions `BITAND`, `BITOR`, `BITXOR`, `SHL`, `SHR`, `BITNOT`.
- Psi now defines piece groups in data packs and a piece can only belong to one group, so pieces the original put into Psi's groups live in this mod's own groups.
- Magazines and the Inline Caster are loaded in Psi's CAD Assembler; the keypad changes its digit with use / sneak-use.
- Not ported: the Psi elytra and bracelet CAD (commented out in the original), the psi dampener (never registered).
- The Botania integration targets [Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived), the unofficial NeoForge port. Psi no longer has "trick enabler" components, so the mana tricks check for the Blaster CAD themselves when cast. The Psi-coloured mana burst entity is not ported; bursts take the CAD colour when the lens has none.

### Integrations

- **Patchouli**: a "PSIdeas Reborn" category in Psi's Encyclopaedia Psionica, one entry per spell piece group plus item entries (English and Simplified Chinese).
- **JEI**: crafting recipes show up automatically; the special recipes (magazine, colorizers, Flow upgrade, battlecaster) have no dedicated JEI pages yet.
- **Botania** (optional, needs [Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived) 2.0.4+; with official Botania builds the integration stays off):
  - The Blaster CAD Assembly: a CAD built with it holds a Mana Blaster lens and a Lens Clip.
  - The Mana Manipulation pieces: Trick: Form Burst, and the Wild, Canopy, Covering and Gathering pulses. They draw mana from your inventory.
  - Two brews: Eidos Distortion and Cognitive Acceleration.
  - A manual entry.

## Configuration

- `saves/<world>/serverconfig/rpsideas-server.toml` (synced to clients, no restart needed): Gauss Rifle Psi costs, the longest time conjured text stays, the largest radius and time of Trick: Silence.
- `config/rpsideas-startup.toml` (restart needed, must match between server and clients): turn off CAD cases, the Spell Magazine, the Inline Caster, Psi-Cuffs, Flow gear or the Gauss Rifle. A disabled feature loses its recipes; the items still exist so worlds that contain them keep working.

## Building

Requires JDK 21.

```
./gradlew build               # jar in build/libs (rpsideas-<mc>-<version>.jar)
./gradlew runClient           # dev client, with JEI and Jade loaded
./gradlew runData             # regenerate src/generated/resources
./gradlew test                # unit tests
./gradlew runGameTestServer   # headless in-game tests (src/gametest); add -PnoBotania to run without Botania
./gradlew runVisualTest       # screenshots items, blocks and book pages to runs/visual/screenshots
scripts/mp-test.sh            # dedicated server + a client that joins and plays through the mod (bash)
```

GameTests, their structures, the visual test and the multiplayer test live in the `src/gametest` source set: the dev runs load it, the jar does not.

The multiplayer test starts a dedicated server on a fresh world and a client that joins it. The client uses the CAD, Inline Caster, Gauss Rifle, Spell Magazine, keypad, CAD case, Psi-Cuffs and key with real inputs. Both sides check the results: server config sync, Psi sync, the configured Gauss Rifle cost, block and inventory state. It ends with a minute of casting and shooting while it watches the server tick time. Results go to `runs/mp-client/rpsideas_mp_results.txt`.

### CI and releases

GitHub Actions (`.github/workflows`):

- **CI** runs on every push and pull request. It builds, runs the unit tests and GameTests, and checks the jar has no test code. It also runs the multiplayer and visual tests on a virtual display. The jars, test results and screenshots are uploaded as artifacts.
- **Release** runs when a `v*` tag matching `mod_version` is pushed. It builds, tests, and attaches the jars to that GitHub Release, creating it if needed with the notes from `docs/release-notes/<tag>.md`. Versions with a `-` become pre-releases.

Psi 1.21.1-110 comes from the Modrinth Maven (`maven.modrinth:psi:1.21.1-110-neoforge`), Patchouli and JEI from the BlameJared Maven, Botania Revived from CurseMaven. The dev runs use NeoForge 21.1.257 (Botania Revived needs 21.1.240+); the mod itself still works on 21.1.207+.

## License

MIT, see `LICENSE.md`. The original Random PSIdeas is © 2018 Kamefrede and wiresegal and declares the MIT license on its CurseForge page (its source repository has no license file). The spell piece, item, block and effect textures, the CAD case and tool models, and the English and Chinese texts are taken from the original mod. The bundled EvalEx library is Apache License 2.0.
