package org.bitwisemadness.dragonminezapotheosis.patch;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The JSON half of the patcher engine (issue #14's inherited contract):
 * apply a correction to a config file idempotently - parse, let the
 * correction mutate the tree and report whether anything changed, back
 * up the pristine file once before the first write, and leave unknown or
 * admin-added keys exactly as they were. Free of game runtime so the
 * unit suite pins the whole contract (change -&gt; backup -&gt; write,
 * second run -&gt; no-op, absent file -&gt; no-op) against temp files.
 * Byte-for-byte the same engine as dragonminez-lore's patcher.
 */
public final class JsonFilePatch {

    private JsonFilePatch() {
    }

    /**
     * A correction mutates the parsed root and reports whether it changed
     * anything.
     */
    @FunctionalInterface
    public interface Correction {
        /**
         * @param root the parsed file, mutated in place
         * @return true when at least one value changed
         */
        boolean apply(JsonObject root);
    }

    /**
     * Applies one correction to one file.
     *
     * @param file       the config file; an absent file is a no-op
     * @param correction the category's correction
     * @return true when the file was rewritten
     * @throws IOException read or write failure
     * @throws com.google.gson.JsonParseException the file is not valid JSON
     */
    public static boolean apply(Path file, Correction correction)
            throws IOException {
        if (!Files.exists(file)) {
            return false;
        }
        JsonObject root = JsonParser
                .parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
        if (!correction.apply(root)) {
            return false;
        }
        backupOnce(file);
        Files.writeString(file,
                new GsonBuilder().setPrettyPrinting().create().toJson(root),
                StandardCharsets.UTF_8);
        return true;
    }

    /**
     * Copies the pristine file beside itself once - the first pre-change
     * state is the one worth keeping; later runs never overwrite it.
     *
     * @param file the file about to change
     * @throws IOException backup failure
     */
    public static void backupOnce(Path file) throws IOException {
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        if (!Files.exists(backup)) {
            Files.copy(file, backup);
        }
    }
}
