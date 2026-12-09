package org.bitwisemadness.dragonminezapotheosis.datapack;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the boss datapack contract (issues #3 and #9): the extractor
 * writes {@code <world>/datapacks/dragonminez_apotheosis.zip}
 * idempotently and removes only its own file, and the shipped zip -
 * built from {@code src/bosspack} by the {@code bossPackZip} task -
 * carries the approved content: pack metadata (1.20.1 format 15) and
 * the 81 boss entries (23 apothicdmz pins + 26 dmzscaling pins + the
 * 32 approved Sparking roster), every one of them holding the #3
 * rarity pin (no non-zero health/attack/ki modifier anywhere).
 */
class BossDatapackExtractorTest {

    private static final String BOSSES_ROOT = "data/apotheosis/bosses/";

    /** The three attributes the #3 ruling pins to zero. */
    private static final String[] PINNED = {
        "minecraft:generic.max_health",
        "minecraft:generic.attack_damage",
        "dragonminez:ki_blast_damage",
    };

    @TempDir
    Path worldRoot;

    private static byte[] pack(String marker) {
        return marker.getBytes(StandardCharsets.UTF_8);
    }

    private static JsonObject entry(Map<String, byte[]> entries, String name) {
        byte[] bytes = entries.get(name);
        assertNotNull(bytes, "shipped pack must contain " + name);
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    /** The pack as the jar carries it, entry name -> bytes. */
    private static Map<String, byte[]> shippedEntries() throws IOException {
        Map<String, byte[]> entries = new HashMap<>();
        InputStream stream = BossDatapackExtractor.class.getClassLoader()
                .getResourceAsStream(BossDatapackExtractor.RESOURCE);
        assertNotNull(stream,
                "the build must embed " + BossDatapackExtractor.RESOURCE);
        try (stream; ZipInputStream zip = new ZipInputStream(stream)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.put(entry.getName(), zip.readAllBytes());
            }
        }
        return entries;
    }

    /** How many shipped entries live under the given folder. */
    private static long countUnder(Map<String, byte[]> entries,
            String folder) {
        return entries.keySet().stream()
                .filter(name -> name.startsWith(folder)
                        && name.endsWith(".json"))
                .count();
    }

    /** Asserts the #3 pin across every rarity block of one boss file. */
    private static void assertPinned(String name, JsonObject boss) {
        JsonObject stats = boss.getAsJsonObject("stats");
        assertNotNull(stats, name + " must carry rarity stats");
        for (Map.Entry<String, JsonElement> rarity : stats.entrySet()) {
            for (JsonElement modifier : rarity.getValue().getAsJsonObject()
                    .getAsJsonArray("attribute_modifiers")) {
                JsonObject one = modifier.getAsJsonObject();
                String attribute = one.get("attribute").getAsString();
                for (String pinned : PINNED) {
                    if (pinned.equals(attribute)) {
                        assertEquals(0.0D, one.get("value").getAsDouble(),
                                0.0D, name + " (" + rarity.getKey() + ") "
                                        + " must pin " + pinned + " to 0");
                    }
                }
            }
        }
    }

    @Test
    void extractWritesThePackUnderDatapacks() throws IOException {
        boolean written = BossDatapackExtractor.extract(worldRoot,
                pack("v1"));

        assertTrue(written, "the first extraction must write");
        Path target = BossDatapackExtractor.packPath(worldRoot);
        assertEquals("datapacks",
                target.getParent().getFileName().toString());
        assertArrayEquals(pack("v1"), Files.readAllBytes(target));
    }

    @Test
    void secondExtractionWithTheSameBytesIsANoOp() throws IOException {
        BossDatapackExtractor.extract(worldRoot, pack("v1"));
        Path target = BossDatapackExtractor.packPath(worldRoot);

        boolean written = BossDatapackExtractor.extract(worldRoot,
                pack("v1"));

        assertFalse(written, "identical bytes must not rewrite the file");
        assertArrayEquals(pack("v1"), Files.readAllBytes(target));
    }

    @Test
    void staleExtractionIsOverwritten() throws IOException {
        BossDatapackExtractor.extract(worldRoot, pack("old"));

        boolean written = BossDatapackExtractor.extract(worldRoot,
                pack("new"));

        assertTrue(written, "changed bytes must refresh the pack");
        assertArrayEquals(pack("new"),
                Files.readAllBytes(BossDatapackExtractor.packPath(worldRoot)));
    }

    @Test
    void removeDeletesOnlyThisModsFile() throws IOException {
        BossDatapackExtractor.extract(worldRoot, pack("ours"));
        Path foreign = worldRoot.resolve("datapacks")
                .resolve("someone_else.zip");
        Files.write(foreign, pack("theirs"));

        assertTrue(BossDatapackExtractor.remove(worldRoot),
                "our file must be removed");
        assertFalse(Files.exists(BossDatapackExtractor.packPath(worldRoot)));
        assertArrayEquals(pack("theirs"), Files.readAllBytes(foreign),
                "a foreign pack must survive the toggle's off state");
    }

    @Test
    void removeWithoutAnExtractionIsANoOp() throws IOException {
        assertFalse(BossDatapackExtractor.remove(worldRoot),
                "nothing to remove must report no change");
    }

    @Test
    void shippedPackCarriesTheApprovedRoster() throws IOException {
        Map<String, byte[]> entries = shippedEntries();

        JsonObject metadata = entry(entries, "pack.mcmeta")
                .getAsJsonObject("pack");
        assertEquals(15, metadata.get("pack_format").getAsInt(),
                "1.20.1 data pack format is 15");

        assertEquals(23L, countUnder(entries, BOSSES_ROOT + "dmz/"),
                "the 23 apothicdmz pins (#3)");
        assertEquals(26L, countUnder(entries, BOSSES_ROOT + "dmz_extra/"),
                "the 26 dmzscaling pins (#3)");
        assertEquals(32L,
                countUnder(entries, BOSSES_ROOT + "dmzsparking/"),
                "the 32 approved Sparking roster ids (#9)");

        assertTrue(entries.containsKey(BOSSES_ROOT + "dmzsparking/"
                + "saga_jiren_fp.json"), "the ToP final boss ships");
        assertTrue(entries.containsKey(BOSSES_ROOT + "dmzsparking/"
                + "saga_beerus.json"), "the god-of-destruction ships");
        assertTrue(entries.containsKey(BOSSES_ROOT + "dmz/saga_raditz.json"),
                "the classic ladder ships pinned");
    }

    @Test
    void everyShippedBossHoldsTheRarityPin() throws IOException {
        Map<String, byte[]> entries = shippedEntries();
        int checked = 0;
        for (Map.Entry<String, byte[]> shipped : entries.entrySet()) {
            if (!shipped.getKey().startsWith(BOSSES_ROOT)
                    || !shipped.getKey().endsWith(".json")) {
                continue;
            }
            JsonObject boss = JsonParser.parseString(
                    new String(shipped.getValue(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
            assertPinned(shipped.getKey(), boss);
            checked++;
        }
        assertEquals(81, checked, "every shipped boss file is checked");
    }

    @Test
    void theSparkingRosterKeepsTheApprovedShape() throws IOException {
        Map<String, byte[]> entries = shippedEntries();

        JsonObject jirenFp = entry(entries,
                BOSSES_ROOT + "dmzsparking/saga_jiren_fp.json");
        assertEquals("dmzsparking:saga_jiren_fp",
                jirenFp.get("entity").getAsString());
        assertEquals("mythic", jirenFp.get("min_rarity").getAsString(),
                "the ToP final boss is mythic (approved mapping)");
        assertEquals(1, jirenFp.get("weight").getAsInt(),
                "final bosses keep weight 1");
        assertTrue(jirenFp.getAsJsonArray("dimensions").size() > 0,
                "the ToP line carries its saga dimensions");

        JsonObject raditz = entry(entries, BOSSES_ROOT + "dmz/saga_raditz.json");
        assertEquals("dragonminez:saga_raditz",
                raditz.get("entity").getAsString());
        assertEquals(8, raditz.get("weight").getAsInt(),
                "the source weight survives the pin");
        assertEquals("uncommon", raditz.get("min_rarity").getAsString());
    }
}
//?}
