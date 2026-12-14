package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.BonusStats;
import com.dragonminez.common.stats.character.BonusStats.StatBonus;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
//?}

/**
 * The main-stat bridge (issue #15, owner directive of 2026-12-12): DMZ
 * reads its six main stats from the attribute <em>base</em> plus
 * {@code BonusStats}, so the {@code MULTIPLY_BASE} modifiers Apotheosis
 * writes onto our bridge attributes are invisible to it. This converter
 * folds the live modifier sum of each bridge into a source-keyed
 * {@code BonusStats} entry under DMZ's own keys - the exact mechanism
 * apothicdmz shipped, rebuilt here from its bytecode because its jar is
 * gone.
 *
 * <p>Trigger set mirrors the proven one: equipment change, login,
 * respawn and dimension change all <em>schedule</em> a sync, and the
 * server-side player tick drains the schedule a tick later, once
 * Apotheosis has finished re-applying affix modifiers. The write is
 * idempotent (epsilon 1e-6 change detection, remove-then-add per
 * source), so a drain that finds nothing changed sends no packet.</p>
 *
 * <p>The sweep also retires apothicdmz's frozen NBT sources: its jar is
 * gone, so player data it wrote while installed would otherwise keep
 * applying forever, on top of our new set. DMZ's own sources (racial
 * migrations and the like) never match those shapes and survive.</p>
 */
//? if forge {
@Mod.EventBusSubscriber(modid = DragonMineZApotheosis.MOD_ID)
public final class DmzStatBridge {

    /** Change detection threshold, apothicdmz's epsilon verbatim. */
    private static final double EPSILON = 1.0E-6D;

    /** Bridge attribute to DMZ {@code BonusStats} key, the six mains. */
    private static final Map<RegistryObject<Attribute>, String> MAIN =
            new LinkedHashMap<>();

    static {
        MAIN.put(BridgeAttributes.STRENGTH_PCT, "STR");
        MAIN.put(BridgeAttributes.STRIKE_POWER_PCT, "SKP");
        MAIN.put(BridgeAttributes.RESISTANCE_PCT, "DEF");
        MAIN.put(BridgeAttributes.VITALITY_PCT, "VIT");
        MAIN.put(BridgeAttributes.KI_POWER_PCT, "PWR");
        MAIN.put(BridgeAttributes.ENERGY_PCT, "ENE");
    }

    /** Every key {@code BonusStats} initializes - sweeps touch all. */
    private static final List<String> ALL_KEYS = List.of(
            "STR", "SKP", "DEF", "STM", "VIT", "PWR", "ENE");

    /**
     * The six mains as an immutable view - the bridge-to-key contract
     * the unit test pins.
     */
    static Map<RegistryObject<Attribute>, String> mainBridges() {
        return Map.copyOf(MAIN);
    }

    /** Drains scheduled on the player tick; server thread only. */
    private static final Map<UUID, Integer> PENDING = new HashMap<>();

    private DmzStatBridge() {
    }

