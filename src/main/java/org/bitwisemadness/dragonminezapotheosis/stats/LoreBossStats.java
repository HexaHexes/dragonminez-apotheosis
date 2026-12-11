package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import java.lang.reflect.Method;
import java.util.List;
import net.minecraftforge.fml.ModList;

/**
 * The LORE variant's bridge to dragonminez-lore's canonical table
 * (issue #8): a soft lookup - the lore mod owns power-level data per
 * the charter, so this side only probes its API and falls back to the
 * DEFAULT triple whenever the mod is absent, the API is not yet
 * shipped, or the call fails. The contract (filed as the lore
 * follow-up): {@code org.bitwisemadness.dragonminezlore.api
 * .BossStatLookup#statFor(String) -> double[3] or null} - health,
 * melee, ki; null means no value and the caller keeps DEFAULT.
 */
public final class LoreBossStats {

    private static final String LOOKUP_CLASS =
            "org.bitwisemadness.dragonminezlore.api.BossStatLookup";
    private static final String LOOKUP_METHOD = "statFor";

    private LoreBossStats() {
    }

    /**
     * The LORE triple for a boss id, or the DEFAULT when the lore
     * table cannot serve it (the ruled fallback chain).
     *
     * @param id        the boss entity id
     * @param fallback the DEFAULT triple
     * @return the value to apply
     */
    static List<Double> resolve(String id, List<Double> fallback) {
        double[] lore = lookup(id);
        if (lore == null || lore.length < 3) {
            return fallback;
        }
        return List.of(lore[0], lore[1], lore[2]);
    }

    /** The raw lore value, or null on any absence or failure. */
    private static double[] lookup(String id) {
        try {
            if (!ModList.get().isLoaded("dragonminez_lore")) {
                return null;
            }
            Class<?> lookup = Class.forName(LOOKUP_CLASS);
            Method method = lookup.getMethod(LOOKUP_METHOD, String.class);
            Object value = method.invoke(null, id);
            return value instanceof double[] triple ? triple : null;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            return null;
        }
    }

    /**
     * The canonical power level for a boss id (the gate's per-boss
     * input, apotheosis#3 Q3), or null when the lore table cannot
     * serve it - same soft-probe rules as {@link #lookup}.
     *
     * @param id the boss entity id
     * @return the canonical PL, or null
     */
    public static Double powerLevel(String id) {
        try {
            if (!ModList.get().isLoaded("dragonminez_lore")) {
                return null;
            }
            Class<?> lookup = Class.forName(LOOKUP_CLASS);
            Method method = lookup.getMethod("powerLevelFor", String.class);
            Object value = method.invoke(null, id);
            return value instanceof Double powerLevel ? powerLevel : null;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            return null;
        }
    }
}
//?}
