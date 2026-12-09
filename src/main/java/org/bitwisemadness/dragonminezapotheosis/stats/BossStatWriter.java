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
        }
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
        if (fallback == null) {
            return;
        }
        List<Double> stats = "LORE".equals(ServerConfig.bossStatVariant())
                ? LoreBossStats.resolve(id, fallback)
                : fallback;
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

    /** The triple, base-replaced; health is re-centred after the swap. */
    private static void apply(LivingEntity living, List<Double> stats) {
        setBase(living, Attributes.MAX_HEALTH, stats.get(0));
        living.setHealth(living.getMaxHealth());
        setBase(living, Attributes.ATTACK_DAMAGE, stats.get(1));
        setBase(living, EntityAttributes.KI_BLAST_DAMAGE.get(), stats.get(2));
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
