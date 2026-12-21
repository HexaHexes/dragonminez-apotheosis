# DragonMine Z: Apotheosis Support

DragonMine Z: Apotheosis Support is the Apotheosis-side companion for the
Dragon Ball pack: it carries everything Apotheosis-facing for the pack's
lore accuracy - the boss layer (stat sources, roster filtering, the
Apotheosis-side definitions), the attribute bridge that converts external
attribute modifiers into DragonMine Z stat bonuses, the affix and gem
content, and the tuning of Apotheosis's modules - as this mod's own
implementations behind config knobs.

It exists as its own mod so the Apotheosis surface (including the mixins
and the release churn that follows Apotheosis updates) stays isolated
from the config-patcher core in `dragonminez-lore`. Everything this mod
changes is exposed as a tuning knob in its own server config, and no
value is applied without a setting behind it.

## What it does

The absorption is in progress; each piece lands behind its own issue:

- **Boss layer** - one canonical stat table drives the boss sources that
  `DragonMine Z: Apothic Stats` and `DMZ Apothic & Vanilla Scaling` used
  to split between them, plus the Apotheosis roster filter (DMZ-namespace
  bosses only, vanilla Apotheosis minibosses disabled).
- **Attribute bridge** - external attribute modifiers (Apotheosis,
  Apothic Attributes) converted into DragonMine Z stat bonuses, including
  the ki/stamina bridge attributes.
