package org.bitwisemadness.dragonminezapotheosis.patch;

/**
 * One lore correction category (charter rule: every piece lands behind a
 * config knob): a named group applied by {@link ApotheosisPatcher} on
 * every server start under the {@code patchMode} gate.
 */
public interface PatchModule {

    /**
     * Applies this category's corrections to the source mods' files -
     * idempotent, backup-first, no-op when the files or the toggle say
     * nothing should change.
     */
    void apply();
}
