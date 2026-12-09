package org.bitwisemadness.dragonminezapotheosis.config;

//? if forge {
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The mod's SERVER configuration - {@code dragonminez_apotheosis-server.toml},
 * one file (charter rule: every piece lands behind config knobs with
 * DEFAULT reproducing the absorbed mods byte-for-byte). The patcher's
 * master switch ({@code patchMode}, issue #14 - identical key, values
 * and default to the twin engine in dragonminez-lore) plus one switch
 * per correction category; values are read live at server start, where
 * the patcher runs. Issues #8/#3/#9 add the boss layer: the gate floor,
 * the datapack toggle, the base-stat variant and its per-boss table.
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

    /** Server key: whether the boss datapack is extracted (default on). */
    public static final String EXTRACT_BOSS_DATAPACK_KEY =
            "extractBossDatapack";

    /** Server key: the boss base-stat variant (default DEFAULT, issue #8). */
    public static final String BOSS_STAT_VARIANT_KEY = "bossStatVariant";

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

    /** Whether the boss datapack is extracted (default on, issues #3/#9). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            EXTRACT_BOSS_DATAPACK =
            SERVER.comment("Issues #3/#9: copy the boss datapack zip from "
                            + "this jar to <world>/datapacks on server "
                            + "start so the rarity pins and the Sparking "
                            + "roster load as a world-level pack "
                            + "(deterministically overriding same-path "
                            + "files any mod jar ships). First boot "
                            + "writes it; the pack loads from the next "
                            + "restart on (1.20.1 reads datapacks while "
                            + "creating the world stem). Off = removes "
                            + "the extracted file, stock behaviour.")
                    .define(EXTRACT_BOSS_DATAPACK_KEY, true);

    /** Which base-stat table the writer applies (default LORE). */
    public static final ForgeConfigSpec.ConfigValue<String>
            BOSS_STAT_VARIANT =
            SERVER.comment("Issue #8 (owner ruling, flip directive after "
                            + "the lore lookup API landed): LORE reads "
                            + "dragonminez-lore's canonical table through "
                            + "its lookup API and falls back to DEFAULT "
                            + "whenever the lore mod is absent or has no "
                            + "value for a boss - the shipped stance now "
                            + "that the table exists. DEFAULT reproduces "
                            + "the absorbed Apothic Stats behaviour - the "
                            + "23 classic TOML bases plus the approved "
                            + "Sparking roster table below. The triples "
                            + "are [health, melee, ki] base values written "
                            + "at entity join under Apotheosis's rarity "
                            + "modifiers - with the #3 pins those steps "
                            + "are x1, so the triple is what you fight at "
                            + "every rarity.")
                    .define(BOSS_STAT_VARIANT_KEY, "LORE",
                            value -> "DEFAULT".equals(value)
                                    || "LORE".equals(value));

    /** The per-boss DEFAULT base triples: id -> [health, melee, ki]. */
    private static final Map<String, List<Double>> BOSS_STAT_DEFAULTS =
            defaultBossStats();

    /** The live config values for the table above (id -> triple). */
    private static final Map<String, ForgeConfigSpec.ConfigValue<List<Double>>>
            BOSS_STAT_VALUES = new LinkedHashMap<>();

    static {
        BOSS_STAT_DEFAULTS.forEach((id, stats) -> BOSS_STAT_VALUES.put(id,
                SERVER.define("bossStats." + id, stats)));
    }

    public static final ForgeConfigSpec SPEC = SERVER.build();

    private ServerConfig() {
    }

    /**
     * The DEFAULT base table (issues #8/#9): the absorbed apothicdmz
     * TOML triples for the 23 classic {@code dragonminez:} bosses, then
     * the owner-approved {@code dmzsparking:} roster triples (canonical
     * mapping health = 0.5 x PL, melee = ki = 0.05 x PL; LORE agrees
     * with DEFAULT for these until W1).
     *
     * @return id -> [health, melee, ki], insertion-ordered
     */
    static Map<String, List<Double>> defaultBossStats() {
        Map<String, List<Double>> table = new LinkedHashMap<>();
        // --- dragonminez: the absorbed Apothic Stats TOML bases. ---
        table.put("dragonminez:saga_raditz", triple(225.0, 11.0, 20.0));
        table.put("dragonminez:saga_nappa", triple(488.0, 30.0, 46.0));
        table.put("dragonminez:saga_vegeta", triple(780.0, 46.0, 69.0));
        table.put("dragonminez:saga_ozaruvegeta",
                triple(1625.0, 91.0, 91.0));
        table.put("dragonminez:saga_ginyu", triple(3536.0, 188.0, 167.0));
        table.put("dragonminez:saga_frieza_first",
                triple(4641.0, 232.0, 214.0));
        table.put("dragonminez:saga_frieza_second",
                triple(6393.0, 364.0, 311.0));
        table.put("dragonminez:saga_frieza_third",
                triple(9393.0, 464.0, 411.0));
        table.put("dragonminez:saga_frieza_base",
                triple(15470.0, 719.0, 625.0));
        table.put("dragonminez:saga_frieza_fp",
                triple(18785.0, 884.0, 750.0));
        table.put("dragonminez:saga_a17", triple(61250.0, 2550.0, 2720.0));
        table.put("dragonminez:saga_a18", triple(52500.0, 2100.0, 1870.0));
        table.put("dragonminez:saga_cell_imperfect",
                triple(54250.0, 2175.0, 1955.0));
        table.put("dragonminez:saga_cell_semiperfect",
                triple(73500.0, 2850.0, 2635.0));
        table.put("dragonminez:saga_cell_perfect",
                triple(108500.0, 4350.0, 3995.0));
        table.put("dragonminez:saga_cell_superperfect",
                triple(143500.0, 5850.0, 5270.0));
        table.put("dragonminez:saga_vegeta_majin",
                triple(168000.0, 7050.0, 6375.0));
        table.put("dragonminez:saga_buufat",
                triple(218750.0, 9150.0, 8330.0));
        table.put("dragonminez:saga_superbuu",
                triple(253750.0, 10650.0, 9690.0));
        table.put("dragonminez:saga_superbuu_gohan",
                triple(306250.0, 12900.0, 11730.0));
        table.put("dragonminez:saga_kidbuu",
                triple(385000.0, 16200.0, 14620.0));
        table.put("dragonminez:saga_broly_lssj",
                triple(647500.0, 27300.0, 24650.0));
        table.put("dragonminez:saga_super_janemba",
                triple(612500.0, 25800.0, 23460.0));
        // --- dmzsparking: the approved #9 roster (issue9, tables). ---
        table.put("dmzsparking:saga_beerus", triple(5.0e21, 5.0e20, 5.0e20));
        table.put("dmzsparking:saga_goku_black",
                triple(4.5e7, 4.5e6, 4.5e6));
        table.put("dmzsparking:saga_goku_black_rose",
                triple(4.75e12, 4.75e11, 4.75e11));
        table.put("dmzsparking:saga_zamasu", triple(3.85e9, 3.85e8, 3.85e8));
        table.put("dmzsparking:saga_zamasu_fused",
                triple(4.75e13, 4.75e12, 4.75e12));
        table.put("dmzsparking:saga_zamasu_mutated",
                triple(6.5e13, 6.5e12, 6.5e12));
        table.put("dmzsparking:saga_rof_golden_frieza",
                triple(5.5e12, 5.5e11, 5.5e11));
        table.put("dmzsparking:saga_hit", triple(5.0e12, 5.0e11, 5.0e11));
        table.put("dmzsparking:saga_tk_toppo",
                triple(2.75e12, 2.75e11, 2.75e11));
        table.put("dmzsparking:saga_tk_toppo_god",
                triple(5.25e12, 5.25e11, 5.25e11));
        table.put("dmzsparking:saga_tk_dyspo",
                triple(2.0e12, 2.0e11, 2.0e11));
        table.put("dmzsparking:saga_jiren", triple(6.0e12, 6.0e11, 6.0e11));
        table.put("dmzsparking:saga_jiren_fp",
                triple(7.0e12, 7.0e11, 7.0e11));
        table.put("dmzsparking:saga_tk_kefla",
                triple(6.0e9, 6.0e8, 6.0e8));
        table.put("dmzsparking:saga_u6_frost",
                triple(1.5e9, 1.5e8, 1.5e8));
        table.put("dmzsparking:saga_u9_bergamo",
                triple(6.0e8, 6.0e7, 6.0e7));
        table.put("dmzsparking:saga_super_broly",
                triple(3.5e13, 3.5e12, 3.5e12));
        table.put("dmzsparking:saga_super_broly_ikari",
                triple(5.6e19, 5.6e18, 5.6e18));
        table.put("dmzsparking:saga_super_broly_giant",
                triple(5.6e19, 5.6e18, 5.6e18));
        table.put("dmzsparking:saga_super_broly_ssj",
                triple(3.5e21, 3.5e20, 3.5e20));
        table.put("dmzsparking:saga_super_broly_lssj",
                triple(5.6e24, 5.6e23, 5.6e23));
        table.put("dmzsparking:saga_super_gamma1",
                triple(4.75e22, 4.75e21, 4.75e21));
        table.put("dmzsparking:saga_super_gamma2",
                triple(4.75e22, 4.75e21, 4.75e21));
        table.put("dmzsparking:saga_super_cell_max",
                triple(6.0e24, 6.0e23, 6.0e23));
        table.put("dmzsparking:saga_u6_cabba",
                triple(4.5e7, 4.5e6, 4.5e6));
        table.put("dmzsparking:saga_u6_magetta",
                triple(1.7e9, 1.7e8, 1.7e8));
        table.put("dmzsparking:saga_u6_botamo",
                triple(1.25e7, 1.25e6, 1.25e6));
        table.put("dmzsparking:saga_u9_basil",
                triple(4.32e7, 4.32e6, 4.32e6));
        table.put("dmzsparking:saga_u9_lavender",
                triple(4.32e7, 4.32e6, 4.32e6));
        table.put("dmzsparking:saga_tk_caulifla",
                triple(4.65e7, 4.65e6, 4.65e6));
        table.put("dmzsparking:saga_tk_kale",
                triple(1.5e7, 1.5e6, 1.5e6));
        table.put("dmzsparking:saga_u11_kahseral",
                triple(6.0e4, 6.0e3, 6.0e3));
        return table;
    }

    private static List<Double> triple(double health, double melee,
            double ki) {
        return List.of(health, melee, ki);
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

    /** Whether the boss datapack is extracted right now (issues #3/#9). */
    public static boolean extractBossDatapack() {
        return EXTRACT_BOSS_DATAPACK.get();
    }

    /** The base-stat variant right now (DEFAULT or LORE, issue #8). */
    public static String bossStatVariant() {
        return BOSS_STAT_VARIANT.get();
    }

    /**
     * The configured base triple for a boss id, or null when the id has
     * no entry (the writer then leaves the entity alone).
     *
     * @param id the boss entity id ({@code namespace:path})
     * @return [health, melee, ki] or null
     */
    public static List<Double> bossStat(String id) {
        ForgeConfigSpec.ConfigValue<List<Double>> value =
                BOSS_STAT_VALUES.get(id);
        return value == null ? null : value.get();
    }
}
//?}
