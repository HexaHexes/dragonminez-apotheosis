package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The TOML half of the patcher engine (issue #14's inherited contract):
 * same contract as {@link JsonFilePatch} for nightconfig TOML configs -
 * parse (nightconfig ships with Forge), let the correction mutate the
 * config and report whether anything changed, back up once before the
 * first write. The round-trip is pinned by unit tests on synthetic
 * documents; values, comments and blank lines survive, but section
 * order does not (nightconfig's map is not insertion-ordered), so a
 * target whose bytes must stay put splices the changed line instead of
 * rendering - the same limit and the same workaround as the twin engine
 * in dragonminez-lore.
 */
public final class TomlFilePatch {

    private TomlFilePatch() {
    }

    /**
     * A correction mutates the parsed config and reports whether it
     * changed anything.
     */
    @FunctionalInterface
    public interface Correction {
        /**
         * @param config the parsed file, mutated in place
         * @return true when at least one value changed
         */
        boolean apply(Config config);
    }

    /**
     * Applies one correction to one file.
     *
     * @param file       the config file; an absent file is a no-op
     * @param correction the category's correction
     * @return true when the file was rewritten
     * @throws IOException read or write failure
     */
    public static boolean apply(Path file, Correction correction)
            throws IOException {
        if (!Files.exists(file)) {
            return false;
        }
        Config config = parse(Files.readString(file, StandardCharsets.UTF_8));
        if (!correction.apply(config)) {
            return false;
        }
        JsonFilePatch.backupOnce(file);
        Files.writeString(file, render(config), StandardCharsets.UTF_8);
        return true;
    }

    /** Parses TOML text - exposed for the unit suite. */
    static Config parse(String toml) {
        return new TomlParser().parse(new StringReader(toml));
    }

    /** Renders a config back to TOML text - exposed for the unit suite. */
    static String render(Config config) {
        StringWriter written = new StringWriter();
        new TomlWriter().write(config, written);
        return written.toString();
    }

    /** A fresh empty TOML config - exposed for the unit suite. */
    static CommentedConfig newConfig() {
        return TomlFormat.newConfig();
    }
}
//?}
