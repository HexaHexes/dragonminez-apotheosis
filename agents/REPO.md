# Repo rules - dragonminez-apotheosis

Repo-specific rules and notes. The org-wide `AGENTS.md` beside this file is
maintained in [`neoforge-mod-template`](https://github.com/HexaHexes/neoforge-mod-template)
and pulled in verbatim - **never hand-edit it.** Everything in this file is this
repo's own and is edited freely; keep it aligned with the org rules rather than
restating them.

**Repo:** `HexaHexes/dragonminez-apotheosis` - **Mod ID:** `dragonminez_apotheosis` - **Branch:** `forge-1.20.1` (the loader line; this is the default branch - no `main`)
**Platform:** Minecraft 1.20.1 / Forge 47.4.18 / JDK 17 toolchain (Gradle runs on 21) - **Jar:** `build/libs/dragonminez_apotheosis-forge-1.20.1-<version>.jar`

Apotheosis-side companion for the Dragon Ball pack: it absorbs the
functionality of `DMZ Apothic & Vanilla Scaling` (dmzscaling) and
`DragonMine Z: Apothic Stats` (apothicdmz) - the Apotheosis boss layer
(stat sources, roster filter, boss definitions), the attribute bridge
(external attribute modifiers -> DragonMine Z stat bonuses), the affix
and gem content, and Apotheosis module tuning - all behind this mod's own
config knobs. It is deliberately a **separate mod** from
`dragonminez-lore` (the patcher/datapack/scaling core): Apotheosis
dependencies, mixins and Apotheosis-release churn must never destabilise
that core.

**Dependencies**
- Required: Minecraft 1.20.1, Forge 47.x, DragonMine Z 2.2+ (`maven.modrinth:dragonminez`), Apotheosis 7.4+ (`maven.modrinth:apotheosis`). All mandatory in the forge `mods.toml` - the mod has nothing to do without them - but the jar never embeds them (`modCompileOnly` only).
- Optional: Apothic Attributes (`maven.modrinth:apothic-attributes`), curios (`maven.modrinth:curios`) - the bridge's secondary surfaces.

**Pin discipline:** DMZ pins to Modrinth version id `GTkzwpju` (1.20.1-2.2.1, the DBA pack build). Apotheosis pins to `tT3CLYvK` (1.20.1-7.4.8). Apothic Attributes pins to `fwL9CWGd` (1.20.1-1.3.7). DMZ Sparking pins to Curse file `9657085` (1.5.1) for the GameTest graph. Change pins together with `dragonminez-lore` where they overlap (DMZ, Sparking, curios, geckolib, terrablender).

**Test:** two harnesses (apotheosis#35) - `./gradlew :1.21.1-neoforge:runGameTestServer` runs `SmokeGameTests` (1 smoke test: this mod + the required graph loaded) and `./gradlew :1.20.1-forge:runGameTestServer` runs `PoisePoolGameTests` (1 pin: the forge-gated `PoisePoolMixin` completes the MAX_POISE percent across the whole poise pool; it dies on apotheosis#33's reverted `cancellable` flag). Each node's `expectedTests = 1` lives in that node's build script and must match its `@GameTest` count. The forge run stages the pack graph through `modRuntimeOnly` (MDG puts them on the run classpath, where FML discovers them; not transitive, so DMZ's three mandatory dependencies are listed explicitly) and scopes `forge.enabledGameTestNamespaces` to this mod, because the staged pack graph's own gametests must not join the count. The neoforge run has no namespace scoping and stages only Apotheosis's own graph - keep every `modRuntimeOnly` / `gameTestServerAdditionalRuntimeClasspath` closure intentional, a stray dependency test would fail the run.

**Gotchas**
- **This repo is the template's stonecutter multi-loader tree on the 1.20.1-forge node** (`.sc_active_version`, `versions/1.20.1-forge/`, `build.forge.gradle` with ModDevGradle LegacyForge). Loader-specific build wiring lives in `build.<loader>.gradle`; shared identity lives in `gradle.properties`.
- **The power-level table is shared canon**: `dragonminez-lore` ships the canonical power-level table (W1 of its mob-balance epic); this mod reads it off the shared classpath (soft dependency) or keeps its boss-slice copy - never let the two drift without a ruling.
- **Mixins are coming** (the absorbed boss filter mixes into Apotheosis classes): forge 1.20.1 production jars are SRG-reobfuscated, so mixins here need the annotation processor and refmap wiring - see `docs/mixin-rules.md` before the first mixin lands.
- **The config patching must stay idempotent and backup-first**: this mod rewrites files another mod owns and regenerates; never overwrite without a `.bak`, never touch a key it does not correct, and re-apply on every start so Apotheosis updates cannot silently revert the lore values.
- **Client assets ship deliberately** (gem models, lang): pack players run the same pack, and `displayTest = IGNORE_SERVER_VERSION` keeps the mod server-authoritative for anyone else.
