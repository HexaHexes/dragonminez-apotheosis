package org.bitwisemadness.dragonminezapotheosis.datapack;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;

/**
 * Pins the apotheosis#15 replacement set: the shipped pack overrides
 * <em>no</em> stock Apotheosis file any more (the #12 D6 rows
 * {@code blessed}/{@code brawlers} are retired) and instead carries this
 * mod's own content under the {@code dragonminez_apotheosis} namespace -
 * exactly 76 affixes (19 stats x 4 armor slots) and 19 gems (one per
 * stat, four slot-gated bonuses each).
 *
 * <p>Every value comes from the owner-approved ladder (issue #15,
 * issuecomment-7675005306): per-rarity 2/4/6/8/10/12% MULTIPLY_BASE
 * scaled by the slot profile helmet 1.0 / chestplate 1.4 / leggings 1.2 /
 * boots 0.8, with the three regen ladders at half strength. The ladders
 * below are the golden form of the JSON: both sides carry the same
 * literals, so any drift in either direction fails the suite.</p>
 *
 * <p>The six main-stat rows and the three regen rows target PR A's
 * bridge attributes; the ten sub-stat rows target DMZ's own attributes,
 * which are already registered on {@code EntityType.PLAYER}.</p>
 */
class AffixGemOverrideTest {

    /** The pack as the jar carries it, entry name -> bytes. */
    private static final String AFFIX_ROOT =
            "data/dragonminez_apotheosis/affixes/armor/attribute/";
    private static final String GEM_ROOT =
            "data/dragonminez_apotheosis/gems/core/";
    private static final String OURS = "data/dragonminez_apotheosis/";
    private static final String STOCK = "data/apotheosis/";

    /** Everything else the pack ships is boss content (issues #3/#9). */
    private static final String BOSSES_ROOT = "data/apotheosis/bosses/";

    /** Rarity order, the six stock rarities. */
    private static final String[] RARITIES = {
        "common", "uncommon", "rare", "epic", "mythic", "ancient",
    };

    /** The four armor slots, in ladder order. */
    private static final String[] SLOTS = {
        "helmet", "chestplate", "leggings", "boots",
    };

    /** Full-strength ladder per slot: 2/4/6/8/10/12% x slot profile. */
    private static final double[][] FULL = {
        {0.02, 0.04, 0.06, 0.08, 0.1, 0.12},
        {0.028, 0.056, 0.084, 0.112, 0.14, 0.168},
        {0.024, 0.048, 0.072, 0.096, 0.12, 0.144},
        {0.016, 0.032, 0.048, 0.064, 0.08, 0.096},
    };

    /** The same ladder at half strength - the three regen rows. */
    private static final double[][] HALF = {
        {0.01, 0.02, 0.03, 0.04, 0.05, 0.06},
        {0.014, 0.028, 0.042, 0.056, 0.07, 0.084},
        {0.012, 0.024, 0.036, 0.048, 0.06, 0.072},
        {0.008, 0.016, 0.024, 0.032, 0.04, 0.048},
    };

    /**
     * One of the 19 stats: the file-name key, the attribute every row of
     * that stat targets, and whether it rides the half-strength ladder.
     */
    private record Stat(String key, String attribute, boolean regen) {
    }

    /** The six main stats (PR A bridges), in owner-directive order. */
    private static final List<Stat> MAIN = List.of(
            new Stat("strength", "dragonminez_apotheosis:strength_pct",
                    false),
            new Stat("strike_power",
                    "dragonminez_apotheosis:strike_power_pct", false),
            new Stat("resistance",
                    "dragonminez_apotheosis:resistance_pct", false),
            new Stat("vitality", "dragonminez_apotheosis:vitality_pct",
                    false),
            new Stat("ki_power", "dragonminez_apotheosis:ki_power_pct",
                    false),
            new Stat("energy", "dragonminez_apotheosis:energy_pct",
                    false));

    /** The ten sub stats - DMZ's own attribute-backed values. */
    private static final List<Stat> SUB = List.of(
            new Stat("max_ki", "dragonminez:max_energy", false),
            new Stat("max_stamina", "dragonminez:max_stamina", false),
            new Stat("max_poise", "dragonminez:max_poise", false),
            new Stat("health", "minecraft:generic.max_health", false),
            new Stat("melee_damage", "dragonminez:melee_damage", false),
            new Stat("strike_damage", "dragonminez:strike_damage", false),
            new Stat("ki_damage", "dragonminez:ki_damage", false),
            new Stat("defense", "dragonminez:defense", false),
            new Stat("crit_chance", "dragonminez:crit_chance", false),
            new Stat("crit_damage", "dragonminez:crit_damage", false));

    /** The three regens (PR A bridges) - half strength by ruling. */
    private static final List<Stat> REGEN = List.of(
            new Stat("health_regen",
                    "dragonminez_apotheosis:health_regen_pct", true),
            new Stat("stamina_regen",
                    "dragonminez_apotheosis:stamina_regen_pct", true),
            new Stat("ki_regen",
                    "dragonminez_apotheosis:energy_regen_pct", true));

    /** All 19 stats, the set the file counts are derived from. */
    private static final List<Stat> STATS;

