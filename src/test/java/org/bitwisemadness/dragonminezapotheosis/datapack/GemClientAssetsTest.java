package org.bitwisemadness.dragonminezapotheosis.datapack;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;

/**
 * Pins the client surface this mod's 19 gems need (issue #36): Apotheosis
 * resolves a gem's model as {@code apotheosis:item/gems/<id path>} with
 * the namespace hardcoded to {@code apotheosis}, so a gem shipped at
 * {@code data/dragonminez_apotheosis/gems/core/<variant>.json} needs a
 * model at {@code assets/apotheosis/models/item/gems/core/<variant>.json}
 * or it renders as the missing-resource cube. {@code GemItem} hardcodes
 * the {@code item.apotheosis.gem.} prefix in front of the gem id, so the
 * same variant needs a lang key under that prefix or the name falls back
 * to the raw key.
 *
 * <p>No PNG is authored here: every model's {@code layer0} points at a
 * stock Apotheosis sprite, which is why each one is checked against
 * {@link #STOCK_SPRITES} - the names Apotheosis 1.20.1-7.4.8 ships under
 * {@code assets/apotheosis/textures/items/gems/}. The variants are read
 * from the shipped pack rather than listed, so a gem added to the pack
 * with no model or no name fails here instead of in a player's
 * inventory.</p>
 */
class GemClientAssetsTest {

    /** This mod's gem files inside the shipped pack. */
    private static final String GEM_ROOT =
            "data/dragonminez_apotheosis/gems/core/";

    /** Where GemModel looks a core gem's model up, namespace and all. */
    private static final String MODEL_ROOT =
            "assets/apotheosis/models/item/gems/core/";

    /** Every layer0 starts here: a stock sprite, never one of ours. */
    private static final String TEXTURE_PREFIX = "apotheosis:items/gems/";

    /** The same sprite as a path inside the Apotheosis jar. */
    private static final String TEXTURE_ROOT =
            "assets/apotheosis/textures/items/gems/";

    /** The prefix GemItem hardcodes in front of the gem's id. */
    private static final String NAME_PREFIX =
            "item.apotheosis.gem.dragonminez_apotheosis:core/";

    /** This mod's lang file, where the display names have to land. */
    private static final String LANG =
            "assets/dragonminez_apotheosis/lang/en_us.json";

    /** The gem count the #15 set settled on; a new gem updates this. */
    private static final int GEM_COUNT = 19;

    /**
     * The gem sprites Apotheosis 1.20.1-7.4.8 ships under {@code
     * assets/apotheosis/textures/items/gems/}, plus {@code default} -
     * the sprite stock {@code models/item/gem.json} itself points at.
     * A {@code layer0} outside this set is a typo, or a texture this
     * repo would have to author itself.
     */
    private static final Set<String> STOCK_SPRITES = Set.of(
            "ballast", "blood_lord", "brawlers", "breach", "combatant",
            "default", "earth", "endersurge", "forest", "guardian",
            "inferno", "lightning", "lunar", "mageslayer", "queen",
            "royalty", "samurai", "slipstream", "solar", "splendor",
            "tyrannical", "warlord");

    @Test
    void everyGemShipsAResolvableModel() throws IOException {
        Set<String> variants = gemVariants();
        assertEquals(GEM_COUNT, variants.size(),
                "the gem set is exactly " + GEM_COUNT + " files");
        for (String variant : variants) {
            assertModel(variant, readJson(MODEL_ROOT + variant + ".json"));
        }
    }

    @Test
    void everyGemShipsADisplayName() throws IOException {
        JsonObject lang = readJson(LANG);
        for (String variant : gemVariants()) {
            String key = NAME_PREFIX + variant;
            assertTrue(lang.has(key), "missing lang key " + key
                    + " - GemItem falls back to the raw key");
            assertTrue(lang.get(key).getAsString().length() > 0,
                    key + " must not be blank");
        }
    }

    @Test
    void everyReusedSpriteShipsInTheApotheosisJar() throws IOException {
        for (String variant : gemVariants()) {
            String sprite = assertModel(variant,
                    readJson(MODEL_ROOT + variant + ".json"));
            String path = TEXTURE_ROOT + sprite + ".png";
            try (InputStream in = getClass().getClassLoader()
                    .getResourceAsStream(path)) {
                assertNotNull(in, path
                        + " must ship in the Apotheosis jar this reuses");
            }
        }
    }

    /** Asserts the model shape; returns the sprite it points at. */
    private static String assertModel(String where, JsonObject model) {
        JsonElement parent = model.get("parent");
        assertNotNull(parent, where + " model needs a parent");
        assertEquals("item/generated", parent.getAsString(),
                where + " model parent");
        JsonElement textures = model.get("textures");
        assertNotNull(textures, where + " model needs a textures block");
        JsonElement layer0 = textures.getAsJsonObject().get("layer0");
        assertNotNull(layer0, where + " model needs a layer0");
        String sprite = layer0.getAsString();
        assertTrue(sprite.startsWith(TEXTURE_PREFIX),
                where + " layer0 must reuse a stock sprite: " + sprite);
        String name = sprite.substring(TEXTURE_PREFIX.length());
        assertTrue(STOCK_SPRITES.contains(name),
                where + " layer0 names an unknown sprite: " + name);
        return name;
    }

    /** Reads a shipped resource as JSON, failing with its path. */
    private static JsonObject readJson(String resource) throws IOException {
        InputStream stream = GemClientAssetsTest.class.getClassLoader()
                .getResourceAsStream(resource);
        assertNotNull(stream, "the jar must ship " + resource);
        try (stream) {
            return JsonParser.parseString(new String(stream.readAllBytes(),
                    StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** The gem variants the shipped pack carries, sorted. */
    private static Set<String> gemVariants() throws IOException {
        Set<String> variants = new TreeSet<>();
        InputStream packed = GemClientAssetsTest.class.getClassLoader()
                .getResourceAsStream(BossDatapackExtractor.RESOURCE);
        assertNotNull(packed,
                "the build must embed " + BossDatapackExtractor.RESOURCE);
        try (packed; ZipInputStream zip = new ZipInputStream(packed)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (name.startsWith(GEM_ROOT) && name.endsWith(".json")) {
                    variants.add(name.substring(GEM_ROOT.length(),
                            name.length() - ".json".length()));
                }
            }
        }
        return variants;
    }
}
//?}
