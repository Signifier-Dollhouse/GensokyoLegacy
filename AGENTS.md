# AGENTS.md

Gensokyo Legacy (Touhou characters/structures). **This checkout is the 1.20.1 backport**: Forge 47.4.28, Java 17, Gradle 8.10, ForgeGradle `[6.0,6.2)` (`gradle.properties`, `build.gradle`). `main` is the 1.21.1 NeoForge tree and stays authoritative; whatever comes from it has to be adapted first. Java sources in `src/main/java/dev/xkmc/gensokyolegacy/`.

## Merging from 1.21.1
- [`doc/backport/README.md`](doc/backport/README.md) is the checklist for every merge — order of work, build notes, traps. Read it first.
- [`doc/backport/api.md`](doc/backport/api.md) has the per-area mapping tables: imports §1, Java 21 → 17 §2, registration §3, capabilities §4, packets §5, components → NBT §6, data maps §7, serialization/config §8, blocks §9, legacy libraries §10, events §11, client/rendering §12, worldgen §13, recipes/advancements/datagen §14, mixins and the SRG access transformer §15, danmaku §16, Patchouli JSON §17.
- [`doc/backport/libraries.md`](doc/backport/libraries.md) pins the library versions and lists the 1.21 refactors deliberately not ported. Do not port those.
- Resources are part of the port too: regenerate with `runData` rather than copying generated files, and check the hand-authored data the generator never touches (Patchouli entries, `§17`).
- A merge is done only after `./gradlew build` and one `runClient` here: a mixin that no longer matches fails at startup, not at compile time.

