package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The structural half of apotheosis#3's acceptance test: the bosspack
 * roster (all 81 boss JSONs) against the canonical table's id set,
 * the rarity pins (HP/ATK/KI steps are 0 when present, stats inside
 * [min, max] - the robot pins and the deleted dead blocks), and the
 * fixed-rarity ruling. The value half is pinned on the lore side
 * (BossStatLookupTest) and mirrored in production.
 */
class BossStatStructureTest {

    /** Rarity tier order for the [min, max] range check. */
    private static final List<String> TIERS = List.of("common",
            "uncommon", "rare", "epic", "mythic", "ancient");

    /** The 55 spec-table ids (the absorbed 23 + the Sparking 32). */
    private static final Set<String> SPEC_IDS = Set.of(
            "dragonminez:saga_raditz", "dragonminez:saga_nappa",
            "dragonminez:saga_vegeta", "dragonminez:saga_ozaruvegeta",
            "dragonminez:saga_ginyu", "dragonminez:saga_frieza_first",
            "dragonminez:saga_frieza_second",
            "dragonminez:saga_frieza_third",
            "dragonminez:saga_frieza_base", "dragonminez:saga_frieza_fp",
            "dragonminez:saga_a17", "dragonminez:saga_a18",
            "dragonminez:saga_cell_imperfect",
            "dragonminez:saga_cell_semiperfect",
            "dragonminez:saga_cell_perfect",
            "dragonminez:saga_cell_superperfect",
            "dragonminez:saga_vegeta_majin", "dragonminez:saga_buufat",
            "dragonminez:saga_superbuu",
            "dragonminez:saga_superbuu_gohan", "dragonminez:saga_kidbuu",
            "dragonminez:saga_broly_lssj",
            "dragonminez:saga_super_janemba", "dmzsparking:saga_beerus",
            "dmzsparking:saga_goku_black",
            "dmzsparking:saga_goku_black_rose", "dmzsparking:saga_zamasu",
            "dmzsparking:saga_zamasu_fused",
            "dmzsparking:saga_zamasu_mutated",
            "dmzsparking:saga_rof_golden_frieza", "dmzsparking:saga_hit",
            "dmzsparking:saga_tk_toppo",
            "dmzsparking:saga_tk_toppo_god", "dmzsparking:saga_tk_dyspo",
            "dmzsparking:saga_jiren", "dmzsparking:saga_jiren_fp",
            "dmzsparking:saga_tk_kefla", "dmzsparking:saga_u6_frost",
            "dmzsparking:saga_u9_bergamo", "dmzsparking:saga_super_broly",
            "dmzsparking:saga_super_broly_ikari",
            "dmzsparking:saga_super_broly_giant",
            "dmzsparking:saga_super_broly_ssj",
            "dmzsparking:saga_super_broly_lssj",
            "dmzsparking:saga_super_gamma1",
            "dmzsparking:saga_super_gamma2",
            "dmzsparking:saga_super_cell_max", "dmzsparking:saga_u6_cabba",
            "dmzsparking:saga_u6_magetta", "dmzsparking:saga_u6_botamo",
            "dmzsparking:saga_u9_basil", "dmzsparking:saga_u9_lavender",
            "dmzsparking:saga_tk_caulifla", "dmzsparking:saga_tk_kale",
            "dmzsparking:saga_u11_kahseral");

    /** Locates the repo's bosspack from any stonecutter working dir. */
    private static Path bosspack() {
        Path probe = Paths.get("").toAbsolutePath();
        for (int up = 0; up < 6; up++) {
            Path candidate = probe.resolve(
                    Paths.get("src", "bosspack", "data", "apotheosis",
                            "bosses"));
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            probe = probe.getParent();
            if (probe == null) {
                break;
            }
        }
        throw new AssertionError("src/bosspack/data/apotheosis/bosses "
                + "must be locatable from " + Paths.get("").toAbsolutePath());
    }

