package org.bitwisemadness.dragonminezapotheosis.stats;

/**
 * The poise whole-pool formula (D5, apotheosis#12 comment 7526181695;
 * the mechanism carries to #15): DMZ's {@code getMaxPoise} returns the
 * {@code MAX_POISE} attribute slice <em>plus</em> the defense legacy
 * units, so growing only the slice - what the attribute's modifier
 * already does - moves the endgame pool by ~2 % and breaks the share
 * between the two parts. The ruling is share-preserving whole-pool
 * growth: the attribute's percent is completed across the defense part
 * too, so both parts keep their ratio and no second modifier ever
 * double-dips.
 *
 * <p>The caller supplies the original pool and the already-scaled
 * attribute slice; the difference between them <em>is</em> the defense
 * part, so no DMZ internals are read or duplicated here - the formula
 * is pure arithmetic over three numbers and unit-tested as such.</p>
 */
public final class PoisePool {

    private PoisePool() {
    }

    /**
     * Grows the whole pool by the attribute's percent, share-
     * preserving: {@code new = old + (old - slice) * percent}, which
     * equals {@code (slice + defense) * (1 + percent)} because the
     * slice already carries the percent.
     *
     * @param current the original pool (slice + defense units)
     * @param slice the already-scaled attribute slice
     * @param percent the summed MULTIPLY_BASE amount on MAX_POISE
     * @return the grown pool, clamped to the float ceiling DMZ clamps
     *         at
     */
    public static float wholePool(float current, double slice,
            double percent) {
        double grown = current + (current - slice) * percent;
        return (float) Math.min(grown, Float.MAX_VALUE);
    }
}
