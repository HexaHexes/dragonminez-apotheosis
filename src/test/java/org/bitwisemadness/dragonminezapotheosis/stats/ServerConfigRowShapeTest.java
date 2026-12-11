package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.electronwill.nightconfig.toml.TomlParser;
import java.io.StringReader;
import java.util.List;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
import org.junit.jupiter.api.Test;

/**
 * Pins the production round-trip a shipped row must survive
 * (apotheosis#3 production follow-up): the world serverconfig is
 * parsed by nightconfig into ArrayLists, and the old plain
 * {@code define()} predicate compared container classes -
 * {@code ListN.isAssignableFrom(ArrayList)} is false, so every file
 * row was rejected on load, corrected back to the default, and the
 * mirror re-set it forever. Rows must define through
 * {@code defineList}, read back exactly as written, and leave the
 * mirror with nothing to regenerate.
 */
class ServerConfigRowShapeTest {

    /** A representative slice of the shipped file: plain and exponent. */
    private static final String TOML = "[bossStats]\n"
            + "\"dragonminez:saga_raditz\" = "
            + "[750.0, 75.0, 75.0, -1.0, -1.0, -1.0]\n"
            + "\"dragonminez:saga_a17\" = "
            + "[1.6E8, 1.6E7, 1.6E7, -1.0, -1.0, -1.0]\n"
            + "\"dmzsparking:saga_beerus\" = "
            + "[5.0E21, 5.0E20, 5.0E20, -1.0, -1.0, -1.0]\n";

    @Test
    void tomlParsedRowsSurviveLoadAndTheMirrorConverges() {
        var parsed = new TomlParser().parse(new StringReader(TOML));
        ServerConfig.SPEC.setConfig(parsed);

        assertEquals(List.of(750.0, 75.0, 75.0, -1.0, -1.0, -1.0),
                ServerConfig.bossStat("dragonminez:saga_raditz"),
                "the parsed ArrayList row must read back, not the "
                        + "spec default");
        assertEquals(List.of(1.6E8, 1.6E7, 1.6E7, -1.0, -1.0, -1.0),
                ServerConfig.bossStat("dragonminez:saga_a17"),
                "exponent-notation rows round-trip too");
        assertNull(ServerConfig.bossStat("dragonminez:not_in_file"),
                "ids absent from the file keep the absent-id contract");

        // The mirror's idempotence contract: with the file's own
        // triples as the source, nothing may change.
        int changed = BossStatWriter.mirrorDefaultTable(id -> {
            List<Double> row = ServerConfig.bossStat(id);
            if (row == null || row.size() < 3) {
                return null;
            }
            return List.of(row.get(0), row.get(1), row.get(2));
        });
        assertEquals(0, changed,
                "a loaded file equals its target - the mirror has "
                        + "nothing to regenerate");
    }
}
//?}
