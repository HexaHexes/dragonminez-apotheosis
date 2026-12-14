package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
//?}

/**
 * The nine bridge attributes (issue #15, owner directive of 2026-12-12):
 * Apotheosis affixes and gems can only ever write <em>attribute
 * modifiers</em>, but DMZ reads its six main stats from the attribute
 * <em>base</em> plus {@code BonusStats}, and its three regens have no
 * attributes at all. These attributes are therefore the seam our own
 * content writes into: Apotheosis applies its modifiers here, and the
 * two consumers fold them back into DMZ - {@link DmzStatBridge} converts
 * the six main-stat bridges into {@code BonusStats} entries on equipment
 * change, and {@link RegenBridge} reads the three regen bridges live on
 * DMZ's {@code ResourceRegenEvent}s.
 *
 * <p>Values are base percents: the ladder in the #15 ruling rolls up as
 * plain modifier amounts on these attributes ({@code MULTIPLY_BASE}),
 * so a bridge's live modifier sum <em>is</em> the percent the affixes
 * granted. Registered for {@code EntityType.PLAYER} only - foreign gear
 * modifiers land here too, and the converter transports whatever it
 * finds, which is exactly the apothicdmz behaviour this replaces.</p>
 */
//? if forge {
@Mod.EventBusSubscriber(modid = DragonMineZApotheosis.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BridgeAttributes {

    /** The registry the nine bridges register into. */
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES,
                    DragonMineZApotheosis.MOD_ID);

    /** The six main-stat bridges, keyed to DMZ's {@code BonusStats}. */
    public static final RegistryObject<Attribute> STRENGTH_PCT =
            registerPercent("strength_pct");
    public static final RegistryObject<Attribute> STRIKE_POWER_PCT =
            registerPercent("strike_power_pct");
    public static final RegistryObject<Attribute> RESISTANCE_PCT =
            registerPercent("resistance_pct");
    public static final RegistryObject<Attribute> VITALITY_PCT =
            registerPercent("vitality_pct");
    public static final RegistryObject<Attribute> KI_POWER_PCT =
            registerPercent("ki_power_pct");
    public static final RegistryObject<Attribute> ENERGY_PCT =
            registerPercent("energy_pct");

    /** The three regen bridges - DMZ's regens carry no attributes. */
    public static final RegistryObject<Attribute> HEALTH_REGEN_PCT =
            registerPercent("health_regen_pct");
    public static final RegistryObject<Attribute> STAMINA_REGEN_PCT =
            registerPercent("stamina_regen_pct");
    public static final RegistryObject<Attribute> ENERGY_REGEN_PCT =
            registerPercent("energy_regen_pct");

    /** Every bridge, in registration order, for the player attach. */
    private static final List<RegistryObject<Attribute>> ALL = List.of(
            STRENGTH_PCT, STRIKE_POWER_PCT, RESISTANCE_PCT, VITALITY_PCT,
            KI_POWER_PCT, ENERGY_PCT, HEALTH_REGEN_PCT, STAMINA_REGEN_PCT,
            ENERGY_REGEN_PCT);

    private BridgeAttributes() {
    }

    /**
     * Attaches the nine bridges to the player's attribute supplier - the
     * Forge event that runs after registration, so every bridge already
     * exists by the time it fires.
     *
     * @param event the per-entity-type attribute supplier map
     */
    @SubscribeEvent
    public static void onEntityAttributeModification(
            EntityAttributeModificationEvent event) {
        for (RegistryObject<Attribute> bridge : ALL) {
            Attribute attribute = bridge.get();
            if (!event.has(EntityType.PLAYER, attribute)) {
                event.add(EntityType.PLAYER, attribute);
            }
        }
    }

    /**
     * A base-percent bridge: default and floor 0 (the #15 ladder never
     * rolls negative), ceiling 1024 - a percent so far beyond any legal
     * roll that the clamp is unreachable, it only bounds corruption.
     *
     * @param name the registry path under {@code dragonminez_apotheosis}
     * @return the registered bridge
     */
    private static RegistryObject<Attribute> registerPercent(String name) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute(
                "attribute.name." + DragonMineZApotheosis.MOD_ID + "."
                        + name, 0.0D, 0.0D, 1024.0D).setSyncable(true));
    }
}
//?}
