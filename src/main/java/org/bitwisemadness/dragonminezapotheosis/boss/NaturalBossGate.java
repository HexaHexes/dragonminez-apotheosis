package org.bitwisemadness.dragonminezapotheosis.boss;

//? if forge {
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.StatsCapability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
import org.bitwisemadness.dragonminezapotheosis.stats.LoreBossStats;

/**
 * The natural boss gate (issue #8, owner rulings on apotheosis#3): a
 * DMZ/Sparking boss only forms when the <em>nearest</em> player's live
 * battle power reaches {@code bossGateRatio x the boss's own canonical
 * PL} - the per-boss freshness floor (Q3 option A: weak bosses open
 * early, Beerus-tier stays gated to endgame; 0.5 on Raditz PL 1500
 * reproduces the old flat 500). The absorbed roster filter is
 * re-homed here too (Q4): only {@code allowedBossNamespaces} (and the
 * preserved dimensions) convert, and the four
 * {@code enableExtraDmz*Bosses} groups gate their bundled ids.
 *
 * <p>Battle power is the shared player helper: {@code BP = 1200 x
 * (raw/100)^1.2 x r} where raw is DMZ's {@code getBattlePowerExact}
 * (the stat-record walk) and {@code r = release / 100} (shipped cap
 * 0.5) - the same formula the sister issue calibrated against (fresh
 * anchor: raw 19.6, r 0.5 -&gt; BP ~85). A player without DMZ stats
 * reads as 0 and keeps the gate closed; no player within range leaves
 * stock behaviour (the ruling's accepted edge: the nearest player
 * alone decides). Ids with no canonical PL are never gated; spawner,
 * quest and command spawns stay outside this hook entirely (the
 * natural path only runs for natural/chunk-generation spawns, and the
 * miniboss path is scoped to the same spawn types so the ruling's
 * admin exemptions hold).</p>
 *
 * <p>{@code bossGateRatio <= 0} disables the PL gate (stock).</p>
 */
public final class NaturalBossGate {

    /** The DMZ/Sparking namespaces dmzscaling's filter allows too. */
    static final java.util.Set<String> GATED_NAMESPACES =
            java.util.Set.of("dragonminez", "dmzsparking", "dmzultra",
                    "dmzrevamp");

    /** Blocks around the spawning entity that count as "nearest". */
    static final double NEAREST_RANGE = 64.0D;

    /** The absorbed 10 bundled overworld extra bosses (Q4). */
    static final java.util.Set<String> OVERWORLD_EXTRA =
            java.util.Set.of("dragonminez:bandit",
                    "dragonminez:red_ribbon_soldier", "dragonminez:robot1",
                    "dragonminez:robot2", "dragonminez:robot3",
                    "dragonminez:evil_clone_goku",
                    "dragonminez:evil_clone_krillin",
                    "dragonminez:evil_clone_nappa",
                    "dragonminez:evil_clone_piccolo",
                    "dragonminez:evil_clone_vegeta");

    /** The absorbed 8 bundled Namek extra bosses (Q4). */
    static final java.util.Set<String> NAMEK_EXTRA =
            java.util.Set.of("dragonminez:saga_friezasoldier01",
                    "dragonminez:saga_cui", "dragonminez:saga_dodoria",
                    "dragonminez:saga_zarbon", "dragonminez:saga_zarbont1",
                    "dragonminez:saga_recoome", "dragonminez:saga_burter",
                    "dragonminez:saga_jeice");

    /** The absorbed 4 bundled Nether/Demon extra bosses (Q4). */
    static final java.util.Set<String> NETHER_DEMON_EXTRA =
            java.util.Set.of("dragonminez:saga_drgero",
                    "dragonminez:saga_a19", "dragonminez:saga_cell_jr",
                    "dragonminez:saga_dabura");

