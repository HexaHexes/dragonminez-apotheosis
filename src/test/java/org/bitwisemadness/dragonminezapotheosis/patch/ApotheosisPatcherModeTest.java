package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the patcher's run modes (issue #14, byte-for-byte the twin of
 * dragonminez-lore's gate): {@code off} runs nothing, {@code always}
 * runs without flipping, {@code once} runs one pass and rewrites itself
 * to {@code off}, a failing module leaves {@code once} in place for
 * retry, an invalid value is repaired to the default at load, and the
 * flip is on disk for the next boot to read.
 */
class ApotheosisPatcherModeTest {

    @TempDir
    Path tempDir;

    /** A module that records how often it ran. */
    private static final class RecordingModule implements PatchModule {
        private final AtomicInteger runs = new AtomicInteger();

        @Override
        public void apply() {
            runs.incrementAndGet();
        }
    }

    /** A module that always fails, standing in for a broken category. */
    private static final class FailingModule implements PatchModule {
        @Override
        public void apply() {
            throw new IllegalStateException("boom");
        }
    }

    /** Loads this mod's spec with the given raw mode, as a boot would. */
    private static void loadMode(String mode) {
        CommentedConfig config = TomlFilePatch.newConfig();
        config.set(ServerConfig.PATCH_MODE_KEY, mode);
        ServerConfig.SPEC.setConfig(config);
    }

    @Test
    void offRunsNothingAndStaysOff() {
        loadMode("off");
        RecordingModule module = new RecordingModule();

        ApotheosisPatcher.runPatchPass(List.of(module));

        assertEquals(0, module.runs.get(), "off must not run a module");
        assertEquals("off", ServerConfig.patchMode());
    }

    @Test
    void alwaysRunsWithoutFlipping() {
        loadMode("always");
        RecordingModule module = new RecordingModule();

        ApotheosisPatcher.runPatchPass(List.of(module));

        assertEquals(1, module.runs.get());
        assertEquals("always", ServerConfig.patchMode(),
                "always must never rewrite itself");
    }

    @Test
    void onceRunsThenSetsItselfToOff() {
        loadMode("once");
        RecordingModule module = new RecordingModule();

        ApotheosisPatcher.runPatchPass(List.of(module));

        assertEquals(1, module.runs.get(),
                "once must run its single pass first");
        assertEquals("off", ServerConfig.patchMode(),
                "the pass must leave the mode at off");
    }

    @Test
    void aFailingModuleLeavesOnceInPlaceForRetry() {
        loadMode("once");

        assertThrows(IllegalStateException.class,
                () -> ApotheosisPatcher.runPatchPass(
                        List.of(new FailingModule())));

        assertEquals("once", ServerConfig.patchMode(),
                "a failed pass must not consume the once");
    }

    @Test
    void anUnrecognisedModeIsRepairedToTheDefault() {
        loadMode("banana");
        RecordingModule module = new RecordingModule();

        ApotheosisPatcher.runPatchPass(List.of(module));

        assertEquals("always", ServerConfig.patchMode(),
                "the spec must repair an invalid value to the default");
        assertEquals(1, module.runs.get(),
                "the repaired default behaves as always");
    }

    @Test
    void theOnceFlipPersistsToDiskAcrossRestart() throws Exception {
        Path file = tempDir.resolve("dragonminez_apotheosis-server.toml");
        try (CommentedFileConfig first = openFileConfig(file)) {
            ServerConfig.SPEC.setConfig(first);
            ServerConfig.setPatchModeOff();
        }
        try (CommentedFileConfig second = openFileConfig(file)) {
            ServerConfig.SPEC.setConfig(second);
            assertEquals("off", ServerConfig.patchMode(),
                    "the flip must be on disk for the next boot to read");
        }
        loadMode("always");
    }

    private static CommentedFileConfig openFileConfig(Path file) {
        // Mirror Forge's own reader (ConfigFileTypeHandler): sync() first -
        // autosave alone builds an async writer whose close() can wait on a
        // writer thread that never runs (the hang this test caused once).
        CommentedFileConfig config = CommentedFileConfig.builder(file)
                .sync().autosave().build();
        config.load();
        return config;
    }
}
//?}