    /**
     * Schedules a sync whenever equipped gear changes (server-side by
     * contract) - Apotheosis may still be writing its own modifiers
     * when this fires, so the drain waits a tick.
     *
     * @param event the equipment change
     */
    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            schedule(player);
        }
    }

    /**
     * Schedules a sync at login, where affix modifiers land with the
     * inventory.
     *
     * @param event the login
     */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            schedule(player);
        }
    }

    /**
     * Schedules a sync at respawn: the new body rebuilds its attribute
     * modifiers from scratch, so the bridge must re-read them.
     *
     * @param event the respawn
     */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            schedule(player);
        }
    }

    /**
     * Schedules a sync on dimension change, the proven trigger set's
     * fourth entry.
     *
     * @param event the dimension change
     */
    @SubscribeEvent
    public static void onDimensionChange(
            PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            schedule(player);
        }
    }

    /**
     * Drains one pending sync per tick on the logical server, after the
     * equip/affix pass has settled.
     *
     * @param event the player tick
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || event.side != LogicalSide.SERVER) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        Integer pending = PENDING.get(id);
        if (pending == null) {
            return;
        }
        if (pending > 1) {
            PENDING.put(id, pending - 1);
            return;
        }
        PENDING.remove(id);
        sync(player);
    }

    /**
     * Drops the schedule on logout - the UUID must not outlive the
     * session it belongs to.
     *
     * @param event the logout
     */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PENDING.remove(player.getUUID());
        }
    }

    /** Arms the one-tick drain for this player. */
    private static void schedule(ServerPlayer player) {
        PENDING.put(player.getUUID(), 1);
    }

    /**
     * The bridge write: sweep legacy sources, convert the six mains,
     * and push {@code StatsSyncS2C} to the client only when something
     * actually changed.
     *
     * @param player the player whose bridges are read
     * @return whether any stored bonus changed
     */
    static boolean sync(ServerPlayer player) {
        LazyOptional<StatsData> optional = StatsProvider
                .get(StatsCapability.INSTANCE, player);
        if (!optional.isPresent()) {
            return false;
        }
        StatsData stats = optional.orElseThrow(
                () -> new IllegalStateException("no DMZ stats"));
        BonusStats bonuses = stats.getBonusStats();
        boolean changed = sweepLegacy(bonuses);
        for (Map.Entry<RegistryObject<Attribute>, String> bridge
                : MAIN.entrySet()) {
            changed |= writeBridge(player, bonuses, bridge.getKey().get(),
                    bridge.getValue());
        }
        if (changed) {
            NetworkHandler.sendToTrackingEntityAndSelf(
                    new StatsSyncS2C(player), player);
        }
        return changed;
    }

    /** Reads one bridge off the player and writes its key. */
    private static boolean writeBridge(Player player, BonusStats bonuses,
            Attribute attribute, String key) {
        return writePercent(bonuses, key, source(attribute),
                percentOf(player, attribute));
    }

    /**
     * The summed percent on a bridge instance: every percent operation
     * contributes its raw amount, exactly apothicdmz's extraction.
     * ADDITION is out of contract - the #15 directive forbids fixed
     * bases, so a flat modifier on a bridge is not transported.
     *
     * @param instance the live bridge attribute
     * @return the summed percent
     */
    static double percentOf(AttributeInstance instance) {
        double percent = 0.0D;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.getOperation()
                    != AttributeModifier.Operation.ADDITION) {
                percent += modifier.getAmount();
            }
        }
        return percent;
    }

    /** The bridge's percent on a player, or 0 without the attribute. */
    static double percentOf(Player player, Attribute attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return 0.0D;
        }
        return percentOf(instance);
    }

    /**
     * The idempotent source-keyed write apothicdmz proved in
     * production: one entry per source, epsilon change detection, and
     * remove-then-add when the value moves.
     *
     * @param bonuses the live {@code BonusStats}
     * @param key the DMZ stat key
     * @param source our bridge attribute's registry name
     * @param percent the summed bridge percent
     * @return whether the stored bonus changed
     */
    static boolean writePercent(BonusStats bonuses, String key,
            String source, double percent) {
        double value = Math.max(0.0D, 1.0D + percent);
        boolean wanted = Math.abs(value - 1.0D) > EPSILON;
        StatBonus existing = find(bonuses, key, source);
        if (!wanted) {
            if (existing == null) {
                return false;
            }
            bonuses.removeBonus(key, source);
            return true;
        }
        if (existing != null && "*".equals(existing.operation)
                && existing.applyMultipliers
                && Math.abs(existing.value - value) <= EPSILON) {
            return false;
        }
        if (existing != null) {
            bonuses.removeBonus(key, source);
        }
        bonuses.addBonus(key, source, "*", value, true);
        return true;
    }

    /** The stored entry under our source, or null. */
    private static StatBonus find(BonusStats bonuses, String key,
            String source) {
        for (StatBonus bonus : bonuses.getBonuses(key)) {
            if (source.equals(bonus.name)) {
                return bonus;
            }
        }
        return null;
    }

    /**
     * Removes every apothicdmz source frozen in player NBT: its
     * current writer's names plus the two older generations it used to
     * migrate itself. Idempotent - absent names are a no-op - and DMZ's
     * own source names never match these shapes.
     *
     * @param bonuses the live {@code BonusStats}
     * @return whether anything was removed
     */
    static boolean sweepLegacy(BonusStats bonuses) {
        boolean changed = false;
        for (String key : ALL_KEYS) {
            for (String source : legacySources(key)) {
                if (bonuses.hasBonus(key, source)) {
                    bonuses.removeBonus(key, source);
                    changed = true;
                }
            }
        }
        return changed;
    }

    /**
     * The apothicdmz source names its StringConcatFactory recipes
     * produced: current format first ("Attribute Bonus KEY flat" /
     * "multiplier"), then the "Apothic bonus" generation and the
     * "Attributes give DMZ Power" one it swept itself.
     *
     * @param key the DMZ stat key
     * @return every legacy source that key could carry
     */
    static List<String> legacySources(String key) {
        return List.of(
                "Attribute Bonus " + key + " flat",
                "Attribute Bonus " + key + " multiplier",
                "Apothic bonus " + key,
                "Apothic bonus",
                "Attributes give DMZ Power " + key + " flat",
                "Attributes give DMZ Power " + key + " multiplier");
    }

    /**
     * A bridge's registry name - the source key of every write. An
     * unregistered attribute has no id; it also has no modifiers worth
     * writing, but the caller still gets a stable non-null source.
     */
    private static String source(Attribute attribute) {
        ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        return id == null ? attribute.toString() : id.toString();
    }
}
//?}