- **Affixes and gems** - our own set for the DMZ stats (issue #15): 76
  affixes and 19 gems under this mod's namespace, carried as data. The
  gems also ship their display names and item models as client assets
  (issue #36) - every model points `layer0` at a stock Apotheosis gem
  sprite, so the set renders without any art being authored here.
- **Config hygiene** - the same idempotent, backup-first config patching
  the family uses, applied only to stale enchanting entries and orphan
  configs (issues #5 and #6). Gameplay rates and recipes are never
  retuned - see the scope ruling under issue #4 below.

## Status

The **absorption is complete** (issue #2): every piece landed behind
its own knob, both absorbed mods - `DMZ Apothic & Vanilla Scaling` and
`DragonMine Z: Apothic Stats` - are dropped from the pack (server and
client instances verified 2026-12-18, no jar under either name), and
the production server boots clean with neither present. Each module's
tuned/stock/off decision is recorded on its issue and summarised in
the posture sections below. New work continues behind this
repository's open issues.

## Configuration

Everything lives in one file, `dragonminez_apotheosis-server.toml` (a
SERVER config, so it travels with the world save): the master switch
below sits first, then one switch per correction category. Every knob
starts at its shipped stance, and no value is applied without a setting
behind it.

| Knob | Default | Meaning |
| --- | --- | --- |
| `patchMode` | `always` | How the patcher runs (issue #14, same design as dragonminez-lore): `always` re-applies the corrections to the source mods' config files on every server start (idempotent, backup-first); `once` runs one full pass and then rewrites itself to `off` - re-set it to `once` to run again; `off` never touches the source configs. |
| `patchStaleEnchantEntries` | `true` | Delete the 21 entries in `config/apotheosis/enchantments.cfg` that name uninstalled mods (`create`, `biomancy`, `supplementaries`, `mynethersdelight`, `tacz_eo`, `apotheosis_modern_ragnarok`). The other 79 entries - including the pack's tuned sweeping 8/3 - are never touched. Off = the stock file. |
| `patchOrphanConfigs` | `true` | Delete `config/apothic_extensions-client.toml` and `config/apothic_filter_compat-common.toml` - no jar declares those mod ids and neither appears in the log. Each is backed up once before removal. Off = leave the files. |
| `bossGateRatio` | `0.5` | Per-boss freshness gate (apotheosis#3 Q3, option A): natural DMZ/Sparking boss rolls and natural miniboss conversions only proceed when the **nearest** player's battle power reaches this fraction of the boss's own canonical PL — weak bosses open early, Beerus-tier stays gated to endgame; `0.5` on Raditz (PL 1500) reproduces the old flat `minBossPower = 500`. Ids with no canonical PL are never gated; `0` = gate off. |
| `restrictBossesToDmz` | `true` | Absorbed roster filter, re-homed (apotheosis#3 Q4): removes non-allowed Apotheosis bosses (vanilla zombies, skeletons, vindicators, witches, blazes, endermen, …) from conversion — only `allowedBossNamespaces` (and the preserved dimensions) become bosses. |
| `allowedBossNamespaces` | `["dragonminez", "dmzultra", "dmzrevamp", "dmzsparking"]` | Entity namespaces always kept as bosses and minibosses when `restrictBossesToDmz` is on (absorbed default). |
| `keepTwilightForestBosses` | `true` | Preserve the native bosses of `preservedBossDimensions` (absorbed default). |
| `preservedBossDimensions` | `["twilightforest:twilight_forest"]` | Dimension ids whose native bosses survive the roster filter (absorbed default). |
| `disableVanillaApotheosisMinibosses` | `true` | Block non-DMZ Apotheosis minibosses (Craig, Undead Knight, Honeyed Archer, Fast Enderman, Withering Archer) outside the preserved dimensions, on the miniboss path (absorbed default). |
| `enableExtraDmzOverworldBosses` | `true` | The 10 bundled overworld extra bosses: Bandit, Red Ribbon Soldier, Robots 1-3, Evil Clones ×5 (absorbed default). |
| `enableExtraDmzNamekBosses` | `true` | The 8 bundled Namek extra bosses in `dragonminez:namek` (absorbed default). |
| `enableExtraDmzNetherAndDemonBosses` | `true` | The 4 bundled Nether/Demon extra bosses (absorbed default). |
| `enableExtraDmzEndAndOtherworldBosses` | `true` | The 4 bundled End/Otherworld extra bosses (absorbed default). |
| `extractBossDatapack` | `true` | Copy the datapack zip from this jar to `<world>/datapacks` on server start (issues #3/#9, plus the #15 affix and gem set below): the rarity pins, the 32-id Sparking roster and this mod's own affix/gem rows load as a world-level pack that deterministically overrides same-path files any mod jar ships. First boot writes it; the pack loads from the next restart on (1.20.1 reads datapacks while creating the world stem). Off = removes the extracted file, stock behaviour (the set and any stock overrides disappear with it). |
| `bossStatVariant` | `LORE` | Which base-stat table the join-time writer applies (issue #8, flipped to LORE once the lore lookup API shipped): `LORE` = dragonminez-lore's canonical table through its lookup API, falling back to `DEFAULT` whenever the lore mod is absent or has no value for a boss; `DEFAULT` = the absorbed 23 Apothic Stats TOML bases + the approved Sparking roster. The per-boss `[health, melee, ki]` triples live under `bossStats.<id>` in the same file. |

The patcher runs on every server start under `always` (after the source
mods have written their configs), backed up before the first change to
any file and byte-stable on the second pass - the same engine contract
as the twin `dragonminez-lore` patcher.

The boss gate rides a mixin on Apotheosis's two conversion paths
(`BossEvents.naturalBosses` and `BossEvents.minibosses`), injected at
HEAD: cancelling aborts the whole conversion - no boss, no DENY on
the original spawn, no cooldown - so the natural mob proceeds exactly as
stock and the next eligible roll can succeed once the gate opens. The
natural path only ever sees natural/chunk-generation spawns
(spawners, quests and commands never reach it), and the miniboss path
is scoped to the same spawn types so spawner/command conversions stay
stock; the **nearest** player within 64 blocks decides, and a player
without DMZ stats reads as BP 0 (gate closed). The gate reads the
boss's own canonical PL (`bossGateRatio`), and the re-homed roster
filter and the four extra-boss group toggles decide *which* ids may
convert at all. The frieza-tail weight balance stays the flagged
follow-up, not this knob.

The boss layer ships as its own datapack: the `bossPackZip` task builds
`src/bosspack` into the jar and the extractor copies it out per
`extractBossDatapack`. It carries 49 classic entries (`dmz/` and
`dmz_extra/`, re-authored from the absorbed jars with health/attack/ki
rarity steps zeroed per #3 - so the base table is what you fight at
every rarity - while speed, knockback, effects and enchantments stay as
the boss-feel layer) and the 32 approved `dmzsparking:` roster files in
the apothicdmz style (#9). Base stats land at entity join through
`BossStatWriter` at `HIGHEST` (the absorbed apothicdmz pass:
Apotheosis present, server side, not a DMZ quest copy, one-shot guard
tag), with `bossStatVariant` selecting the table; rarity modifiers
compose on top, and with the pins they are x1.

### The stat layering (apotheosis#3, decision 3)

**Base (the lore table) → rarity steps/affixes (the boss-feel layer, HP/ATK/KI pinned x1) → final.** There is no global multiplier layer: `apotheosis_balance` is removed (owner ruling — the pack rebalances affixes and gems itself; all 61 of its attribute keys and 4 globals were 1.0, so the removal is numerically a no-op). The `bossStats` table is the **generated mirror** of the LORE source: `BossStatWriter.mirrorDefaultTable` regenerates every spec row at server start under `patchMode != off`, so `DEFAULT == LORE` byte-for-byte, and the second boot writes nothing. The table carries the canonical armor/toughness/speed axis at `-1.0` (entity default — no canon armor numbers exist, so none are invented; rarity armor steps remain part of the feel layer). Acceptance is split by classpath: the structural test here pins the roster (81 bosspack ids), the rarity pins and the mirror's shape; value equality with the live lore table is pinned on that side (`BossStatLookupTest`) and proven in production by the mirror's own boot log.

### The affix and gem set (apotheosis#15)

The pack ships this mod's own affix and gem content under the
`dragonminez_apotheosis` namespace - **76 affixes** (19 stats x 4 armor
slots) and **19 gems** (one per stat, four slot-gated bonuses each) -
plus exactly three stock Apotheosis overrides: the #12 D2 conversion,
where `murderous`, `violent` and ballast's two attack rows ride
`dragonminez_apotheosis:strength_pct` `MULTIPLY_BASE` at the
divisor-71 ladder (every term is the stock flat over 71, four decimals
- the research's published 13 % / 9.5 % / 18 % / 14 % anchors
reproduce exactly). The #12 D6 rows (`blessed`, `brawlers`) are retired
and ship nowhere. One row exists per main stat (the six bridge
attributes), per sub stat (DMZ's own attribute-backed values) and per
regen (the three regen bridges), so gear speaks to every DMZ surface
the owner listed.

Every value follows the owner-approved ladder (issue #15): per-rarity
**2/4/6/8/10/12 %** `MULTIPLY_BASE` (common to ancient) scaled by the
slot profile **helmet 1.0 / chestplate 1.4 / leggings 1.2 / boots 0.8**,
with the three regen ladders at **half strength** - a chest ancient main
roll is 12 % x 1.4 = 16.8 %, a boots common regen roll 1 % x 0.8 =
0.8 %. Affixes pin one armor slot each (Apotheosis values are
per-rarity only, so per-slot magnitude needs one id per slot); each gem
carries four `gem_class`-gated bonuses, one per slot, on the same
ladders.

All of it rides the same world-level zip as the boss files (sources
under `src/bosspack/`), so `extractBossDatapack` stays the one knob for
the whole pack. The structural tests pin the blast radius: exactly 95
files in our namespace, exactly the three approved stock overrides
(`murderous`, `violent`, `ballast`), and every ladder - own or
overridden - asserted value by value, so drift in either direction
fails the suite.

### The module posture (issues #5 and #6)

Everything is stock Apotheosis unless a knob or the tables below say
otherwise - each non-default stance is an owner decision recorded on
its issue, and both cleanups ride their patcher knobs.

**Enchanting (#5)** - the 100-entry cap table ships with one tuned
value:

| Item | Stance |
| --- | --- |
| `minecraft:sweeping` 8/3 | **Kept** - the single tuned value in the file (Apotheosis default 5/0); DMZ's own combo system makes vanilla sweep harmless either way. |
| `minecraft:protection` 8/4 | **Kept** - DMZ re-reads vanilla Protection and clamps total DR at 0.93 (DEF base cap 0.88), so full L8 vs L4 is +1.2pp: not a balance lever. |
| Damage enchants (`sharpness` 9, `smite`/`bane_of_arthropods`/`impaling` 10) | **Stock kept** - DMZ's melee damage is STR-derived and never reads `generic.attack_damage`, but the vanilla hit amount above the unarmed 1.0 baseline (weapon base, crit, `EnchantmentHelper.getDamageBonus`) is retained flat on top of it (`CombatEvent`: `melee + max(0, amount - 1)`). The bonus is flat while DMZ melee scales with STR: early-game relevant, negligible at endgame magnitudes. |
| `looting`/`fortune` 8/3 | **Kept** - rides the existing LightmansCurrency tables unchanged. |
| `money_mending` 1/1 + `coin_magnet` 8/3 | **Kept** - a durability sink (1 copper/point + 4 coins/level vs `infinity`) and pickup radius only; no currency creation. |
| `dragonminez:*` (9 entries) | **Kept** - coefficients re-verified; the registry holds exactly 9. |
| 21 stale entries (`create`, `biomancy`, `supplementaries`, `mynethersdelight`, `tacz_eo`, `apotheosis_modern_ragnarok`) | **Deleted** by `patchStaleEnchantEntries` - the other 79 entries stand; off = the stock 100-entry file. |
| Shelf stats (`enchanting_stats`) | **Stock** - no pack override ships; the jar's 29 files are the effective values. |
| Potion-charm enchanting at eterna 50 | **Accepted** - the absolute eterna ceiling (draconic_endshelf only) = endgame-only charms. |

**Modules and companions (#6):**

| Item | Stance |
| --- | --- |
| Spawner module | **Stock** - the 26 modifier recipes take no mob inputs; `spawn_eggs."Banned Mobs"` stays empty (egg-to-spawner accepted as a feature); rogue spawners use vanilla mobs only; silk 1/100 stock. |
| AFK-farm recipes (`no_ai`, `ignore_players`, `redstone_control`) | **Kept stock**. |
| Potion charms | **Kept** - curios-restricted, extended list `night_vision` + `health_boost`; `health_boost` accepted as a one-slot luxury (recorded as a known second max-HP lever outside DMZ vitality). |
| Gateway (`boss_gate_small`) | **Off** - ships `forge:false`; the only gateway in any jar. |
| Village / Garden / Chronicle | **Off** - keep off unless a lore reason appears. |
| Gem bags | **Kept** - the artifact tier is inert without ApotheoticAdditions (cosmetic, no balance leak). |
| `apotheosis_balance` | **Removed** (owner ruling, apotheosis#3) - every value was 1.0, so the removal is a numeric no-op. |
| Companions | **Kept**: Apothic Attributes, apothicdmz, dmzscaling, apothic_category_compat, apothic_materials, apothic_tooltip_cleanup, apothsb, easyapothcompat, apotheosis_bags, curios, easyanvils/easymagic - per-mod rationale on issue #6. |
| Orphan configs (`apothic_extensions-client.toml`, `apothic_filter_compat-common.toml`) | **Deleted** by `patchOrphanConfigs` - no jar declares those mod ids and neither appears in the log; re-install the mods if they return. |

### The adventure economy (issue #4)

Scope ruling (owner, 2026-12-18): **this pack ships only affixes, gems
and bosses.** The bosspack zip is exactly that surface - 78 affixes, 20
gems, 81 boss rows - and carries no recipes, rarities, loot tables or
economy rows. Everything Apotheosis-economic therefore stays stock:

| Layer | Stance |
| --- | --- |
| Drop rates (affix 0.075, gem 0.045, boss +0.33, spawner value 0.11, chest loot rules) | **Stock** - no rate override ships; the loop stays early/mid-game income. |
| Rarity weights (400/320/150/90/40/0) and `quality` | **Stock** - the optional mythic 40→60 bump declined with the scope ruling; `quality` frozen as a combat stat. |
| Sinks (reforging XP ladder, sigil crafts, socketing at 1 sigil/socket cap 3, gem cutting, salvaging, the 5:1 material ladder) | **Stock** - no recipe override ships; the 2026-12-08 socket/enhancement adjustments are superseded by the scope ruling. |
| Yen integration | **Gear-only, formal** (apotheosis#4, S-8) - zero `apotheosis:` entries in the yen price table and zero Apotheosis rows in Lightman's coin lists, deliberately: this loop pays and is paid in gear, never coins. |
| Gateway (`boss_gate_small`) | **Documented-disabled** (Option B) - ships `forge:false`, and Gateways-to-Eternity is not installed, so no JSON could ever go live; no dependency will be added. |

The full sinks/sources mapping (24-row decision table, all KEEP) is
recorded on issue #4's research comments; none of its numbers ship
because none of its rows are in scope.

## Credits

- Built on [Minecraft Forge](https://files.minecraftforge.net/).
- [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis) by Shadows_of_Fire.
- [Apothic Attributes](https://www.curseforge.com/minecraft/mc-mods/apothic-attributes) (AttributesLib).

## License

GNU Lesser General Public License v2.1 - see [`LICENSE`](LICENSE).
