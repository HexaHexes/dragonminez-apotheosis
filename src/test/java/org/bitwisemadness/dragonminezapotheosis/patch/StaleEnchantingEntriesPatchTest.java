package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the enchanting cleanup (issue #5, ruling C): the 21 stale
 * entries are deleted line-splice style while every other entry and
 * every foreign line survives, the list itself stays at exactly 21, the
 * pass is idempotent and backup-first, and the category toggle gates
 * the filesystem.
 */
class StaleEnchantingEntriesPatchTest {

    @TempDir
    Path tempDir;

    private static final String FIXTURE = """
            # Apotheosis Enchantment Information

            "minecraft:protection" {
                I:"Max Level"=8
            }

            "create:capacity" {
                I:"Max Level"=7
            }

            "biomancy:despoil" {
                I:"Max Level"=8
            }

            "minecraft:sweeping" {
                # Default: 5; Range: [1 ~ 127]
                I:"Max Level"=8
            }
            """;

    /** Loads this mod's spec with a synthetic toggle, as a boot would. */
    private static void loadConfig(boolean patch) {
        CommentedConfig config = TomlFilePatch.newConfig();
        config.set(ServerConfig.PATCH_STALE_ENCHANT_ENTRIES_KEY, patch);
        ServerConfig.SPEC.setConfig(config);
    }

    private static List<String> lines(String text) {
        return new ArrayList<>(List.of(text.split("\n", -1)));
    }

    @Test
    void theStaleListIsExactlyTheRuledTwentyOne() {
        assertEquals(21, StaleEnchantingEntriesPatch.STALE.size(),
                "the ruling names 21 entries across six namespaces");
    }

    @Test
    void staleEntriesAreDeletedAndEveryOtherLineSurvives() {
        List<String> lines = lines(FIXTURE);

        assertTrue(StaleEnchantingEntriesPatch.correct(lines),
                "the two stale entries must be removed");

        String result = String.join("\n", lines);
        assertFalse(result.contains("create:capacity"),
                "the stale entry's whole block goes");
        assertFalse(result.contains("biomancy:despoil"));
        assertTrue(result.contains("minecraft:protection"),
                "live entries are untouched");
        assertTrue(result.contains("minecraft:sweeping"),
                "the pack's tuned entry is untouched");
        assertTrue(result.contains("# Apotheosis Enchantment Information"),
                "header comments survive");
        assertTrue(result.contains("# Default: 5; Range: [1 ~ 127]"),
                "entry comments of live entries survive");
        assertTrue(result.contains("I:\"Max Level\"=8"),
                "live values survive");

        assertFalse(StaleEnchantingEntriesPatch.correct(lines),
                "a second pass must report no change");
    }

    @Test
    void anUntouchedFileReportsNoChange() {
        List<String> lines = lines(
                "\"minecraft:protection\" {\n    I:\"Max Level\"=8\n}\n");

        assertFalse(StaleEnchantingEntriesPatch.correct(lines));
    }

    @Test
    void theFilePassBacksUpOnceAndStaysByteStable() throws Exception {
        Path file = tempDir.resolve("enchantments.cfg");
        String pristine = FIXTURE;
        Files.writeString(file, pristine);

        assertTrue(StaleEnchantingEntriesPatch.patchFile(file),
                "the first pass rewrites the file");
        String afterFirst = Files.readString(file);
        assertTrue(Files.exists(file.resolveSibling(
                "enchantments.cfg.bak")),
                "the pristine file is backed up once");
        assertEquals(pristine, Files.readString(file.resolveSibling(
                "enchantments.cfg.bak")),
                "the backup keeps the pristine first state");

        assertFalse(StaleEnchantingEntriesPatch.patchFile(file),
                "a second pass must report no change");
        assertEquals(afterFirst, Files.readString(file),
                "a second pass must be byte-stable");
    }

    @Test
    void theCategoryToggleGatesTheModule() {
        loadConfig(false);
        assertFalse(new StaleEnchantingEntriesPatch().shouldApply(),
                "a disabled category must not touch the filesystem");
        loadConfig(true);
        assertTrue(new StaleEnchantingEntriesPatch().shouldApply(),
                "the shipped stance is on");
    }
}
//?}