    /** The absorbed 4 bundled End/Otherworld extra bosses (Q4). */
    static final java.util.Set<String> END_OTHERWORLD_EXTRA =
            java.util.Set.of("dragonminez:saga_cooler",
                    "dragonminez:saga_cooler_5ta",
                    "dragonminez:saga_bojack_fp",
                    "dragonminez:saga_hirudegarn");

    private NaturalBossGate() {
    }

    /**
     * The gate decision for one natural spawn conversion (called by the
     * mixin; public across the {@code boss} / {@code mixin} packages).
     *
     * @param event the FinalizeSpawn Apotheosis is about to convert
     * @return true when the conversion must be skipped
     */
    public static boolean shouldSkip(MobSpawnEvent.FinalizeSpawn event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return false;
        }
        Mob entity = event.getEntity();
        String id = EntityType.getKey(entity.getType()).toString();
        String namespace = EntityType.getKey(entity.getType()).getNamespace();
        String dimension = level.dimension().location().toString();
        if (!rosterAllows(namespace, dimension,
                ServerConfig.restrictBossesToDmz(),
                java.util.List.copyOf(ServerConfig.allowedBossNamespaces()),
                ServerConfig.keepTwilightForestBosses(),
                java.util.List.copyOf(
                        ServerConfig.preservedBossDimensions()))) {
            return true;
        }
        if (!groupEnabled(id, ServerConfig.enableExtraDmzOverworldBosses(),
                ServerConfig.enableExtraDmzNamekBosses(),
                ServerConfig.enableExtraDmzNetherAndDemonBosses(),
                ServerConfig.enableExtraDmzEndAndOtherworldBosses())) {
            return true;
        }
        double ratio = ServerConfig.bossGateRatio();
        if (ratio <= 0.0D || !isGatedNamespace(namespace)) {
            return false;
        }
        Player nearest = level.getNearestPlayer(entity, NEAREST_RANGE);
        if (nearest == null) {
            return false;
        }
        double battlePower = playerBattlePower(nearest);
        Double powerLevel = LoreBossStats.powerLevel(id);
        if (!gateOpens(battlePower, powerLevel, ratio)) {
            logHoldBack(entity, battlePower, powerLevel * ratio);
            return true;
        }
        return false;
    }

    /**
     * The absorbed roster filter (apotheosis#3 Q4 re-home): allowed
     * namespaces and the preserved dimensions always convert;
     * everything else is blocked while its restrict knob is on.
     *
     * @param namespace    the converting entity's namespace
     * @param dimension    the dimension id
     * @param restrict     the path's restrict knob
     * @param allowed      the allowed namespaces
     * @param keepPreserved whether preserved dimensions are kept
     * @param preserved    the preserved dimension ids
     * @return whether the conversion may proceed
     */
    static boolean rosterAllows(String namespace, String dimension,
            boolean restrict, java.util.List<String> allowed,
            boolean keepPreserved, java.util.List<String> preserved) {
        if (!restrict || allowed.contains(namespace)) {
            return true;
        }
        return keepPreserved && preserved.contains(dimension);
    }

    /**
     * The four absorbed extra-boss group toggles (apotheosis#3 Q4):
     * ids in a disabled group never convert; every other id passes.
     *
     * @param id            the boss entity id
     * @param overworld     the 10 bundled overworld bosses
     * @param namek         the 8 bundled Namek bosses
     * @param netherDemon   the 4 bundled Nether/Demon bosses
     * @param endOtherworld the 4 bundled End/Otherworld bosses
     * @return whether the id's group is enabled
     */
    static boolean groupEnabled(String id, boolean overworld, boolean namek,
            boolean netherDemon, boolean endOtherworld) {
        if (OVERWORLD_EXTRA.contains(id)) {
            return overworld;
        }
        if (NAMEK_EXTRA.contains(id)) {
            return namek;
        }
        if (NETHER_DEMON_EXTRA.contains(id)) {
            return netherDemon;
        }
        if (END_OTHERWORLD_EXTRA.contains(id)) {
            return endOtherworld;
        }
        return true;
    }

    /**
     * The per-boss PL gate (apotheosis#3 Q3, option A): open when the
     * gate is off, the id has no canonical PL, or the nearest player's
     * battle power reaches the ratio of that PL.
     *
     * @param battlePower the nearest player's BP
     * @param powerLevel  the boss's canonical PL, or null
     * @param ratio       bossGateRatio (0 = off)
     * @return whether the conversion may proceed
     */
    static boolean gateOpens(double battlePower, Double powerLevel,
            double ratio) {
        return ratio <= 0.0D || powerLevel == null
                || battlePower >= powerLevel * ratio;
    }

    /** The namespace predicate (unit-tested without registries). */
    static boolean isGatedNamespace(String namespace) {
        return GATED_NAMESPACES.contains(namespace);
    }

    /**
     * The miniboss conversion's gate (issue #8): the same threshold as
     * the natural roll, applied to natural/chunk-generation spawns
     * only - the miniboss path has no spawn-type filter of its own, so
     * this scope is what keeps spawner and command conversions stock
     * (the ruling's admin exemptions).
     *
     * @param event the FinalizeSpawn Apotheosis may minibossify
     * @return true when the conversion must be skipped
     */
    public static boolean shouldSkipMiniboss(
            MobSpawnEvent.FinalizeSpawn event) {
        if (!gatesSpawnType(event.getSpawnType().name())) {
            return false;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return false;
        }
        // The absorbed disableVanillaApotheosisMinibosses knob rides
        // this path with the same roster semantics (apotheosis#3 Q4).
        String namespace = EntityType.getKey(
                event.getEntity().getType()).getNamespace();
        String dimension = level.dimension().location().toString();
        if (!rosterAllows(namespace, dimension,
                ServerConfig.disableVanillaApotheosisMinibosses(),
                java.util.List.copyOf(ServerConfig.allowedBossNamespaces()),
                ServerConfig.keepTwilightForestBosses(),
                java.util.List.copyOf(
                        ServerConfig.preservedBossDimensions()))) {
            return true;
        }
        return shouldSkip(event);
    }

    /**
     * The spawn types the gate applies to - the same set the natural
     * roll path scopes itself to (package-private for the unit suite).
     *
     * @param spawnType the spawn type's {@code Enum.name()}
     * @return whether this spawn type is gated
     */
    static boolean gatesSpawnType(String spawnType) {
        return "NATURAL".equals(spawnType)
                || "CHUNK_GENERATION".equals(spawnType);
    }

    /**
     * The nearest player's live BP, or 0 without DMZ stats (a fresh or
     * uncreated character keeps the gate closed).
     *
     * @param player the nearest player
     * @return the battle power
     */
    static double playerBattlePower(Player player) {
        LazyOptional<StatsData> optional = StatsProvider
                .get(StatsCapability.INSTANCE, player);
        if (!optional.isPresent()) {
            return 0.0D;
        }
        StatsData stats = optional.orElseThrow(
                () -> new IllegalStateException("no DMZ stats"));
        return bpFromRaw(stats.getBattlePowerExact(),
                stats.getResources().getPowerRelease() / 100.0D);
    }

    /**
     * The shared BP formula (the sister issue's helper): the power-level
     * curve over DMZ's raw stat walk, scaled by the release slider.
     *
     * @param raw     DMZ's exact battle power (raw stat points)
     * @param release release / 100 (shipped cap 0.5)
     * @return the player's battle power
     */
    static double bpFromRaw(double raw, double release) {
        return 1200.0D * Math.pow(raw / 100.0D, 1.2D) * release;
    }

    /** One line for the pack's logs when the gate holds a boss back. */
    private static void logHoldBack(Mob entity, double battlePower,
            double minimum) {
        org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis.LOGGER
                .info("Boss gate: {} held back at the nearest player's "
                        + "BP {} < {}", EntityType.getKey(entity.getType()),
                        Math.round(battlePower), Math.round(minimum));
    }
}
//?}
