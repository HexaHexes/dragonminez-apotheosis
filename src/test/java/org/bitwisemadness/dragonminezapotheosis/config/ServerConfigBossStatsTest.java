package org.bitwisemadness.dragonminezapotheosis.config;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.toml.TomlFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Pins the boss base-stat table (issues #8/#9): 55 approved entries
 * (23 absorbed apothicdmz TOML bases + the 32 Sparking roster), the
 * variant knob's DEFAULT, and the absent-id contract the writer relies
 * on.
 */
class ServerConfigBossStatsTest {

    private static void loadEmptyConfig() {
        ServerConfig.SPEC.setConfig(TomlFormat.newConfig());
    }

    @Test
    void theTableCarriesAll55ApprovedBosses() {
        Map<String, List<Double>> table = ServerConfig.defaultBossStats();
        assertEquals(55, table.size(),
                "23 absorbed dragonminez bases + 32 Sparking roster ids");
        table.forEach((id, stats) -> {
            assertEquals(6, stats.size(),
                    id + " is [health, melee, ki, armor, tough, speed]");
            assertTrue(stats.get(0) > 0.0D, id + " needs positive health");
            assertTrue(stats.get(1) > 0.0D, id + " needs positive melee");
            assertTrue(stats.get(2) > 0.0D, id + " needs positive ki");
        });
    }

    @Test
    void theAbsorbedAndRosterAnchorsAreExact() {
        Map<String, List<Double>> table = ServerConfig.defaultBossStats();
        assertEquals(List.of(225.0, 11.0, 20.0, -1.0, -1.0, -1.0),
                table.get("dragonminez:saga_raditz"),
                "the absorbed raditz TOML base + the armor axis");
        assertEquals(List.of(61250.0, 2550.0, 2720.0, -1.0, -1.0, -1.0),
                table.get("dragonminez:saga_a17"),
                "the absorbed a17 TOML base");
        assertEquals(List.of(7.0e12, 7.0e11, 7.0e11, -1.0, -1.0, -1.0),
                table.get("dmzsparking:saga_jiren_fp"),
                "the ToP final boss roster triple");
        assertEquals(List.of(6.0e9, 6.0e8, 6.0e8, -1.0, -1.0, -1.0),
                table.get("dmzsparking:saga_tk_kefla"),
                "Kefla at the approved 12B base reading");
        assertEquals(List.of(6.0e4, 6.0e3, 6.0e3, -1.0, -1.0, -1.0),
                table.get("dmzsparking:saga_u11_kahseral"),
                "the expansion-capture anchor");
    }

    @Test
    void theVariantDefaultsToLoreAndUnknownIdsReadNull() {
        loadEmptyConfig();
        assertEquals("LORE", ServerConfig.bossStatVariant(),
                "the flipped stance (the lore table ships as of alpha.28)");
        assertEquals(List.of(225.0, 11.0, 20.0, -1.0, -1.0, -1.0),
                ServerConfig.bossStat("dragonminez:saga_raditz"),
                "registered ids read from the live config");
        assertNull(ServerConfig.bossStat("dragonminez:not_a_boss"),
                "ids without a triple make the writer skip");
    }
}
//?}
