package org.bitwisemadness.dragonminezapotheosis.datapack;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;

/**
 * Pins the Tier-1 data pass of the flat-to-relative pivot (apotheosis#12,
 * owner ruling D6): the shipped datapack overrides exactly two stock
 * Apotheosis files - the {@code generic.max_health} rows of
 * {@code armor/attribute/blessed} and {@code gems/core/brawlers} - and
 * snaps both to the stock {@code warlord} ladder
 * {@code .05/.10/.15/.20/.25/.30} as {@code MULTIPLY_BASE}, so the bonus
 * scales {@code (20 + VIT + gear flats)} forever instead of adding a
 * fixed number of hearts.
 *
 * <p>The blast-radius test is the "only intended rows change" proof the
 * family requires: every other shipped entry is a boss file, and every
 * other row of {@code brawlers} is asserted against its stock Apotheosis
 * 7.4.8 value, so a stray edit anywhere else fails the suite.</p>
 */
class AffixGemOverrideTest {

    /** The two files this ruling owns, relative to the pack root. */
    private static final String BLESSED =
            "data/apotheosis/affixes/armor/attribute/blessed.json";
    private static final String BRAWLERS =
            "data/apotheosis/gems/core/brawlers.json";

    /** Everything else the pack ships is boss content (issues #3/#9). */
    private static final String BOSSES_ROOT = "data/apotheosis/bosses/";

    /** The stock warlord ladder, in rarity order (D6's snap target). */
    private static final String[] RARITIES = {
        "common", "uncommon", "rare", "epic", "mythic", "ancient",
    };
    private static final double[] LADDER = {
        0.05, 0.10, 0.15, 0.20, 0.25, 0.30,
    };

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

    private static JsonObject entry(Map<String, byte[]> entries, String name) {
        byte[] bytes = entries.get(name);
        assertNotNull(bytes, "shipped pack must contain " + name);
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    /** Asserts one rarity ladder over a {@code values} object. */
    private static void assertLadder(String where, JsonObject values,
            double[] expected) {
        assertEquals(RARITIES.length, values.size(),
                where + " must carry exactly the six stock rarities");
        for (int i = 0; i < RARITIES.length; i++) {
            assertTrue(values.has(RARITIES[i]),
                    where + " must carry " + RARITIES[i]);
            assertEquals(expected[i],
                    values.get(RARITIES[i]).getAsDouble(), 0.0D,
                    where + " (" + RARITIES[i] + ")");
        }
    }

    @Test
    void thePackOverridesExactlyTheTwoTier1Files() throws IOException {
        Map<String, byte[]> entries = shippedEntries();

        Set<String> overrides = new TreeSet<>();
        for (String name : entries.keySet()) {
            if (name.startsWith("data/apotheosis/")
                    && !name.startsWith(BOSSES_ROOT)
                    && name.endsWith(".json")) {
                overrides.add(name);
            }
        }

        assertEquals(Set.of(BLESSED, BRAWLERS), overrides,
                "the #12 D6 pass may ship exactly these two overrides "
                        + "and nothing else");
    }

    @Test
    void blessedSnapsToTheWarlordHealthLadder() throws IOException {
        JsonObject blessed = entry(shippedEntries(), BLESSED);

        assertEquals("apotheosis:attribute", blessed.get("type").getAsString(),
                "blessed stays an attribute affix");
        assertEquals("minecraft:generic.max_health",
                blessed.get("attribute").getAsString(),
                "the affix still targets max health");
        assertEquals("MULTIPLY_BASE",
                blessed.get("operation").getAsString(),
                "D6: the flat becomes relative (stock was ADDITION)");

        JsonObject values = blessed.getAsJsonObject("values");
        for (String rarity : RARITIES) {
            assertTrue(values.get(rarity).isJsonPrimitive(),
                    rarity + " must be the fixed warlord value, not a roll "
                            + "block (D6 snaps, it does not re-roll)");
        }
        assertLadder("blessed", values, LADDER);

        assertEquals(4, blessed.getAsJsonArray("types").size(),
                "all four armor pieces keep the affix");
    }

    @Test
    void brawlersSnapsOnlyItsHealthRow() throws IOException {
        JsonObject brawlers = entry(shippedEntries(), BRAWLERS);

        assertEquals("brawlers", brawlers.get("variant").getAsString());
        assertEquals(10, brawlers.get("weight").getAsInt(),
                "the stock weight is untouched");
        assertEquals(0, brawlers.get("quality").getAsInt(),
                "the stock quality is untouched");
        assertTrue(brawlers.getAsJsonArray("dimensions").isEmpty(),
                "the stock dimension filter is untouched");

        assertEquals(4, brawlers.getAsJsonArray("bonuses").size(),
                "all four stock bonuses survive");

        JsonObject attackSpeed = bonus(brawlers, 0);
        assertEquals("minecraft:generic.attack_speed",
                attackSpeed.get("attribute").getAsString());
        assertEquals("MULTIPLY_BASE",
                attackSpeed.get("operation").getAsString(),
                "stock row, untouched");
        assertLadder("brawlers attack_speed",
                attackSpeed.getAsJsonObject("values"),
                new double[] {0.10, 0.15, 0.20, 0.25, 0.35, 0.50});

        JsonObject health = bonus(brawlers, 1);
        assertEquals("minecraft:generic.max_health",
                health.get("attribute").getAsString(),
                "the D6 row still targets max health");
        assertEquals("MULTIPLY_BASE", health.get("operation").getAsString(),
                "D6: the flat becomes relative (stock was ADDITION)");
        assertLadder("brawlers health",
                health.getAsJsonObject("values"), LADDER);

        JsonObject pierce = bonus(brawlers, 2);
        assertEquals("attributeslib:armor_pierce",
                pierce.get("attribute").getAsString());
        assertEquals("ADDITION", pierce.get("operation").getAsString(),
                "D8 waits on its liveness check; this row is untouched");
        assertLadder("brawlers armor_pierce",
                pierce.getAsJsonObject("values"),
                new double[] {1, 2.5, 5, 7, 9, 14});

        JsonObject shield = bonus(brawlers, 3);
        assertEquals("minecraft:generic.max_health",
                shield.get("attribute").getAsString());
        assertEquals("MULTIPLY_TOTAL", shield.get("operation").getAsString(),
                "the shield row is a different key and stays stock");
        assertLadder("brawlers shield health",
                shield.getAsJsonObject("values"), LADDER);
    }

    private static JsonObject bonus(JsonObject gem, int index) {
        return gem.getAsJsonArray("bonuses").get(index).getAsJsonObject();
    }
}
//?}
