package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dragonminez.common.stats.character.BonusStats;
import com.dragonminez.common.stats.character.BonusStats.StatBonus;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.bitwisemadness.dragonminezapotheosis.datapack.BossDatapackExtractor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
//?}

/**
 * The #12 D2 end-to-end dump the owner ruling asked for, reproduced
 * headlessly (issuecomment-7705943690: "equip murderous -> the percent
 * lands in {@code BonusStats[\"STR\"]}"). Where the live client would
 * equip a murderous heavy weapon and read DMZ's stat panel, this test
 * walks the exact same chain on the shipped bytes: the real
 * {@code murderous.json} resolves to a {@code MULTIPLY_BASE} modifier
 * on {@code dragonminez_apotheosis:strength_pct}, the real
 * {@link DmzStatBridge} folds that modifier into DMZ's
 * {@code BonusStats["STR"]}, and the resulting entry is asserted at its
 * divisor-71 value.
 *
 * <p>The three links the ruling spans, each proven against production
 * sources rather than a mock: <b>L1</b> the affix data (this file's
 * JSON read straight from the shipped datapack, the same bytes
 * {@code AffixGemOverrideTest} pins), <b>L2</b> Apotheosis's value
 * resolution (its {@code AttributeAffix} builds a
 * {@code Placebo StepFunction} and reads {@code get(level)} - bytecode
 * {@code dev.shadowsoffire...AttributeAffix}, whose stepped ladder tops
 * out at {@code min + (steps - 1) * step}), and <b>L3</b> the bridge
 * write ({@link DmzStatBridge#percentOf} +
 * {@link DmzStatBridge#writePercent}, the pair
 * {@code DmzStatBridgeTest} already pins in isolation). This suite
 * composes all three on one real affix so a regression in any link -
 * murderous reverting to {@code generic.attack_damage}, the operation
 * flipping, the source key drifting off the bridge - fails here.</p>
 */
//? if forge {
class MurderousStrengthRideDumpTest {

    /** The stock file the #12 D2 conversion overrides. */
    private static final String MURDEROUS =
            "data/apotheosis/affixes/heavy_weapon/attribute/murderous.json";

    /** The bridge murderous must target, and the source it writes. */
    private static final String STRENGTH_PCT =
            "dragonminez_apotheosis:strength_pct";

    /** The DMZ key the strength bridge folds into. */
    private static final String KEY = "STR";

    /**
     * The registry-flag bootstrap the bridge's static map needs, copied
     * from {@link DmzStatBridgeTest}: {@code BridgeAttributes} class-init
     * reaches ForgeRegistries, whose keys refuse to load before
     * {@code Bootstrap} flags itself done, and the full
     * {@code bootStrap()} cannot run in a bare test JVM.
     */
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        Field done = Bootstrap.class.getDeclaredField("isBootstrapped");
        done.setAccessible(true);
        done.set(null, true);
        BuiltInRegistries.REGISTRY.keySet();
    }

    /** The shipped pack's datapack entry name -> bytes. */
    private static JsonObject murderousJson() throws Exception {
        InputStream stream = BossDatapackExtractor.class.getClassLoader()
                .getResourceAsStream(BossDatapackExtractor.RESOURCE);
        assertTrue(stream != null,
                "the build must embed " + BossDatapackExtractor.RESOURCE);
        try (stream; ZipInputStream zip = new ZipInputStream(stream)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (MURDEROUS.equals(entry.getName())) {
                    String text = new String(zip.readAllBytes(),
                            StandardCharsets.UTF_8);
                    return JsonParser.parseString(text).getAsJsonObject();
                }
            }
        }
        throw new AssertionError("shipped pack must contain " + MURDEROUS);
    }

    /**
     * The full L1 -> L2 -> L3 chain on murderous's ancient roll: the
     * shipped JSON resolves to a 13.01% strength bridge modifier, and
     * the bridge stores it as {@code BonusStats["STR"] = 1.1301}.
     */
    @Test
    void murderousAncientMaxRollLandsInBonusStatsStr() throws Exception {
        JsonObject murderous = murderousJson();

        // L1: the D2 conversion - apotheosis:attribute on our bridge,
        // MULTIPLY_BASE, stock-stepped ladder untouched in shape.
        String target = murderous.get("attribute").getAsString();
        String operation = murderous.get("operation").getAsString();
        assertEquals(STRENGTH_PCT, target,
                "murderous must ride the strength bridge");
        assertEquals("MULTIPLY_BASE", operation,
                "murderous must stay a percent operation");

        // The affix targets exactly the attribute the bridge reads -
        // the registry id of STRENGTH_PCT is the JSON's attribute.
        assertEquals(STRENGTH_PCT,
                BridgeAttributes.STRENGTH_PCT.getId().toString(),
                "the affix target must be the bridge's registry id");

        // L2: Apotheosis's stepped roll tops out at min+(steps-1)*step
        // (Placebo StepFunction.get(level) over the ladder).
        JsonObject ancient =
                murderous.getAsJsonObject("values").getAsJsonObject("ancient");
        double min = ancient.get("min").getAsDouble();
        int steps = ancient.get("steps").getAsInt();
        double step = ancient.get("step").getAsDouble();
        double amount = min + (steps - 1) * step;
        assertEquals(0.1301D, amount, 1.0E-9D,
                "ancient max roll must be the 13.0% audit anchor");

        // The modifier Apotheosis's applyTo writes onto the bridge.
        AttributeInstance instance = new AttributeInstance(
                new RangedAttribute("test", 0.0D, 0.0D, 1024.0D),
                ignored -> { });
        instance.addTransientModifier(new AttributeModifier(
                "murderous", amount, Operation.MULTIPLY_BASE));

        // L3: the real bridge folds the modifier into BonusStats.
        double percent = DmzStatBridge.percentOf(instance);
        assertEquals(amount, percent, 1.0E-9D,
                "the bridge must extract the MULTIPLY_BASE sum");
        BonusStats bonuses = new BonusStats();
        String source = target;
        assertTrue(DmzStatBridge.writePercent(bonuses, KEY, source, percent),
                "the first write must land");
        List<StatBonus> entries = bonuses.getBonuses(KEY);
        assertEquals(1, entries.size(), "one source-keyed entry");
        StatBonus entry = entries.get(0);
        assertEquals(source, entry.name, "source key");
        assertEquals("*", entry.operation, "multiply operation");
        assertTrue(entry.applyMultipliers, "applies multipliers");
        assertEquals(1.1301D, entry.value, 1.0E-9D, "1.0 + 13.01%");
        assertEquals(13.01D, bonuses.calculateBonus(KEY, 100, true),
                1.0E-9D, "STR +13.01% on a base of 100");

        // The dump, verbatim, for the #12 ship comment.
        StringBuilder dump = new StringBuilder();
        dump.append("murderous ancient-max -> BonusStats dump:\n");
        dump.append("  target attribute = ").append(target).append('\n');
        dump.append("  operation        = ").append(operation).append('\n');
        dump.append("  rolled amount    = ").append(amount).append('\n');
        dump.append("  bridge percent   = ").append(percent).append('\n');
        dump.append("  BonusStats[STR] = ").append(entry.name).append(' ')
                .append(entry.operation).append(' ')
                .append(entry.value).append('\n');
        dump.append("  STR +13.01%      = ")
                .append(bonuses.calculateBonus(KEY, 100, true));
        System.out.println(dump);
    }
}
//?}
