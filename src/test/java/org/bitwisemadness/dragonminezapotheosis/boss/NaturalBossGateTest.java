package org.bitwisemadness.dragonminezapotheosis.boss;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.util.List;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
import org.junit.jupiter.api.Test;

/**
 * Pins the natural boss gate's pure logic (issue #8 + the
 * apotheosis#3 owner rulings): the BP formula against the sister
 * issue's anchors, the per-boss PL gate (Q3 option A at 0.5), the
 * re-homed absorbed roster filter and the four extra-boss group
 * toggles (Q4), the gated namespace set, the spawn-type scope, and
 * the knob defaults.
 */
class NaturalBossGateTest {

    private static final List<String> ALLOWED =
            List.of("dragonminez", "dmzultra", "dmzrevamp", "dmzsparking");
    private static final List<String> PRESERVED =
            List.of("twilightforest:twilight_forest");

    /** Loads this mod's spec with a synthetic ratio, as a boot would. */
    private static void loadConfig(double bossGateRatio) {
        CommentedConfig config = TomlFormat.newConfig();
        config.set(ServerConfig.BOSS_GATE_RATIO_KEY, bossGateRatio);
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
    void thePerBossPlGateOpensOnTheRatio() {
        assertTrue(NaturalBossGate.gateOpens(750.0D, 1500.0D, 0.5D),
                "Q3 option A at 0.5: BP 750 opens Raditz PL 1500 - the "
                        + "old flat 500 floor, per boss");
        assertFalse(NaturalBossGate.gateOpens(749.0D, 1500.0D, 0.5D),
                "just below the ratio stays closed");
        assertTrue(NaturalBossGate.gateOpens(0.0D, null, 0.5D),
                "an id with no canonical PL is never gated");
        assertTrue(NaturalBossGate.gateOpens(85.0D, 1500.0D, 0.0D),
                "0 = the gate is off (stock)");
        assertTrue(NaturalBossGate.gateOpens(50.0D, 100.0D, 0.5D),
                "a weak boss opens early - weak bosses at low BP");
        assertFalse(NaturalBossGate.gateOpens(49.0D, 100.0D, 0.5D),
                "...but one notch below the ratio stays closed");
    }

    @Test
    void theRosterFilterKeepsAllowedNamespacesAndPreservedDimensions() {
        assertTrue(NaturalBossGate.rosterAllows("dragonminez",
                "minecraft:the_end", true, ALLOWED, true, PRESERVED),
                "allowed namespaces always convert");
        assertFalse(NaturalBossGate.rosterAllows("minecraft",
                "minecraft:overworld", true, ALLOWED, true, PRESERVED),
                "vanilla Apotheosis bosses are removed (the absorbed "
                        + "restrictBossesToDmz)");
        assertTrue(NaturalBossGate.rosterAllows("twilightforest",
                "twilightforest:twilight_forest", true, ALLOWED, true,
                PRESERVED),
                "preserved dimensions keep their native bosses");
        assertFalse(NaturalBossGate.rosterAllows("twilightforest",
                "twilightforest:twilight_forest", true, ALLOWED, false,
                PRESERVED),
                "...unless keepTwilightForestBosses is off");
        assertTrue(NaturalBossGate.rosterAllows("minecraft",
                "minecraft:overworld", false, ALLOWED, true, PRESERVED),
                "restrict off = stock behaviour");
    }

    @Test
    void theFourExtraBossGroupsFollowTheirToggles() {
        assertFalse(NaturalBossGate.groupEnabled("dragonminez:robot1",
                false, true, true, true),
                "the overworld toggle blocks Robots 1-3");
        assertTrue(NaturalBossGate.groupEnabled("dragonminez:robot1",
                true, true, true, true));
        assertFalse(NaturalBossGate.groupEnabled("dragonminez:saga_zarbon",
                true, false, true, true),
                "the Namek toggle blocks Zarbon");
        assertFalse(NaturalBossGate.groupEnabled("dragonminez:saga_dabura",
                true, true, false, true),
                "the Nether/Demon toggle blocks Dabura");
        assertFalse(NaturalBossGate.groupEnabled("dragonminez:saga_cooler",
                true, true, true, false),
                "the End/Otherworld toggle blocks Cooler");
        assertTrue(NaturalBossGate.groupEnabled("dragonminez:saga_raditz",
                false, false, false, false),
                "saga bosses are never in the extra groups");
        assertEquals(10, NaturalBossGate.OVERWORLD_EXTRA.size(),
                "the absorbed 10 bundled overworld bosses");
        assertEquals(8, NaturalBossGate.NAMEK_EXTRA.size(),
                "the absorbed 8 bundled Namek bosses");
        assertEquals(4, NaturalBossGate.NETHER_DEMON_EXTRA.size(),
                "the absorbed 4 bundled Nether/Demon bosses");
        assertEquals(4, NaturalBossGate.END_OTHERWORLD_EXTRA.size(),
                "the absorbed 4 bundled End/Otherworld bosses");
    }

    @Test
    void theGateKnobDefaultsToTheRatioAndZeroMeansStock() {
        loadConfig(0.5D);
        assertEquals(0.5D, ServerConfig.bossGateRatio(), 0.0,
                "the Q3 option A default");
        loadConfig(0.0D);
        assertEquals(0.0D, ServerConfig.bossGateRatio(), 0.0,
                "0 disables the PL gate - the gate reads <= 0 as stock");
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
