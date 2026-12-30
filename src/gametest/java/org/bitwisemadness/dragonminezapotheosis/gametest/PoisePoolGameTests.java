//? if forge {
package org.bitwisemadness.dragonminezapotheosis.gametest;

import com.dragonminez.common.init.MainAttributes;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
import org.bitwisemadness.dragonminezapotheosis.stats.PoisePool;

/**
 * The D5 poise whole-pool pin (apotheosis#35): the forge-gated
 * {@code PoisePoolMixin} rewrites {@code StatsData.getMaxPoise}'s return,
 * and this is the headless regression gate for the {@code cancellable}
 * flag that made the rewrite possible (apotheosis#33's crash came from a
 * non-cancellable callback - revert the flag and this test dies with it).
 *
 * <p>The pin attaches a {@code MULTIPLY_BASE} modifier to MAX_POISE on a
 * mock player whose pool has a non-empty defense part, then asserts the
 * share-preserving whole-pool growth: the attribute's slice already
 * carries the percent, so the mixin completes it across the defense units
 * ({@link PoisePool#wholePool}). An absent or inert mixin fails the
 * exact-value and growth checks; a non-cancellable callback fails the run
 * outright, exactly as #33 did.</p>
 */
@GameTestHolder(DragonMineZApotheosis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PoisePoolGameTests {

    /** The bridge percent the ruling completes across the whole pool. */
    private static final double PERCENT = 0.22D;

    private PoisePoolGameTests() {
    }

    /**
     * Attaches the percent, calls {@code getMaxPoise}, and checks the
     * result against {@link PoisePool#wholePool} fed with the mixin's own
     * inputs (the stock pool at the scaled slice, and the slice).
     *
     * @param helper the gametest scene (empty template)
     */
    @GameTest(template = "empty")
    public static void poise_percent_completes_across_whole_pool(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        StatsData data = player.getCapability(StatsCapability.INSTANCE)
                .resolve()
                .orElseThrow(() -> new IllegalStateException("StatsData capability missing"));

        // The defense legacy units are the pool part the attribute slice
        // does not cover - without them wholePool is a no-op. DEFENSE
        // enters getDefense outside scaling; powerRelease gates it.
        data.getStats().setResistance(40);
        data.getResources().setPowerRelease(100);
        AttributeInstance defense = player.getAttribute(MainAttributes.DEFENSE.get());
        if (defense != null) {
            defense.addTransientModifier(new AttributeModifier(
                    stableId("poise_pool_pin_defense"), "poise_pool_pin_defense", 100.0D,
                    AttributeModifier.Operation.ADDITION));
        }
        double defenseUnits = data.getDefenseLegacyUnits();
        if (defenseUnits <= 0.0D) {
            throw new IllegalStateException(
                    "defense legacy units must be positive for the pin, got " + defenseUnits);
        }

        AttributeInstance poise = player.getAttribute(MainAttributes.MAX_POISE.get());
        if (poise == null) {
            throw new IllegalStateException("MAX_POISE attribute missing on players");
        }
        double baseSlice = poise.getValue();
        float stock = data.getMaxPoise();

        poise.addTransientModifier(new AttributeModifier(
                stableId("poise_pool_pin"), "poise_pool_pin", PERCENT,
                AttributeModifier.Operation.MULTIPLY_BASE));
        double scaledSlice = poise.getValue();
        float grown = data.getMaxPoise();

        // The mixin's own inputs: stock = baseSlice + defense, so
        // subtracting the pre-modifier slice recovers the defense part
        // the percent must complete across.
        float stockAtScaled = (float) (scaledSlice + (stock - baseSlice));
        float expected = PoisePool.wholePool(stockAtScaled, scaledSlice, PERCENT);
        if (Math.abs(grown - expected) > 1.0E-3F) {
            throw new IllegalStateException("expected whole-pool " + expected
                    + " from PoisePool.wholePool, got " + grown);
        }
        if (grown <= stockAtScaled) {
            throw new IllegalStateException("share-preserving growth missing: pool "
                    + grown + " did not grow past the stock pool " + stockAtScaled);
        }
        helper.succeed();
    }

    /**
     * A stable modifier id per key, so re-runs and re-application never
     * double-count a transient modifier under a fresh random id.
     *
     * @param key the modifier's role name
     * @return the deterministic UUID for that role
     */
    private static UUID stableId(String key) {
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }
}
//?}