## Commands
- `./gradlew runClient` / `./gradlew runServer` — run the game.
- `./gradlew runData` — datagen. Writes to `src/generated/resources/`, which is committed to git and merged into the jar as main resources (`sourceSets.main.resources` in `build.gradle`). Generated output must be committed alongside code changes.
- `./gradlew build` — reobf build: `build/libs/<ver>-slim.jar` (plain jar) and `<ver>.jar` (jarJar'd, the release artifact).
- `gradle.properties` sets `org.gradle.daemon=false` and `-Xmx3G`: every Gradle invocation is a slow cold JVM. Batch independent Gradle work into one command.
- `src/test/java/organize/*` are `main()` utilities run from the IDE, **not JUnit tests**. `organize.ResourceOrganizer` merges the split zh_cn lang files (below). `./gradlew test` runs no real tests.
- `python3 tools/export_dialogs.py` — reads the generated `dialog` / `dialog_starter` / `quest` JSON plus the lang files and writes `out/en/<char>.txt` and `out/zh_cn/<char>.txt`: greetings, chats and quest dialogs as review text (gates, actions, requirements, rewards spelled out, dialog trees inlined). Use it to proofread dialogs or the zh_cn translations without launching the game. `--lang en|zh_cn|both`, `--character alice`. Each file opens with a DIALOG ANIMATIONS section listing every `animations` trigger, resolved per character to the clip it really plays (trigger -> `YoukaiAnim` slot -> `getAnim` clip -> the clip's length/bones in `assets/gensokyolegacy/animations/<char>.animation.json`), and each `[anim]` line in the body carries the same resolution. The rig is parsed out of the Java sources, so the table follows a renumbered enum or a renamed clip on its own.
- `python3 tools/stripjarjar.py <jar> [--dry-run] [--backup]` — removes the jar-in-jar payload (`META-INF/jarjar/`) from a mod jar in `libs/`, then verifies the rewrite. Needed because the published `youkaisfeasts` build bundles copies of Registrate, the L2 libraries and TerraBlender that this project already puts on the classpath (`jarJar(...)` or `implementation`), and the duplicate copies cause a JPMS split-package failure in the dev launcher. Re-run after every re-export from the upstream project. See `doc/tools.md`.
- `python3 tools/checkconfig.py <structure> <template.nbt>` — validates the **generated** `structure_config.json` (house box, interior rooms, nodes) against a structure template: no outdoor air inside a room, rooms disjoint and inside the house box, node cells are standable air in the room they are declared for, the bed is in a room, stair nodes one block off each end of the run with the two rooms touching. Run it after `runData` whenever a structure `.nbt` or `StructureConfigBuilder` changes, and over the untouched structures too — it is structure-agnostic. See `doc/tools.md`.
- `python3 tools/terrain.py <dimension> [--seed N]` — writes a biome map, a height map and a climate parameter map (the eight regions `temperature` / `vegetation` / `erosion` tile, each cut at 0) of a dimension, one pixel per chunk, 512x512 by default, plus a legend `.txt`. Reads the dimension json and the noise router it points at (vanilla density functions come from the client-extra jar, found automatically), so it renders the terrain the game would generate. Use it to see the effect of an offset spline or biome grid change. `--voids` instead reports the caves (carved volume, surface openings, void sizes) from a vertical walk of `final_density`; see `doc/tools.md`.
- `python3 tools/cave_bands.py <dimension> [--seed N] [--slices N | --bounds]` — plots the biome bands the climate grid cuts (continentalness across, height up) and derives their bounds from the generated dimension, so the underground cut heights are measured rather than assumed. Simulates the real `fitness` rule, so solid fill is a cell that claims the column and pale fill is the quadratic falloff between cells. Writes a `.png` and a table `.txt` into `out/terrain/`, and exits non-zero if any column's underground crosses `--cap-y`. See `doc/tools.md`.

## Registration (two systems)
- `GensokyoLegacy.REGISTRATE` (`compat/l2lib/GLRegistrate`, extends `l2library`'s `L2Registrate` — dev.xkmc's Registrate fork) — blocks, items, entities, creative tabs, with datagen. Register classes in `init/registrate/GL*.java` and call `register()` from the `GensokyoLegacy()` constructor (order matters).
- `GensokyoLegacy.REG` (`compat/l2lib/Reg`) — vanilla/built-in registries (sensors/memories/activities via `SR`, see `GLBrains`) and custom datapack registries via `dataReg` + `CdcVal` (see `content/rpg/core/CodecRegistry.java`). This is the 1.20.1 stand-in for 1.21.1's `l2core` `Reg`; `doc/backport/api.md` §3 maps the rest.

## Key conventions
- Networking: single `GensokyoLegacy.HANDLER` (l2library `PacketHandlerWithConfig` on l2serial's `BasePacketHandler`); its registration lives in `init/GLPackets.java` (`GLPackets.create(version)`, one chained `.toClient(X.class)` / `.toServer(X.class)` line per packet). Packets use l2serial codecs.
- Custom JSON codecs use l2serial `CodecHandler`/`Handlers` (see the `FluidIngredient` registration in the mod constructor).
- Datapack registries: define a `ResourceKey` in `CodecRegistry.Keys`, register with `REG.dataReg("name", CODEC)`. Runtime JSON lives at `data/gensokyolegacy/gensokyolegacy/<registry>/...` (currently `dialog`, `dialog_starter`, `quest`, `trade`). New option/action/condition/requirement/reward subclasses must be registered in `CodecRegistry`.
- Config: `GLModConfig.SERVER` via `REGISTRATE.registerSynced(...)` (server-synced), built with the `compat/l2lib` `ConfigInit` shim over `ForgeConfigSpec` (pattern in `init/data/GLModConfig.java`).
- Optional-mod compat lives in `compat/` (`curios`, `jei`, plus the `l2lib` / `neoforge` / `datagen` shims that stand in for 1.21.1 APIs) and must be guarded with `ModList.get().isLoaded(...)`. There is no Touhou Little Maid integration on this branch; do not port 1.21.1 TLM code without adding the dependency.
- Mixins go in `mixin/` and must be declared in `src/main/resources/gensokyolegacy.mixins.json` (`defaultRequire: 1` — unlisted/unmatched mixins fail hard).
- Access transformer: `src/main/resources/META-INF/accesstransformer.cfg`.

## Code style
- Never use fully-qualified names (FQNs) inline — always add an `import` and use the simple name. This applies to all Java sources.
- Use package-info.java for all packages with nullability annotation.
- Comments must be concise. A Javadoc block is one line of summary plus at most one more line for the non-obvious *why*; a `//` run is at most two lines. Keep every line within ~120 cols — cut words, not line length.
- Long information does not belong in code. Design rationale, engine quirks, layout tables, tuning tables and worked examples go in `doc/design/<feature>.md`, and the code keeps a pointer: `@see "doc/design/<feature>.md"` on the type, and a bare `party/send.md §3` next to the line it explains. Quote the path — `@see "doc/..."` — so the reference reads as a string and not as a dangling symbol.
- Keep the load-bearing fact when condensing. If a comment explains why the code is shaped oddly (a constraint, a GeckoLib or vanilla quirk), that sentence stays; what goes is restatement of the code, repetition and preamble.
- Preserve every `@param` / `@return` / `@throws` / `@see` and meaningful `{@link}` / `{@code}`. Never add a comment where there is none, never split one comment into two, and never drop a comment entirely to shorten it — merge duplicates instead, keeping the one that matches the code.

## Code layout
- `content/entity/characters/<character>/` — per-character Entity/Model/Renderer (byakuren, fairy, magician, maiden, merchant, minamitsu, nazrin, nue, oni, rumia, sakuya, yuyuko); shared youkai base classes in `content/entity/youkai/` (with `impl/` for the per-character facets — base impl, eating, combat, hurt, the anim enums and the GeckoLib rig — and `renderer/` for renderers and render layers); AI in `content/entity/behavior/` (brain/sensor/task/move/combat), with `module/` (per-entity modules) and `visit/` (the visit scheduler) under it.
- `content/attachment/` — player/entity data, one subpackage per feature: `character/` (character data, `CharacterConfig`), `home/` (`core/`, `custom/`, `structure/`, and its `datamap/` records), `party/` (parties: `core/`, `food/`, `item/`), plus `area/`, `gap/`, `doll/`, `glove/`, `index/`, `misc/`, `storage/`.
- `content/rpg/` — quest/dialog/trade system (condition/requirement/action/reward); `core/` holds `DialogConfig` and the codec registry. Actively developed.
- `content/spell/` — danmaku/spell cards. `content/ui/` — menus and screens.

## Lang
- English: generated from the `GLLang` enum (`init/data/GLLang.java`); `GLLang.FOO$BAR` → key `gensokyolegacy.foo.bar`. Output lands in `src/generated/.../lang/{en_us,en_ud}.json`.
- zh_cn is hand-authored, not generated: split per-category JSON under `src/test/resources/gensokyolegacy/lang/zh_cn/<category>.json`, merged into `src/main/resources/assets/gensokyolegacy/lang/zh_cn.json` by running the `organize.ResourceOrganizer` main. Supports `-cartesian` block expansion. After adding zh_cn strings, rerun the organizer.

## Patchouli
- The guide is hand-authored JSON at `src/main/resources/assets/gensokyolegacy/patchouli_books/tools_guide/`; `en_us/` and `zh_cn/` are mirrors — edit both, and keep `category`, `sortnum` and page order identical.
- `patchouli:spotlight` `item`: a single string is fine (`"ns:path"`, `"tag:ns:path"`, `#count`, NBT), but an **array must hold objects** — `{"item": "ns:path"}` or `{"tag": "ns:path"}`. In the 1.20.1 tree a bare string inside an array throws in vanilla `Ingredient.fromJson` and the error discards every entry of the book; 1.21.1 accepts the bare form, so re-check after every merge. Scanner and failure path: `doc/backport/api.md` §17.

## Git
- Two remotes: `base` = upstream `Minecraft-LightLand/GensokyoLegacy`, `origin` = fork `Signifier-Dollhouse`. `main` tracks `base/main` and is the 1.21.1 tree; `backport` is this 1.20.1 tree. Merges go one way only — 1.21.1 → 1.20.1, through `doc/backport/`.
- Feature branches in use: `quest`, `multiplex_worldgen`, `youkaishomecoming`.
- Commit style: short lowercase one-liners ("quest tab", "dialog init").
- Bump version via `mod_version` in `gradle.properties` (scheme like `1.0.8.1+1.20.1`).

## Dependencies
- `l2library` 2.5.7 (`-slim`), `l2serial` 1.2.8, `l2tabs`, `l2screentracker`, `l2modularblock`, `l2itemselector` and `l2harvester` are plain `implementation` deps; `l2damagetracker`, `fast_projectile_api`, `danmaku_api` and TerraBlender are `jarJar(...)`. Versions are in `gradle.properties`; the versions this branch is frozen at, and the 1.21 refactors not ported, are in `doc/backport/libraries.md`.
- 1.21.1-only libraries (`l2core`, `l2menustacker`) have no equivalent here — `compat/l2lib` holds the shims. When bumping a library, confirm the jar exists in `mavenLocal()` or the flatDir `libs/` first.
- Also on the classpath: Registrate `MC1.20-1.3.11`, GeckoLib, Curios, JEI, Patchouli 1.20.1-84, farmers-delight / display-delight, Jade, and `youkaisfeasts` from `libs/` (re-run `tools/stripjarjar.py` after every re-export).

## Vanilla sources (MC 1.20.1 + Forge 47.4.28)
- ForgeGradle decompiles on demand; the mapped jar and its `-sources.jar` land in `build/fg_cache/net/minecraftforge/forge/1.20.1-47.4.28_mapped_official_1.20.1/` or the global `~/.gradle/caches/forge_gradle/minecraft_user_repo/` tree. There are no neoform/moddev artifacts on this branch.
- Forge's own patch sources: `~/.gradle/caches/forge_gradle/maven_downloader/net/minecraftforge/forge/1.20.1-47.4.28/forge-1.20.1-47.4.28-sources.jar`.
- If no sources jar is present, `javap -p` on the mapped jar still gives the signatures.
