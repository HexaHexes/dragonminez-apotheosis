package org.bitwisemadness.dragonminezapotheosis.mixin;

//? if forge || neoforge {
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The mixin-wiring spike (charter #2, plan prerequisite): a deliberate
 * no-op injection proving this family's first forge-line mixin loads and
 * applies in a real boot - annotation processor, refmap, {@code
 * MixinConfigs} manifest on forge, {@code [[mixins]]} on NeoForge.
 *
 * <p>Target: Apotheosis's {@code BossRegistry.prepare} - the exact seam
 * dmzscaling's production mixin already uses successfully in this pack,
 * so it is proven mixin-able. The handler logs once and changes nothing;
 * once the real boss-layer work lands (#3), this class is replaced by the
 * roster filter.</p>
 */
@Mixin(targets = "dev.shadowsoffire.apotheosis.adventure.boss.BossRegistry",
        remap = false)
public abstract class BossRegistrySpike {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Fires when the boss registry finishes loading - proof of life.
     * {@code prepare} returns a {@code CompletableFuture} (Placebo's
     * {@code DynamicRegistry} inherits it from vanilla's
     * {@code PreparableReloadListener}), so the handler must take a
     * {@link CallbackInfoReturnable} - a plain {@code CallbackInfo} is a
     * hard apply-time error.
     *
     * @param callback the injection callback
     */
    @Inject(method = "prepare", at = @At("RETURN"), remap = false)
    private void dragonminezapotheosis$spike(CallbackInfoReturnable<?> callback) {
        LOGGER.info("[dragonminez_apotheosis] mixin spike applied: "
                + "BossRegistry.prepare hook is live");
    }
}
//?}
