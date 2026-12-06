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

Everything will live in one file, `dragonminez_apotheosis-server.toml` (a
SERVER config, so it travels with the world save): a switch per feature
group plus the values each group applies. Details grow with the
implementation and are documented here as they land.

## Credits

- Built on [Minecraft Forge](https://files.minecraftforge.net/).
- [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis) by Shadows_of_Fire.
- [Apothic Attributes](https://www.curseforge.com/minecraft/mc-mods/apothic-attributes) (AttributesLib).

## License

GNU Lesser General Public License v2.1 - see [`LICENSE`](LICENSE).
