package org.bitwisemadness.dragonminezapotheosis.config;

/**
 * The patcher's run modes (issue #14): the raw values the
 * {@code patchMode} config key accepts - byte-for-byte the same key,
 * values and default as the twin engine in dragonminez-lore (one design
 * across the family). {@code always} re-applies every boot, {@code once}
 * runs one pass and then rewrites itself to {@code off} - the config
 * file is the state, no marker file - and {@code off} never touches the
 * source mods' configs.
 */
public final class PatchMode {

    /** Re-apply the corrections on every server start (default). */
    public static final String ALWAYS = "always";

    /** Run one pass, then set the config key to {@link #OFF}. */
    public static final String ONCE = "once";

    /** Never touch the source mods' configs (stock). */
    public static final String OFF = "off";

    private PatchMode() {
    }

    /**
     * Whether {@code value} is one of the three modes - the config
     * validator's predicate, so a hand-edited invalid value is repaired
     * back to the default when the spec loads.
     *
     * @param value the raw config value
     * @return true for exactly the lowercase mode names
     */
    public static boolean isValidValue(Object value) {
        return ALWAYS.equals(value) || ONCE.equals(value) || OFF.equals(value);
    }
}
