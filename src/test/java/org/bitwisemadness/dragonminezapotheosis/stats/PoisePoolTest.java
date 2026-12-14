package org.bitwisemadness.dragonminezapotheosis.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pins the D5 whole-pool poise formula (apotheosis#12 comment
 * 7526181695, mechanism carried to #15): the percent completes across
 * the defense part, the share between the two parts survives every
 * growth step, and the float ceiling DMZ clamps at still holds.
 */
class PoisePoolTest {

    /** A mid pool of 125 - the ruling's reference point - stays put. */
    @Test
    void zeroPercentLeavesThePoolUntouched() {
        assertEquals(125.0F, PoisePool.wholePool(125.0F, 100.0D, 0.0D),
                1.0E-6F);
    }

    /**
     * Slice 110 (already carrying +10 %), defense 25, so the original
     * pool of 135 must grow to 137.5 - the whole pool's 10 %, not the
     * slice alone's.
     */
    @Test
    void percentCompletesAcrossTheDefensePart() {
        assertEquals(137.5F, PoisePool.wholePool(135.0F, 110.0D, 0.1D),
                1.0E-6F);
    }

    /** The defense part grows by the same percent the slice did. */
    @Test
    void shareBetweenSliceAndDefenseIsPreserved() {
        float grown = PoisePool.wholePool(135.0F, 110.0D, 0.1D);
        assertEquals(27.5F, grown - 110.0F, 1.0E-6F);
    }

    /** DMZ clamps getMaxPoise at the float ceiling; we keep it there. */
    @Test
    void clampsAtTheFloatCeiling() {
        assertEquals(Float.MAX_VALUE,
                PoisePool.wholePool(Float.MAX_VALUE, 1.0D, 2.0D));
    }
}
