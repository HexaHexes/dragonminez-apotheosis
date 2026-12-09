package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the orphan-config cleanup (issue #6, ruling D): exactly the two
 * ruled files, removed backup-first, idempotent (an absent file is a
 * no-op), and the category toggle gates the filesystem.
 */
class OrphanConfigsPatchTest {

    @TempDir
    Path tempDir;

    /** Loads this mod's spec with a synthetic toggle, as a boot would. */
    private static void loadConfig(boolean remove) {
        CommentedConfig config = TomlFilePatch.newConfig();
        config.set(ServerConfig.PATCH_ORPHAN_CONFIGS_KEY, remove);
        ServerConfig.SPEC.setConfig(config);
    }

    @Test
    void theOrphanListIsExactlyTheRuledTwo() {
        assertEquals(2, OrphanConfigsPatch.ORPHANS.length,
                "apothic_extensions-client + apothic_filter_compat-common");
    }

    @Test
    void removalBacksUpOnceDeletesAndIsIdempotent() throws Exception {
        Path file = tempDir.resolve("apothic_extensions-client.toml");
        String pristine = "[codex_button]\nx_offset=158\n";
        Files.writeString(file, pristine);

        assertTrue(OrphanConfigsPatch.remove(file),
                "the orphan file must be removed");
        assertFalse(Files.exists(file), "the file itself is gone");
        assertEquals(pristine, Files.readString(file.resolveSibling(
                "apothic_extensions-client.toml.bak")),
                "the removed content is kept once for audit");

        assertFalse(OrphanConfigsPatch.remove(file),
                "an absent file is a no-op");
    }

    @Test
    void theCategoryToggleGatesTheModule() {
        loadConfig(false);
        assertFalse(new OrphanConfigsPatch().shouldApply(),
                "a disabled category must not touch the filesystem");
        loadConfig(true);
        assertTrue(new OrphanConfigsPatch().shouldApply(),
                "the shipped stance is on");
    }
}
//?}