    static {
        List<Stat> all = new ArrayList<>(MAIN);
        all.addAll(SUB);
        all.addAll(REGEN);
        STATS = List.copyOf(all);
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

    /** The ladder a stat's rows ride, slot index in, values out. */
    private static double[] ladder(Stat stat, int slot) {
        return (stat.regen() ? HALF : FULL)[slot];
    }

    /** The 76 affix file names the pack must carry, sorted. */
    private static Set<String> expectedAffixes() {
        Set<String> expected = new TreeSet<>();
        for (Stat stat : STATS) {
            for (String slot : SLOTS) {
                expected.add(stat.key() + "_" + slot + ".json");
            }
        }
        return expected;
    }

    /** The 19 gem file names the pack must carry, sorted. */
    private static Set<String> expectedGems() {
        Set<String> expected = new TreeSet<>();
        for (Stat stat : STATS) {
            expected.add(stat.key() + ".json");
        }
        return expected;
    }

    @Test
    void thePackShipsNoStockNamespaceOverrides() throws IOException {
        Set<String> stock = new TreeSet<>();
        for (String name : shippedEntries().keySet()) {
            if (name.startsWith(STOCK) && !name.startsWith(BOSSES_ROOT)
                    && name.endsWith(".json")) {
                stock.add(name);
            }
        }
        assertTrue(stock.isEmpty(),
                "#15 retires the D6 rows; the pack may override no stock "
                        + "file, found " + stock);
    }

    @Test
    void shipsExactlyThe76AffixesAnd19Gems() throws IOException {
        Set<String> affixes = new TreeSet<>();
        Set<String> gems = new TreeSet<>();
        Set<String> elsewhere = new TreeSet<>();
        for (String name : shippedEntries().keySet()) {
            if (name.endsWith("/")) {
                continue;
            }
            if (name.startsWith(AFFIX_ROOT)) {
                affixes.add(name.substring(AFFIX_ROOT.length()));
            } else if (name.startsWith(GEM_ROOT)) {
                gems.add(name.substring(GEM_ROOT.length()));
            } else if (name.startsWith(OURS)) {
                elsewhere.add(name);
            }
        }
        assertEquals(expectedAffixes(), affixes,
                "19 stats x 4 slots may ship exactly these affixes");
        assertEquals(expectedGems(), gems,
                "one gem per stat may ship exactly these gems");
        assertTrue(elsewhere.isEmpty(),
                "nothing else may ship in our namespace, found " + elsewhere);
    }

    @Test
    void everyAffixCarriesItsSlotLadder() throws IOException {
        Map<String, byte[]> entries = shippedEntries();
        for (Stat stat : STATS) {
            for (int i = 0; i < SLOTS.length; i++) {
                String slot = SLOTS[i];
                String where = stat.key() + "_" + slot;
                JsonObject affix =
                        entry(entries, AFFIX_ROOT + where + ".json");
                assertEquals("apotheosis:attribute",
                        affix.get("type").getAsString(), where + " type");
                assertEquals(stat.attribute(),
                        affix.get("attribute").getAsString(),
                        where + " attribute");
                assertEquals("MULTIPLY_BASE",
                        affix.get("operation").getAsString(),
                        where + " operation");
                assertLadder(where, affix.getAsJsonObject("values"),
                        ladder(stat, i));
                JsonArray types = affix.getAsJsonArray("types");
                assertEquals(1, types.size(),
                        where + " pins exactly one armor slot");
                assertEquals(slot, types.get(0).getAsString(),
                        where + " slot");
            }
        }
    }

    @Test
    void everyGemCarriesOneBonusPerSlot() throws IOException {
        Map<String, byte[]> entries = shippedEntries();
        for (Stat stat : STATS) {
            JsonObject gem = entry(entries, GEM_ROOT + stat.key() + ".json");
            assertEquals(stat.key(), gem.get("variant").getAsString(),
                    stat.key() + " variant");
            assertEquals(10, gem.get("weight").getAsInt(),
                    stat.key() + " keeps the stock common weight");
            assertEquals(0, gem.get("quality").getAsInt(),
                    stat.key() + " keeps the stock quality");
            assertTrue(gem.getAsJsonArray("dimensions").isEmpty(),
                    stat.key() + " is not dimension-gated");

            JsonArray bonuses = gem.getAsJsonArray("bonuses");
            assertEquals(SLOTS.length, bonuses.size(),
                    stat.key() + " carries one bonus per armor slot");
            for (int i = 0; i < SLOTS.length; i++) {
                String slot = SLOTS[i];
                String where = stat.key() + " " + slot;
                JsonObject bonus = bonus(gem, i);
                assertEquals("apotheosis:attribute",
                        bonus.get("type").getAsString(), where + " type");
                JsonObject gemClass = bonus.getAsJsonObject("gem_class");
                assertEquals(slot, gemClass.get("key").getAsString(),
                        where + " class key");
                JsonArray classTypes = gemClass.getAsJsonArray("types");
                assertEquals(1, classTypes.size(),
                        where + " gates exactly one armor slot");
                assertEquals(slot, classTypes.get(0).getAsString(),
                        where + " class slot");
                assertEquals(stat.attribute(),
                        bonus.get("attribute").getAsString(),
                        where + " attribute");
                assertEquals("MULTIPLY_BASE",
                        bonus.get("operation").getAsString(),
                        where + " operation");
                assertLadder(where, bonus.getAsJsonObject("values"),
                        ladder(stat, i));
            }
        }
    }

    private static JsonObject bonus(JsonObject gem, int index) {
        return gem.getAsJsonArray("bonuses").get(index).getAsJsonObject();
    }
}
//?}
