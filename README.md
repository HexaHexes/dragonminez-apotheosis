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
- **Affixes and gems** - the content the absorbed mods shipped, with its
  assets, carried as this mod's data.
- **Module tuning** - Apotheosis's configs (enchantment caps, adventure
  rates, spawner rules) corrected through the same idempotent,
  backup-first config patching the family uses.

## Status

In development - the absorption work is tracked in this repository's
issues. `DMZ Apothic & Vanilla Scaling` and `DragonMine Z: Apothic Stats`
are replaced piece by piece; until a piece lands, the original mod still
provides it.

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
| `extractBossDatapack` | `true` | Copy the datapack zip from this jar to `<world>/datapacks` on server start (issues #3/#9, plus the #12 D6 affix/gem overrides below): the rarity pins, the 32-id Sparking roster and the converted health rows load as a world-level pack that deterministically overrides same-path files any mod jar ships. First boot writes it; the pack loads from the next restart on (1.20.1 reads datapacks while creating the world stem). Off = removes the extracted file, stock behaviour (both health rows return to stock Apotheosis). |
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

### The flat-to-relative health rows (apotheosis#12, ruling D6)

The first slice of the flat-to-relative pivot (issue #12) ships as data:
the two Tier-1 `generic.max_health` rows - the `armor/attribute/blessed`
affix and the `gems/core/brawlers` core-armor bonus - stop adding a fixed
number of hearts and become `MULTIPLY_BASE` on the **stock `warlord`
ladder** (`.05/.10/.15/.20/.25/.30`), so the bonus scales
`(20 + VIT + all gear flats)` for as long as the gear does, instead of a
one-time flat. The owner rejected the share-preserving `pct = flat/200`
form for these two rows as a fresh-game nerf (blessed common would drop
from ~6.9 % of a 29-HP pool to 1 %); the warlord snap lands at 5 % there
and matches the ladder the stock relative-health gem already uses.

Both files ride the same world-level zip as the boss files (sources in
`src/bosspack/data/apotheosis/...`), so the pack deterministically beats
the Apotheosis jar and `extractBossDatapack` stays the one knob for the
whole pack - off returns both rows to stock Apotheosis. Every other #12
row waits on its own seam (D1 elemental, D2 attack, D3+D4 armor and
toughness → apotheosis#27, D7 knockback, D8 pierce/shred liveness), and
the structural test pins the blast radius: exactly these two overrides
ship, and every untouched row of `brawlers` is asserted against its stock
Apotheosis 7.4.8 value.

## Credits

- Built on [Minecraft Forge](https://files.minecraftforge.net/).
- [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis) by Shadows_of_Fire.
- [Apothic Attributes](https://www.curseforge.com/minecraft/mc-mods/apothic-attributes) (AttributesLib).

## License

GNU Lesser General Public License v2.1 - see [`LICENSE`](LICENSE).
