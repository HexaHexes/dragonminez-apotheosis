package org.bitwisemadness.dragonminezapotheosis.mixin;

//? if forge {
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import org.bitwisemadness.dragonminezapotheosis.boss.NaturalBossGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/**
 * The natural boss gate's hook (issue #8): right before Apotheosis
 * creates the boss entity from a natural spawn, decide whether the
 * DMZ/Sparking pick may convert at the nearest player's battle power.
 * Cancelling at {@code ApothBoss.createBoss} aborts the whole
 * conversion - no boss entity, no DENY on the original spawn, no
 * cooldown started - so the original natural mob proceeds exactly as
 * stock and the next eligible roll can try again with the gate open.
 *
 * <p>Seams (the #8 ruling gates both paths): {@code BossEvents
 * .naturalBosses} at HEAD - before the cooldown check and the chance
 * roll, both of which are read-only for an aborted conversion (nothing
 * persistent happens until the boss is created at the end, where the
 * cooldown is set); the method already scopes itself to NATURAL/
 * CHUNK_GENERATION spawns (spawners, quests and commands never reach
 * it), so the ruling's exemptions hold by construction, and aborting at
 * HEAD means a gated spawn never consumes the chance roll. And {@code
 * BossEvents.minibosses} at HEAD - that path carries no spawn-type
 * filter, so the handler routes it through
 * {@code NaturalBossGate.shouldSkipMiniboss}, which gates natural/
 * chunk-generation spawns only and leaves spawner/command conversions
 * stock. The class loads with Apotheosis's event registration at mod
 * init, which applies this mixin at boot - the production boot proof
 * and the GameTest both exercise it.</p>
 *
 * <p>Mixin rules (docs/mixin-rules.md): instruction-based
 * {@code @Inject} only, {@code remap = false} (the anchor is a mod
 * method with no MC types in the descriptor - the AP cannot map mod
 * names and HEAD has nothing to map), instance handler for the
 * instance method, {@code defaultRequire 1} fails the boot loudly if
 * the seam moves with an Apotheosis update.</p>
 */
//? if forge {
@Mixin(targets = "dev.shadowsoffire.apotheosis.adventure.boss.BossEvents")
public abstract class NaturalBossGateMixin {

    private NaturalBossGateMixin() {
    }

    /**
     * Holds back a gated DMZ/Sparking conversion when the nearest
     * player is under the threshold.
     *
     * @param event the natural spawn being converted
     * @param callback the injection callback (cancelled to abort)
     */
    @Inject(method = "naturalBosses", at = @At("HEAD"), remap = false,
            cancellable = true)
    private void dragonminezapotheosis$gateBoss(
            MobSpawnEvent.FinalizeSpawn event, CallbackInfo callback) {
        if (NaturalBossGate.shouldSkip(event)) {
            callback.cancel();
        }
    }

    /**
     * Holds back a gated DMZ/Sparking miniboss conversion on natural
     * spawns; spawner and command conversions proceed untouched.
     *
     * @param event the natural spawn Apotheosis may minibossify
     * @param callback the injection callback (cancelled to abort)
     */
    @Inject(method = "minibosses", at = @At("HEAD"), remap = false,
            cancellable = true)
    private void dragonminezapotheosis$gateMiniboss(
            MobSpawnEvent.FinalizeSpawn event, CallbackInfo callback) {
        if (NaturalBossGate.shouldSkipMiniboss(event)) {
            callback.cancel();
        }
    }
}
//?}
