package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.electronwill.nightconfig.toml.TomlFormat;
import java.util.List;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
import org.junit.jupiter.api.Test;

/**
 * Pins the DEFAULT-table mirror (apotheosis#3 decision 1): rows
 * regenerate from the LORE source as 6-element rows - the triple plus
 * the armor axis at -1.0 (entity default; no canon armor numbers
 * exist, so nothing is invented) - ids the source cannot serve keep
 * their row, and a second pass writes nothing (byte-quiet by
 * construction). Value equality with the live lore table is pinned on
 * that side (BossStatLookupTest) and proven in production by the
 * mirror's own boot log.
 */
class BossStatMirrorTest {

    private static void loadTable() {
        ServerConfig.SPEC.setConfig(TomlFormat.newConfig());
    }

    @Test
    void rowsRegenerateFromTheLoreSourceWithTheArmorAxis() {
        loadTable();
        java.util.function.Function<String, List<Double>> source =
                id -> "dragonminez:saga_raditz".equals(id)
                        ? List.of(750.0D, 75.0D, 75.0D) : null;

        int changed = BossStatWriter.mirrorDefaultTable(source);
        assertEquals(1, changed,
                "only the id the source serves is rewritten");
        assertEquals(List.of(750.0D, 75.0D, 75.0D, -1.0D, -1.0D, -1.0D),
                ServerConfig.bossStat("dragonminez:saga_raditz"),
                "the LORE triple plus the armor axis at entity default");
        assertEquals(List.of(7.0e12, 7.0e11, 7.0e11, -1.0, -1.0, -1.0),
                ServerConfig.bossStat("dmzsparking:saga_jiren_fp"),
                "an id the source cannot serve keeps its row untouched");
        assertEquals(0, BossStatWriter.mirrorDefaultTable(source),
                "the second pass writes nothing (byte-quiet)");
    }
}
//?}
