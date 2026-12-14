package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import com.dragonminez.common.events.DMZEvent;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
//?}

/**
 * The regen bridge (issue #15, owner directive of 2026-12-12): DMZ's
 * three regens carry no attributes at all - they post
 * {@code ResourceRegenEvent}s once per 20 ticks and apply the amount
 * directly. Our three regen bridge attributes are therefore read live:
 * each listener scales the posted amount by the bridge's summed percent,
 * so an affix roll of +16.8 % health regen becomes exactly that on the
 * next regen pulse.
 *
 * <p>The ladder ruling puts regen at half strength - that is a data
 * property of PR B's affix rows, not of this transport: whatever
 * percent sits on the bridge is applied, verbatim, share-preserving
 * with the stock amount (a zero-percent bridge returns the event
 * untouched).</p>
 */
//? if forge {
@Mod.EventBusSubscriber(modid = DragonMineZApotheosis.MOD_ID)
public final class RegenBridge {

    private RegenBridge() {
    }

    /**
     * Scales DMZ's health regen pulse by the health-regen bridge.
     *
     * @param event the posted regen amount
     */
    @SubscribeEvent
    public static void onHealthRegen(DMZEvent.HealthRegenEvent event) {
        scale(event, BridgeAttributes.HEALTH_REGEN_PCT);
    }

    /**
     * Scales DMZ's ki (energy) regen pulse by the ki-regen bridge.
     *
     * @param event the posted regen amount
     */
    @SubscribeEvent
    public static void onEnergyRegen(DMZEvent.EnergyRegenEvent event) {
        scale(event, BridgeAttributes.ENERGY_REGEN_PCT);
    }

    /**
     * Scales DMZ's stamina regen pulse by the stamina-regen bridge.
     *
     * @param event the posted regen amount
     */
    @SubscribeEvent
    public static void onStaminaRegen(DMZEvent.StaminaRegenEvent event) {
        scale(event, BridgeAttributes.STAMINA_REGEN_PCT);
    }

    /** Applies one bridge's percent to one regen pulse, server side. */
    private static void scale(DMZEvent.ResourceRegenEvent event,
            RegistryObject<Attribute> bridge) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide()) {
            return;
        }
        double percent = DmzStatBridge.percentOf(player, bridge.get());
        if (percent == 0.0D) {
            return;
        }
        event.setAmount(event.getAmount() * (1.0D + percent));
    }
}
//?}
