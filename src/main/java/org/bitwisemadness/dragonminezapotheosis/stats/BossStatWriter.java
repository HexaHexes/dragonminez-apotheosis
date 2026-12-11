package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import com.dragonminez.common.init.EntityAttributes;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
import org.bitwisemadness.dragonminezapotheosis.config.PatchMode;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;

/**
 * The base-stat writer (issue #8, variant placement): at HIGHEST on
 * entity join, the configured DEFAULT (or LORE) triple replaces the
 * entity's health/melee/ki base - the absorbed apothicdmz pass
 * reimplemented with byte-for-byte guard semantics: Apotheosis loaded,
 * server side, LivingEntity, a table hit, not a DMZ quest copy, not yet
 * written (one-shot guard tag). Apotheosis's rarity modifiers then
 * compose on top (base x (1 + step)); with the #3 pins those steps are
 * x1, so the triple is what you fight at every rarity.
 *
 * <p>Variant resolution: DEFAULT reads this mod's own boss table (the
 * absorbed 23 TOML bases plus the approved Sparking roster); LORE asks
 * dragonminez-lore's lookup API and falls back to DEFAULT whenever the
 * lore mod is absent or has no value for the boss (the ruled fallback;
 * day-one LORE == DEFAULT until W1 lands).</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZApotheosis.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BossStatWriter {

    /** One-shot guard tag (apothicdmz's semantics, this mod's name). */
    static final String STATS_SET_TAG =
            "dragonminez_apotheosis_stats_configured";

    /** DMZ quest-copy tags: quest entities keep their quest stats. */
    private static final String[] QUEST_TAGS = {
        "dmz_quest_key",
        "dmz_quest_owner",
        "dmz_saga_id",
        "dmz_quest_team",
        "dmz_quest_objective_index",
    };

    private BossStatWriter() {
    }

    /**
     * One-shot LORE-table probe at server start (the owner's flip
     * directive): when the LORE variant is selected, verify the
     * reflective lookup actually reaches dragonminez-lore's table and
     * log the outcome - a silent reflection failure would otherwise
     * fall back to DEFAULT with no trace while the pack believes it is
     * fighting canonical numbers.
     *
     * @param event the server, fully started
     */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!"LORE".equals(ServerConfig.bossStatVariant())) {
            return;
        }
        List<Double> sample = LoreBossStats.resolve(
                "dragonminez:saga_raditz", null);
        if (sample == null) {
            DragonMineZApotheosis.LOGGER.warn("bossStatVariant=LORE but "
                    + "the dragonminez-lore boss table is unavailable - "
                    + "the DEFAULT fallback stays in effect");
        } else {
            DragonMineZApotheosis.LOGGER.info("bossStatVariant=LORE: the "
                    + "dragonminez-lore boss table is live (raditz -> "
                    + "{} / {} / {})", sample.get(0), sample.get(1),
                    sample.get(2));
            if (!PatchMode.OFF.equals(ServerConfig.patchMode())) {
                int changed = mirrorDefaultTable(
                        id -> LoreBossStats.resolve(id, null));
                if (changed > 0) {
                    DragonMineZApotheosis.LOGGER.info("boss table mirror: "
                            + "{} DEFAULT rows regenerated from the LORE "
                            + "source (DEFAULT == LORE)", changed);
                }
            }
        }
    }

    /**
     * The DEFAULT-table mirror (apotheosis#3 decision 1): every row the
     * spec carries regenerates from the LORE source - {@code [h, m, k]}
     * plus the armor axis at -1.0 (entity default; no canon armor
     * numbers exist, so nothing is invented). Ids the source cannot
     * serve are left untouched, and a row that already matches is never
     * set - the second boot writes nothing (byte-quiet).
     *
     * @param source the LORE triple per id (null = cannot serve)
     * @return how many rows changed
     */
    static int mirrorDefaultTable(
            java.util.function.Function<String, List<Double>> source) {
        int changed = 0;
        for (String id : ServerConfig.bossStatIds()) {
            List<Double> lore = source.apply(id);
            if (lore == null || lore.size() < 3) {
                continue;
            }
            List<Double> target = List.of(lore.get(0), lore.get(1),
                    lore.get(2), -1.0D, -1.0D, -1.0D);
            if (ServerConfig.setBossStatIfDifferent(id, target)) {
                changed++;
            }
        }
        return changed;
    }

    /**
     * Applies the configured base triple once per entity, at the highest
     * priority so the value stands before any other join-time writer.
     *
     * @param event the entity join
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        if (!ModList.get().isLoaded("apotheosis")) {
            return;
        }
        CompoundTag persistent = living.getPersistentData();
        if (persistent.contains(STATS_SET_TAG) || isQuestCopy(persistent)) {
            return;
        }
        String id = EntityType.getKey(living.getType()).toString();
        List<Double> fallback = ServerConfig.bossStat(id);
        // LORE first: the canonical table serves ids the spec table
        // has no row for (the 26 dmz_extra bosses - apotheosis#3),
        // falling back to the spec row when the lookup cannot.
        List<Double> stats = "LORE".equals(ServerConfig.bossStatVariant())
                ? LoreBossStats.resolve(id, fallback)
                : fallback;
        if (stats == null) {
            return;
        }
        apply(living, stats);
        persistent.putBoolean(STATS_SET_TAG, true);
    }

    /**
     * Whether the entity is a DMZ quest copy (quest copies keep their
     * quest stats - the absorbed mod's skip rule).
     *
     * @param persistent the entity's persistent NBT
     * @return true when any quest tag is present
     */
    static boolean isQuestCopy(CompoundTag persistent) {
        for (String tag : QUEST_TAGS) {
            if (persistent.contains(tag)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The base triple, base-replaced; health is re-centred after the
     * swap. Rows carrying the canonical table's armor axis (element 3+
     *, -1 = entity default) write armor/toughness/speed too - the
     * owner's "armor part of the canonical table" ruling; a 3-element
     * row or -1 leaves those attributes alone (no canon armor numbers
     * exist, so nothing is invented).
     *
     * @param living the boss entity
     * @param stats  [health, melee, ki] or [health, melee, ki, armor,
     *               toughness, speed]
     */
    private static void apply(LivingEntity living, List<Double> stats) {
        setBase(living, Attributes.MAX_HEALTH, stats.get(0));
        living.setHealth(living.getMaxHealth());
        setBase(living, Attributes.ATTACK_DAMAGE, stats.get(1));
        setBase(living, EntityAttributes.KI_BLAST_DAMAGE.get(), stats.get(2));
        if (stats.size() >= 6) {
            setBaseIfPresent(living, Attributes.ARMOR, stats.get(3));
            setBaseIfPresent(living, Attributes.ARMOR_TOUGHNESS,
                    stats.get(4));
            setBaseIfPresent(living, Attributes.MOVEMENT_SPEED,
                    stats.get(5));
        }
    }

    /** One armor-axis base - skipped on -1 (entity default). */
    private static void setBaseIfPresent(LivingEntity living,
            Attribute attribute, double value) {
        if (value >= 0.0D) {
            setBase(living, attribute, value);
        }
    }

    /** One attribute base - skipped when the entity lacks the attribute. */
    private static void setBase(LivingEntity living, Attribute attribute,
            double value) {
        AttributeInstance instance = living.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }
}
//?}
