package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.Config;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the TOML patch contract (issue #14's inherited design): the
 * parse -&gt; render -&gt; parse round-trip keeps values and comments,
 * and the file contract matches {@link JsonFilePatch} (change -&gt;
 * backup -&gt; write, no-change no-op, absent no-op).
 */
class TomlFilePatchTest {

    @TempDir
    Path tempDir;

    @Test
    void theRoundTripKeepsValuesAndComments() {
        String toml = "# a note\nvalue = 4\nname = \"x\"\n";

        Config parsed = TomlFilePatch.parse(toml);
        parsed.set("value", 9);
        String rendered = TomlFilePatch.render(parsed);
        Config again = TomlFilePatch.parse(rendered);

        assertEquals(9, ((Number) again.get("value")).intValue());
        assertEquals("x", again.get("name"));
        assertTrue(rendered.contains("# a note"),
                "comments survive the round-trip");
    }

    @Test
    void theFileContractMatchesTheJsonHalf() throws Exception {
        Path file = tempDir.resolve("values.toml");
        String pristine = "value = 4\n";
        Files.writeString(file, pristine);

        boolean written = TomlFilePatch.apply(file, config -> {
            Object current = config.get("value");
            if (current instanceof Number number && number.intValue() == 9) {
                return false;
            }
            config.set("value", 9);
            return true;
        });
        assertTrue(written);
        assertTrue(Files.exists(file.resolveSibling("values.toml.bak")),
                "backup once before the first write");
        assertEquals(pristine, Files.readString(file.resolveSibling(
                "values.toml.bak")));

        assertFalse(TomlFilePatch.apply(file, config -> {
            Object current = config.get("value");
            if (current instanceof Number number && number.intValue() == 9) {
                return false;
            }
            config.set("value", 9);
            return true;
        }), "a second pass must report no change");

        assertFalse(TomlFilePatch.apply(tempDir.resolve("absent.toml"),
                config -> {
                    config.set("value", 1);
                    return true;
                }),
                "an absent file is a no-op");
    }

    @Test
    void newConfigStartsEmpty() {
        assertTrue(TomlFilePatch.newConfig().isEmpty());
    }
}
//?}
