package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dragonminez.common.stats.character.BonusStats;
import com.dragonminez.common.stats.character.BonusStats.StatBonus;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
//?}

/**
 * Pins the #15 main-stat bridge's write semantics, recovered from
 * apothicdmz's bytecode because its jar is gone: percent extraction
 * (ADDITION out of contract), the source-keyed idempotent write with
 * its 1e-6 epsilon, the frozen-source sweep that retires apothicdmz's
 * NBT while preserving foreign entries, and the six-bridge-to-key
 * contract the converter runs on.
 */
//? if forge {
class DmzStatBridgeTest {

    private static final String KEY = "STR";
    private static final String SOURCE =
            "dragonminez_apotheosis:strength_pct";

    /**
     * The bridge class's static map reaches ForgeRegistries, whose
     * class init runs through vanilla's registry keys - and those
     * refuse to load before {@code Bootstrap} flags itself done. The
     * full {@code Bootstrap.bootStrap()} cannot run in a bare test
     * JVM (it builds Forge's network channels, which need a running
     * game's event listener lists), so only the flag is set here.
     *
     * <p>The vanilla registries are then touched first, exactly like
     * production: {@code Bootstrap} reads {@code BuiltInRegistries}
     * right after setting the flag, and Forge's {@code GameData}
     * only initialises once those keys exist. Starting at
     * ForgeRegistries instead would invert that order and make
     * GameData read registry keys whose own static init is still on
     * the stack - null, mid-flight. Nothing else in this test
     * touches populated registries: {@code RegistryObject.getId()}
     * is a plain field read and the modifier extraction works on
     * bare attribute instances.</p>
     */
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        Field done = Bootstrap.class.getDeclaredField("isBootstrapped");
        done.setAccessible(true);
        done.set(null, true);
        BuiltInRegistries.REGISTRY.keySet();
    }

    /** A bare bridge instance - no entity, just the modifier list. */
    private static AttributeInstance bridge() {
        return new AttributeInstance(
                new RangedAttribute("test", 0.0D, 0.0D, 1024.0D),
                instance -> { });
    }

    @Test
    void percentSumsEveryPercentOperationAndSkipsFlat() {
        AttributeInstance instance = bridge();
        instance.addTransientModifier(new AttributeModifier("a", 0.04D,
                Operation.MULTIPLY_BASE));
        instance.addTransientModifier(new AttributeModifier("b", 0.02D,
                Operation.MULTIPLY_BASE));
        instance.addTransientModifier(new AttributeModifier("c", 5.0D,
                Operation.ADDITION));
        assertEquals(0.06D, DmzStatBridge.percentOf(instance), 1.0E-9D);
    }

    @Test
    void firstWriteStoresThePercentAndSecondWriteIsANoop() {
        BonusStats bonuses = new BonusStats();
        assertTrue(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.12D));
        assertFalse(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.12D));
        List<StatBonus> entries = bonuses.getBonuses(KEY);
        assertEquals(1, entries.size());
        StatBonus entry = entries.get(0);
        assertEquals(SOURCE, entry.name);
        assertEquals("*", entry.operation);
        assertTrue(entry.applyMultipliers);
        assertEquals(1.12D, entry.value, 1.0E-9D);
        // Consumers count each flag in its own pass - flag true gets
        // entries whose applyMultipliers is true: level x product
        // - level, so 100 x 1.12 - 100 = 12.
        assertEquals(12.0D, bonuses.calculateBonus(KEY, 100, true),
                1.0E-9D);
    }

    @Test
    void aMovedValueRewritesTheSameSource() {
        BonusStats bonuses = new BonusStats();
        assertTrue(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.02D));
        assertTrue(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.04D));
        List<StatBonus> entries = bonuses.getBonuses(KEY);
        assertEquals(1, entries.size());
        assertEquals(1.04D, entries.get(0).value, 1.0E-9D);
    }

    @Test
    void withinEpsilonNothingIsWritten() {
        BonusStats bonuses = new BonusStats();
        assertTrue(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.12D));
        assertFalse(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.12D + 1.0E-9D));
    }

    @Test
    void droppingToZeroRemovesTheEntry() {
        BonusStats bonuses = new BonusStats();
        assertTrue(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.12D));
        assertTrue(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.0D));
        assertTrue(bonuses.getBonuses(KEY).isEmpty());
        assertFalse(DmzStatBridge.writePercent(
                bonuses, KEY, SOURCE, 0.0D));
    }

    @Test
    void sweepRetiresFrozenApothicdmzSourcesAndKeepsTheRest() {
        BonusStats bonuses = new BonusStats();
        bonuses.addBonus(KEY, "Attribute Bonus STR multiplier",
                "*", 1.5D, true);
        bonuses.addBonus(KEY, "Attribute Bonus STR flat", "+", 4.0D, false);
        bonuses.addBonus(KEY, "Apothic bonus", "+", 7.0D, false);
        bonuses.addBonus(KEY, "racial:example", "+", 3.0D, false);
        assertTrue(DmzStatBridge.sweepLegacy(bonuses));
        assertFalse(DmzStatBridge.sweepLegacy(bonuses));
        List<StatBonus> entries = bonuses.getBonuses(KEY);
        assertEquals(1, entries.size());
        assertEquals("racial:example", entries.get(0).name);
    }

    @Test
    void legacySourcesCoverEveryApothicdmzRecipe() {
        List<String> sources = DmzStatBridge.legacySources("STR");
        assertEquals(6, sources.size());
        assertTrue(sources.contains("Attribute Bonus STR flat"));
        assertTrue(sources.contains("Attribute Bonus STR multiplier"));
        assertTrue(sources.contains("Apothic bonus STR"));
        assertTrue(sources.contains("Apothic bonus"));
        assertTrue(sources.contains(
                "Attributes give DMZ Power STR flat"));
        assertTrue(sources.contains(
                "Attributes give DMZ Power STR multiplier"));
    }

    @Test
    void theSixMainsMapToTheirDmzKeys() {
        Map<String, String> paths = new HashMap<>();
        DmzStatBridge.mainBridges().forEach((bridge, key) ->
                paths.put(bridge.getId().getPath(), key));
        Map<String, String> expected = new HashMap<>();
        expected.put("strength_pct", "STR");
        expected.put("strike_power_pct", "SKP");
        expected.put("resistance_pct", "DEF");
        expected.put("vitality_pct", "VIT");
        expected.put("ki_power_pct", "PWR");
        expected.put("energy_pct", "ENE");
        assertEquals(expected, paths);
    }
}
//?}
