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

    /** Server key: the per-boss PL gate ratio (default 0.5, apotheosis#3 Q3). */
    public static final String BOSS_GATE_RATIO_KEY = "bossGateRatio";

    /** Server key: restrict Apotheosis bosses to the allowed namespaces (default on). */
    public static final String RESTRICT_BOSSES_TO_DMZ_KEY =
            "restrictBossesToDmz";

    /** Server key: namespaces always kept as bosses/minibosses. */
    public static final String ALLOWED_BOSS_NAMESPACES_KEY =
            "allowedBossNamespaces";

    /** Server key: keep the preserved dimensions' native bosses (default on). */
    public static final String KEEP_TWILIGHT_FOREST_BOSSES_KEY =
            "keepTwilightForestBosses";

    /** Server key: dimensions whose native bosses are preserved. */
    public static final String PRESERVED_BOSS_DIMENSIONS_KEY =
            "preservedBossDimensions";

    /** Server key: block non-DMZ Apotheosis minibosses (default on). */
    public static final String DISABLE_VANILLA_APOTHEOSIS_MINIBOSSES_KEY =
            "disableVanillaApotheosisMinibosses";

    /** Server key: the 10 bundled overworld extra bosses (default on). */
    public static final String ENABLE_EXTRA_DMZ_OVERWORLD_BOSSES_KEY =
            "enableExtraDmzOverworldBosses";

    /** Server key: the 8 bundled Namek extra bosses (default on). */
    public static final String ENABLE_EXTRA_DMZ_NAMEK_BOSSES_KEY =
            "enableExtraDmzNamekBosses";

    /** Server key: the 4 bundled Nether/Demon extra bosses (default on). */
    public static final String ENABLE_EXTRA_DMZ_NETHER_AND_DEMON_BOSSES_KEY =
            "enableExtraDmzNetherAndDemonBosses";

    /** Server key: the 4 bundled End/Otherworld extra bosses (default on). */
    public static final String ENABLE_EXTRA_DMZ_END_AND_OTHERWORLD_BOSSES_KEY =
            "enableExtraDmzEndAndOtherworldBosses";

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

    /** The per-boss PL gate ratio (default 0.5; 0 = off, apotheosis#3 Q3). */
    public static final ForgeConfigSpec.DoubleValue BOSS_GATE_RATIO =
            SERVER.comment("Owner ruling (apotheosis#3 Q3, option A): a "
                            + "natural DMZ/Sparking boss only forms when "
                            + "the nearest player's battle power reaches "
                            + "this fraction of the boss's own canonical "
                            + "PL - per-boss by construction (weak bosses "
                            + "open early, Beerus-tier stays gated to "
                            + "endgame). 0.5 = bosses up to ~2x your BP; "
                            + "0.5 on Raditz (PL 1500) reproduces the old "
                            + "flat 500 floor. 0 = gate off (stock). "
                            + "Ids with no canonical PL are never gated.")
                    .defineInRange(BOSS_GATE_RATIO_KEY, 0.5D, 0.0D, 1.0D);

    /** The absorbed roster filter: restrict bosses to allowed namespaces (default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            RESTRICT_BOSSES_TO_DMZ =
            SERVER.comment("Re-homed absorbed roster filter (apotheosis#3 "
                            + "Q4): when true, removes non-allowed "
                            + "Apotheosis bosses (vanilla zombies, "
                            + "skeletons, vindicators, witches, blazes, "
                            + "endermen, etc.) from conversion - only "
                            + "allowedBossNamespaces (and preserved "
                            + "dimensions) become bosses.")
                    .define(RESTRICT_BOSSES_TO_DMZ_KEY, true);

    /** Namespaces always kept as bosses/minibosses (absorbed default). */
    public static final ForgeConfigSpec.ConfigValue<
            java.util.List<? extends String>> ALLOWED_BOSS_NAMESPACES =
            SERVER.comment("Entity namespaces always kept as Apotheosis "
                            + "bosses and minibosses when "
                            + "restrictBossesToDmz is true (absorbed "
                            + "default).")
                    .defineList(ALLOWED_BOSS_NAMESPACES_KEY,
                            java.util.List.of("dragonminez", "dmzultra",
                                    "dmzrevamp", "dmzsparking"),
                            value -> value instanceof String);

    /** Keep the preserved dimensions' native bosses (absorbed default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            KEEP_TWILIGHT_FOREST_BOSSES =
            SERVER.comment("When true, preserves dimension-specific "
                            + "Apotheosis bosses inside "
                            + "preservedBossDimensions (absorbed "
                            + "default).")
                    .define(KEEP_TWILIGHT_FOREST_BOSSES_KEY, true);

    /** Dimensions whose native bosses are preserved (absorbed default). */
    public static final ForgeConfigSpec.ConfigValue<
            java.util.List<? extends String>> PRESERVED_BOSS_DIMENSIONS =
            SERVER.comment("Dimension IDs whose native Apotheosis bosses "
                            + "and minibosses are preserved when "
                            + "keepTwilightForestBosses is true "
                            + "(absorbed default).")
                    .defineList(PRESERVED_BOSS_DIMENSIONS_KEY,
                            java.util.List.of(
                                    "twilightforest:twilight_forest"),
                            value -> value instanceof String);

    /** Block non-DMZ Apotheosis minibosses (absorbed default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            DISABLE_VANILLA_APOTHEOSIS_MINIBOSSES =
            SERVER.comment("When true, prevents non-DMZ Apotheosis "
                            + "minibosses (Craig, Undead Knight, Honeyed "
                            + "Archer, Fast Enderman, Withering Archer) "
                            + "from loading or spawning outside "
                            + "preservedBossDimensions (absorbed "
                            + "default).")
                    .define(DISABLE_VANILLA_APOTHEOSIS_MINIBOSSES_KEY,
                            true);

    /** The 10 bundled overworld extra bosses (absorbed default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            ENABLE_EXTRA_DMZ_OVERWORLD_BOSSES =
            SERVER.comment("When true, enables the 10 bundled Dragon Mine "
                            + "Z Overworld Apotheosis bosses (Bandit, Red "
                            + "Ribbon Soldier, Robots 1-3, Evil Clones "
                            + "Goku/Krillin/Nappa/Piccolo/Vegeta) "
                            + "(absorbed default).")
                    .define(ENABLE_EXTRA_DMZ_OVERWORLD_BOSSES_KEY, true);

    /** The 8 bundled Namek extra bosses (absorbed default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            ENABLE_EXTRA_DMZ_NAMEK_BOSSES =
            SERVER.comment("When true, enables the 8 bundled Dragon Mine Z "
                            + "Namek Apotheosis bosses in "
                            + "dragonminez:namek (absorbed default).")
                    .define(ENABLE_EXTRA_DMZ_NAMEK_BOSSES_KEY, true);

    /** The 4 bundled Nether/Demon extra bosses (absorbed default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            ENABLE_EXTRA_DMZ_NETHER_AND_DEMON_BOSSES =
            SERVER.comment("When true, enables the 4 bundled Dragon Mine Z "
                            + "Nether & Demon Realm Apotheosis bosses in "
                            + "minecraft:the_nether and "
                            + "dragonminez:demon_realm (absorbed "
                            + "default).")
                    .define(ENABLE_EXTRA_DMZ_NETHER_AND_DEMON_BOSSES_KEY,
                            true);

    /** The 4 bundled End/Otherworld extra bosses (absorbed default on). */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            ENABLE_EXTRA_DMZ_END_AND_OTHERWORLD_BOSSES =
            SERVER.comment("When true, enables the 4 bundled Dragon Mine Z "
                            + "End & Otherworld Apotheosis bosses in "
                            + "minecraft:the_end and "
                            + "dragonminez:otherworld (absorbed "
                            + "default).")
                    .define(ENABLE_EXTRA_DMZ_END_AND_OTHERWORLD_BOSSES_KEY,
                            true);

    /**
     * Whether the datapack is extracted (default on, issues #3/#9 and
     * the #12 D6 affix/gem overrides that ride the same zip).
     */
    public static final ForgeConfigSpec.ConfigValue<Boolean>
            EXTRACT_BOSS_DATAPACK =
            SERVER.comment("Issues #3/#9/#12: copy the datapack zip from "
                            + "this jar to <world>/datapacks on server "
                            + "start so the rarity pins, the Sparking "
                            + "roster and the converted health rows load "
                            + "as a world-level pack (deterministically "
                            + "overriding same-path files any mod jar "
                            + "ships). First boot "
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
        // defineList, not define: nightconfig's define() predicate
        // compares container classes (ListN vs the parsed ArrayList),
        // so file rows were rejected on load - see rowValue.
        BOSS_STAT_DEFAULTS.forEach((id, stats) -> BOSS_STAT_VALUES.put(id,
                rowValue(id, stats)));
    }

    /**
     * One boss row as a list-valued spec entry. {@code defineList}
     * validates elements, not the container class: nightconfig's plain
     * {@code define()} predicate is {@code DEFAULT.getClass()
     * .isAssignableFrom(value.getClass())}, our {@code List.of}
     * defaults are {@code ListN} while a parsed TOML row is an
     * {@code ArrayList} - every file row was rejected on load,
     * corrected back to the default, and the mirror re-set it forever
     * (byte-quiet, log never converging; list-knob edits were silently
     * reverted). The cast is the API's generic mismatch -
     * {@code defineList} returns {@code List<? extends T>}.
     *
     * @param id    the boss entity id
     * @param stats the default row
     * @return the spec value for the row
     */
    @SuppressWarnings("unchecked")
    private static ForgeConfigSpec.ConfigValue<List<Double>> rowValue(
            String id, List<Double> stats) {
        return (ForgeConfigSpec.ConfigValue<List<Double>>) (ForgeConfigSpec.ConfigValue<?>)
                SERVER.defineList("bossStats." + id, stats,
                        value -> value instanceof Number);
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

    /**
     * One canonical row: the absorbed triple plus the armor axis at
     * -1.0 (entity default - the row shape the mirror writes, so the
     * spec default and the shipped file agree and correct() never
     * shrinks a 6-element row back to a triple).
     */
    private static List<Double> triple(double health, double melee,
            double ki) {
        return List.of(health, melee, ki, -1.0D, -1.0D, -1.0D);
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

    /** The per-boss PL gate ratio right now (0 = off, apotheosis#3 Q3). */
    public static double bossGateRatio() {
        return BOSS_GATE_RATIO.get();
    }

    /** Whether the roster filter is on right now (absorbed re-home). */
    public static boolean restrictBossesToDmz() {
        return RESTRICT_BOSSES_TO_DMZ.get();
    }

    /** The namespaces always kept as bosses right now. */
    public static java.util.List<? extends String> allowedBossNamespaces() {
        return ALLOWED_BOSS_NAMESPACES.get();
    }

    /** Whether preserved dimensions keep their native bosses right now. */
    public static boolean keepTwilightForestBosses() {
        return KEEP_TWILIGHT_FOREST_BOSSES.get();
    }

    /** The preserved dimension ids right now. */
    public static java.util.List<? extends String> preservedBossDimensions() {
        return PRESERVED_BOSS_DIMENSIONS.get();
    }

    /** Whether non-DMZ Apotheosis minibosses are blocked right now. */
    public static boolean disableVanillaApotheosisMinibosses() {
        return DISABLE_VANILLA_APOTHEOSIS_MINIBOSSES.get();
    }

    /** Whether the 10 overworld extra bosses are on right now. */
    public static boolean enableExtraDmzOverworldBosses() {
        return ENABLE_EXTRA_DMZ_OVERWORLD_BOSSES.get();
    }

    /** Whether the 8 Namek extra bosses are on right now. */
    public static boolean enableExtraDmzNamekBosses() {
        return ENABLE_EXTRA_DMZ_NAMEK_BOSSES.get();
    }

    /** Whether the 4 Nether/Demon extra bosses are on right now. */
    public static boolean enableExtraDmzNetherAndDemonBosses() {
        return ENABLE_EXTRA_DMZ_NETHER_AND_DEMON_BOSSES.get();
    }

    /** Whether the 4 End/Otherworld extra bosses are on right now. */
    public static boolean enableExtraDmzEndAndOtherworldBosses() {
        return ENABLE_EXTRA_DMZ_END_AND_OTHERWORLD_BOSSES.get();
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

    /** The ids the live spec table carries (the mirror's row set). */
    public static java.util.Set<String> bossStatIds() {
        return BOSS_STAT_VALUES.keySet();
    }

    /**
     * The mirror's write (apotheosis#3 decision 1): set a table row
     * when it differs from the target - a no-op (and no save) when it
     * already matches, so the second boot is byte-quiet.
     *
     * @param id     the boss entity id
     * @param target the row to write (3- or 6-element)
     * @return whether the row changed
     */
    public static boolean setBossStatIfDifferent(String id,
            List<Double> target) {
        ForgeConfigSpec.ConfigValue<List<Double>> value =
                BOSS_STAT_VALUES.get(id);
        if (value == null) {
            return false;
        }
        List<Double> current = value.get();
        if (current != null && current.equals(target)) {
            return false;
        }
        value.set(target);
        return true;
    }
}
//?}