    private static JsonObject read(Path file) {
        try {
            return JsonParser.parseString(
                    Files.readString(file, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException | RuntimeException failure) {
            throw new AssertionError("must parse: " + file, failure);
        }
    }

    @Test
    void theRosterHas81FilesAndCoversTheSpecTable() throws IOException {
        Set<String> entities = new HashSet<>();
        try (var files = Files.walk(bosspack())) {
            for (Path file : files.filter(p -> p.toString().endsWith(
                    ".json")).toList()) {
                entities.add(read(file).get("entity").getAsString());
            }
        }
        assertEquals(81, entities.size(),
                "23 dmz + 32 dmzsparking + 26 dmz_extra");
        assertTrue(entities.containsAll(SPEC_IDS),
                "every spec-table id has a boss JSON (55 of 81)");
        assertTrue(entities.contains("dragonminez:robot1"),
                "the 26 dmz_extra ids ride along");
    }

    @Test
    void everyStatsBlockSitsInsideItsDeclaredRarityRange()
            throws IOException {
        int checked = 0;
        try (var files = Files.walk(bosspack())) {
            for (Path file : files.filter(p -> p.toString().endsWith(
                    ".json")).toList()) {
                JsonObject boss = read(file);
                int min = TIERS.indexOf(boss.get("min_rarity")
                        .getAsString());
                int max = TIERS.indexOf(boss.get("max_rarity")
                        .getAsString());
                assertTrue(min >= 0 && max >= min,
                        file + " declares a sane rarity range");
                JsonObject stats = boss.getAsJsonObject("stats");
                for (String rarity : stats.keySet()) {
                    int tier = TIERS.indexOf(rarity);
                    assertTrue(tier >= min && tier <= max,
                            file + " stats." + rarity
                                    + " is inside [min, max] - the "
                                    + "dead blocks are gone");
                }
                checked++;
            }
        }
        assertEquals(81, checked, "every boss file is range-checked");
    }

    @Test
    void healthAttackAndKiStepsArePinnedWhenPresent() throws IOException {
        Set<String> pinned = Set.of("minecraft:generic.max_health",
                "minecraft:generic.attack_damage",
                "dragonminez:ki_blast_damage");
        int filesWithPins = 0;
        try (var files = Files.walk(bosspack())) {
            for (Path file : files.filter(p -> p.toString().endsWith(
                    ".json")).toList()) {
                JsonObject stats = read(file).getAsJsonObject("stats");
                for (String rarity : stats.keySet()) {
                    JsonArray modifiers = stats.getAsJsonObject(rarity)
                            .getAsJsonArray("attribute_modifiers");
                    if (modifiers == null) {
                        continue;
                    }
                    for (JsonElement element : modifiers) {
                        JsonObject modifier = element.getAsJsonObject();
                        if (!pinned.contains(modifier.get("attribute")
                                .getAsString())) {
                            continue;
                        }
                        String operation = modifier.get("operation")
                                .getAsString();
                        double value = modifier.get("value")
                                .getAsDouble();
                        assertTrue("MULTIPLY_BASE".equals(operation)
                                        || "ADDITION".equals(operation),
                                file + " pins its HP/ATK/KI step with a "
                                        + "no-op operation");
                        assertEquals(0.0D, value, 0.0,
                                file + " pins the step at 0 (the "
                                        + "canonical triple is the base)");
                        filesWithPins++;
                    }
                }
            }
        }
        assertTrue(filesWithPins > 0, "the pins exist to check");
    }

    @Test
    void theRobotsArePinnedToAFixedRarity() throws IOException {
        for (String robot : List.of("robot1", "robot2", "robot3")) {
            JsonObject boss = read(bosspack().resolve("dmz_extra")
                    .resolve(robot + ".json"));
            assertEquals("uncommon", boss.get("min_rarity").getAsString(),
                    robot + " is fixed (the owner's ruling)");
            assertEquals("uncommon", boss.get("max_rarity").getAsString(),
                    robot + " is fixed (the owner's ruling)");
            assertEquals(1, boss.getAsJsonObject("stats").size(),
                    robot + " carries exactly its pinned rarity");
        }
        assertFalse(read(bosspack().resolve("dmz")
                .resolve("saga_buufat.json")).getAsJsonObject("stats")
                .has("ancient"),
                "the dead ancient block on saga_buufat is deleted");
    }
}
//?}
