package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the JSON patch contract (issue #14's inherited design): change
 * -&gt; backup once -&gt; write, a no-change correction writes nothing,
 * an absent file is a no-op, and foreign keys survive the rewrite.
 */
class JsonFilePatchTest {

    @TempDir
    Path tempDir;

    private static JsonObject healthFile() {
        JsonObject root = new JsonObject();
        root.addProperty("health", 50.0D);
        root.addProperty("adminKey", "kept");
        return root;
    }

    @Test
    void aChangeBacksUpOnceWritesAndPreservesForeignKeys() throws Exception {
        Path file = tempDir.resolve("values.json");
        String pristine = healthFile().toString();
        Files.writeString(file, pristine);

        boolean written = JsonFilePatch.apply(file,
                root -> { root.addProperty("health", 500.0D); return true; });

        assertTrue(written, "the corrected value must rewrite the file");
        JsonObject after = com.google.gson.JsonParser.parseString(
                Files.readString(file)).getAsJsonObject();
        assertEquals(500.0D, after.get("health").getAsDouble(), 0.0);
        assertEquals("kept", after.get("adminKey").getAsString(),
                "unknown or admin-added keys survive the correction");
        assertEquals(pristine, Files.readString(file.resolveSibling(
                "values.json.bak")),
                "the pristine state is backed up once");

        boolean again = JsonFilePatch.apply(file, root -> {
                double current = root.get("health").getAsDouble();
                if (current == 500.0D) {
                    return false;
                }
                root.addProperty("health", 500.0D);
                return true;
            });
        assertFalse(again, "the same correction must report no change");
    }

    @Test
    void noChangeMeansNoWriteAndNoBackup() throws Exception {
        Path file = tempDir.resolve("values.json");
        Files.writeString(file, healthFile().toString());

        boolean written = JsonFilePatch.apply(file, root -> false);

        assertFalse(written);
        assertFalse(Files.exists(file.resolveSibling("values.json.bak")),
                "a file that never changes must never be backed up");
    }

    @Test
    void anAbsentFileIsANoop() throws Exception {
        Path missing = tempDir.resolve("absent.json");

        assertFalse(JsonFilePatch.apply(missing,
                root -> { root.addProperty("health", 1.0D); return true; }));
        assertFalse(Files.exists(missing),
                "the patcher never materialises source files");
    }
}
//?}
