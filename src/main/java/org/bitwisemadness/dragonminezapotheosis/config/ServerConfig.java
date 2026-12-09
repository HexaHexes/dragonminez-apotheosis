package org.bitwisemadness.dragonminezapotheosis.config;

//? if forge {
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The mod's SERVER configuration - {@code dragonminez_apotheosis-server.toml},
 * one file (charter rule: every piece lands behind config knobs with
 * DEFAULT reproducing the absorbed mods byte-for-byte). The patcher's
 * master switch ({@code patchMode}, issue #14 - identical key, values
 * and default to the twin engine in dragonminez-lore) plus one switch
 * per correction category; values are read live at server start, where
 * the patcher runs.
 */
public final class ServerConfig {

    /** Server key: the patcher's run mode (default always). */
    public static final String PATCH_MODE_KEY = "patchMode";

    /** Server key: whether the stale enchanting entries are deleted (default on). */
    public static final String PATCH_STALE_ENCHANT_ENTRIES_KEY =
            "patchStaleEnchantEntries";

    /** Server key: whether the orphan config files are deleted (default on). */
    public static final String PATCH_ORPHAN_CONFIGS_KEY = "patchOrphanConfigs";

    /** Server key: the natural boss BP floor (default 500, issue #8). */
    public static final String MIN_BOSS_POWER_KEY = "minBossPower";

    private static final ForgeConfigSpec.Builder SERVER =
            new ForgeConfigSpec.Builder();

    /** How the patcher runs: always / once / off (default always). */
    public static final ForgeConfigSpec.ConfigValue<String> PATCH_MODE =
            SERVER.comment("How this mod's corrections run (issue #14, "
                            + "same design as dragonminez-lore): ALWAYS "
                            + "re-applies them to the source mods' config "
                            + "files on every server start (idempotent, "
                            + "backup-first); ONCE runs one full pass and "
                            + "then rewrites this key to off - re-set it to "
                            + "once to run again; off never touches the "
                            + "source configs.")
                    .define(PATCH_MODE_KEY, PatchMode.ALWAYS,
                            PatchMode::isValidValue);

    /** Whether the 21 stale enchanting entries are deleted (default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            PATCH_STALE_ENCHANT_ENTRIES =
            SERVER.comment("Issue #5 (ruling C): delete the 21 entries in "
                            + "config/apotheosis/enchantments.cfg that name "
                            + "uninstalled mods (create, biomancy, "
                            + "supplementaries, mynethersdelight, tacz_eo, "
                            + "apotheosis_modern_ragnarok). The other 79 "
                            + "entries - including the pack's tuned "
                            + "sweeping 8/3 - are never touched. Off = the "
                            + "stock file.")
                    .define(PATCH_STALE_ENCHANT_ENTRIES_KEY, true);

    /** Whether the two orphan config files are deleted (default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            PATCH_ORPHAN_CONFIGS =
            SERVER.comment("Issue #6 (ruling D): delete "
                            + "config/apothic_extensions-client.toml and "
                            + "config/apothic_filter_compat-common.toml - "
                            + "no jar declares those mod ids and neither "
                            + "appears in the log. Each is backed up once "
                            + "before removal; re-install the mods later "
                            + "if they return. Off = leave the files.")
                    .define(PATCH_ORPHAN_CONFIGS_KEY, true);

    /** The natural boss BP floor (default 500; 0 = gate off, issue #8). */
    public static final ForgeConfigSpec.IntValue MIN_BOSS_POWER =
            SERVER.comment("Issue #8 (owner ruling): natural DMZ/Sparking "
                            + "bosses only form when the nearest player's "
                            + "battle power reaches this - the freshness "
                            + "floor (500 = raditz parity under shipped "
                            + "stats, opening at ~108-113 stat points). "
                            + "Vanilla Apotheosis bosses, spawners, "
                            + "quests and commands are never gated. LORE "
                            + "preset: 1500 (exact Raditz-PL parity once "
                            + "W1's LORE stats land). 0 = gate off "
                            + "(stock).")
                    .defineInRange(MIN_BOSS_POWER_KEY, 500, 0,
                            Integer.MAX_VALUE);

    public static final ForgeConfigSpec SPEC = SERVER.build();

    private ServerConfig() {
    }

    /** The patcher's run mode right now (live read, default always). */
    public static String patchMode() {
        return PATCH_MODE.get();
    }

    /** The once-flip: rewrites the run mode to off (autosaved to disk). */
    public static void setPatchModeOff() {
        PATCH_MODE.set(PatchMode.OFF);
    }

    /** Whether the stale enchanting entries are deleted right now. */
    public static boolean patchStaleEnchantEntries() {
        return PATCH_STALE_ENCHANT_ENTRIES.get();
    }

    /** Whether the orphan configs are deleted right now. */
    public static boolean patchOrphanConfigs() {
        return PATCH_ORPHAN_CONFIGS.get();
    }

    /** The natural boss BP floor right now (0 = gate off, issue #8). */
    public static int minBossPower() {
        return MIN_BOSS_POWER.get();
    }
}
//?}
