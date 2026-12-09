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

/**
 * The natural boss gate (issue #8, owner ruling): a DMZ/Sparking boss
 * only forms when the <em>nearest</em> player's live battle power
 * reaches {@code minBossPower}. Pure player threshold - no boss-side
 * number is compared; vanilla Apotheosis picks, spawner/quest/command
 * spawns and non-natural miniboss conversions are outside this hook
 * entirely (the natural path only runs for natural/chunk-generation
 * spawns of the picked entity, and the miniboss path is scoped to the
 * same spawn types so the ruling's admin exemptions hold).
 *
 * <p>Battle power is the shared player helper: {@code BP = 1200 x
 * (raw/100)^1.2 x r} where raw is DMZ's {@code getBattlePowerExact}
 * (the stat-record walk) and {@code r = release / 100} (shipped cap
 * 0.5) - the same formula the sister issue calibrated against (fresh
 * anchor: raw 19.6, r 0.5 -&gt; BP ~85). A player without DMZ stats
 * reads as 0 and keeps the gate closed; no player within range leaves
 * stock behaviour (the ruling's accepted edge: the nearest player alone
 * decides). The frieza-tail pool balance stays the flagged follow-up -
 * this knob is the freshness floor only.</p>
 *
 * <p>{@code minBossPower <= 0} disables the gate (stock). The LORE
 * preset is 1500 - exact Raditz-PL parity once W1's LORE stats land
 * (mob BP = PL by construction) - set it when the pack switches.</p>
 */
public final class NaturalBossGate {

    /** The DMZ/Sparking namespaces dmzscaling's filter allows too. */
    static final java.util.Set<String> GATED_NAMESPACES =
            java.util.Set.of("dragonminez", "dmzsparking", "dmzultra",
                    "dmzrevamp");

    /** Blocks around the spawning entity that count as "nearest". */
    static final double NEAREST_RANGE = 64.0D;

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
        double minimum = ServerConfig.minBossPower();
        if (minimum <= 0.0D) {
            return false;
        }
        Mob entity = event.getEntity();
        if (!isGatedNamespace(
                EntityType.getKey(entity.getType()).getNamespace())) {
            return false;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return false;
        }
        Player nearest = level.getNearestPlayer(entity, NEAREST_RANGE);
        if (nearest == null) {
            return false;
        }
        double battlePower = playerBattlePower(nearest);
        if (battlePower < minimum) {
            logHoldBack(entity, battlePower, minimum);
            return true;
        }
        return false;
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
