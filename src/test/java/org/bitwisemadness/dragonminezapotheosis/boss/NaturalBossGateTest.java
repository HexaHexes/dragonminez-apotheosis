package org.bitwisemadness.dragonminezapotheosis.boss;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
import org.junit.jupiter.api.Test;

/**
 * Pins the natural boss gate's pure logic (issue #8): the BP formula
 * against the sister issue's anchors (fresh 85 / all-100 3932), the
 * gated namespace set (matching dmzscaling's filter), and the knob's
 * default and off value.
 */
class NaturalBossGateTest {

    /** Loads this mod's spec with a synthetic floor, as a boot would. */
    private static void loadConfig(int minBossPower) {
        CommentedConfig config = TomlFormat.newConfig();
        config.set(ServerConfig.MIN_BOSS_POWER_KEY, minBossPower);
        ServerConfig.SPEC.setConfig(config);
    }

    @Test
    void theBpFormulaMatchesTheSisterIssuesAnchors() {
        assertEquals(85.0D, NaturalBossGate.bpFromRaw(19.6D, 0.5D), 1.0D,
                "the fresh anchor: raw 19.6 at release 50 -> BP ~85");
        assertEquals(3932.0D, NaturalBossGate.bpFromRaw(479.0D, 0.5D),
                2.0D, "the all-stats-100 anchor");
        assertEquals(0.0D, NaturalBossGate.bpFromRaw(19.6D, 0.0D), 0.0,
                "zero release means no pressure on the gate");
    }

    @Test
    void onlyTheDmzSparkingNamespacesAreGated() {
        assertTrue(NaturalBossGate.isGatedNamespace("dragonminez"));
        assertTrue(NaturalBossGate.isGatedNamespace("dmzsparking"));
        assertTrue(NaturalBossGate.isGatedNamespace("dmzultra"),
                "dmzscaling's filter carries it even while inert");
        assertTrue(NaturalBossGate.isGatedNamespace("dmzrevamp"));
        assertFalse(NaturalBossGate.isGatedNamespace("minecraft"),
                "vanilla Apotheosis bosses proceed untouched");
        assertFalse(NaturalBossGate.isGatedNamespace("apotheosis"));
    }

    @Test
    void theKnobDefaultsTo500AndZeroMeansStock() {
        loadConfig(500);
        assertEquals(500, ServerConfig.minBossPower(),
                "the approved default (raditz parity)");
        loadConfig(0);
        assertEquals(0, ServerConfig.minBossPower(),
                "0 disables the gate - the gate reads <= 0 as stock");
    }

    @Test
    void onlyNaturalAndChunkGenerationSpawnsAreGated() {
        assertTrue(NaturalBossGate.gatesSpawnType("NATURAL"));
        assertTrue(NaturalBossGate.gatesSpawnType("CHUNK_GENERATION"));
        assertFalse(NaturalBossGate.gatesSpawnType("SPAWNER"),
                "spawner conversions stay stock (ruling exemption)");
        assertFalse(NaturalBossGate.gatesSpawnType("COMMAND"),
                "the spawn_boss command stays ungated");
        assertFalse(NaturalBossGate.gatesSpawnType("SPAWN_EGG"),
                "admin egg spawns are not the natural roll");
        assertFalse(NaturalBossGate.gatesSpawnType("EVENT"),
                "plugin/summon events are not the natural roll");
    }
}
//?}
