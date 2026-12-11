package org.bitwisemadness.dragonminezapotheosis.config;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.electronwill.nightconfig.toml.TomlFormat;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Probe (apotheosis#3 production follow-up): a 6-element row written
 * to the world serverconfig must read back as the 6-element row - if
 * the spec's 3-element default corrects it on load, the mirror's
 * idempotence check never converges (it logs a regeneration every
 * boot even while the file stays byte-quiet).
 */
class ServerConfigRowShapeTest {

    @Test
    void aSixElementRowReadsBackAsWritten() {
        var config = TomlFormat.newConfig();
        config.set("bossStats.dragonminez:saga_raditz",
                List.of(750.0D, 75.0D, 75.0D, -1.0D, -1.0D, -1.0D));
        ServerConfig.SPEC.setConfig(config);
        assertEquals(List.of(750.0D, 75.0D, 75.0D, -1.0D, -1.0D, -1.0D),
                ServerConfig.bossStat("dragonminez:saga_raditz"),
                "the row must round-trip with its armor axis intact");
    }
}
//?}
