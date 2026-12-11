package org.bitwisemadness.dragonminezapotheosis.mixin;

//? if forge || neoforge {
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The mixin-wiring spike (charter #2, plan prerequisite): a deliberate
 * no-op injection proving this family's first forge-line mixin loads and
 * applies in a real boot - annotation processor, refmap, {@code
 * MixinConfigs} manifest on forge, {@code [[mixins]]} on NeoForge.
 *
 * <p>Target: Apotheosis's {@code BossRegistry.registerBuiltinCodecs} -
 * a method the registry itself declares, so it carries the same name in
 * dev and in the shipped (SRG) jar. The handler logs once and changes
 * nothing; once the real boss-layer work lands (#3), this class is
 * replaced by the roster filter.</p>
 *
 * <p>Seam note (found by the first production-pack boot): the original
 * target, {@code prepare}, is inherited from vanilla's
 * {@code PreparableReloadListener} - a mod class's override of a
 * vanilla method is reobfuscated to the vanilla SRG name, and the
 * annotation processor cannot map a bare {@code prepare} selector
 * against an SRG'd compile classpath (no declared method to resolve an
 * owner from). That combination only ever resolved in a dev boot, where
 * names are not obfuscated. Rule for this repo: hook methods the foreign
 * mod itself declares, with {@code remap = false}.</p>
 *
 * <p>Second production finding: {@code registerBuiltinCodecs} runs
 * during {@code BossRegistry}'s <em>class initializer</em> (static
 * {@code INSTANCE} construction), so <b>no</b> class-level logger of the
 * target - not even Apotheosis's own {@code LOGGER} field, which the
 * merged handler's name resolution hit - exists yet. The handler
 * therefore creates its logger locally; a mixin-merged static field
 * would initialize in an unspecified order relative to {@code <clinit>}
 * and reproduce the NullPointerException.</p>
 *
 * <p>Update (apotheosis#3): the roster filter this note promised is
 * homed in {@code NaturalBossGate} (conversion-time, config safely
 * loaded) rather than in this class-initializer seam - this spike
 * stays the wiring proof it was.</p>
 */
@Mixin(targets = "dev.shadowsoffire.apotheosis.adventure.boss.BossRegistry",
        remap = false)
public abstract class BossRegistrySpike {

    private BossRegistrySpike() {
    }

    /**
     * Fires when the registry registers its builtin codecs - proof of
     * life at registry init. The logger is created per call: this runs
     * inside the target's {@code <clinit>}, before any class-level
     * logger field (target or mixin-merged) is initialized.
     *
     * @param callback the injection callback
     */
    @Inject(method = "registerBuiltinCodecs", at = @At("RETURN"),
            remap = false)
    private void dragonminezapotheosis$spike(CallbackInfo callback) {
        LoggerFactory.getLogger("dragonminez_apotheosis").info(
                "[dragonminez_apotheosis] mixin spike applied: "
                        + "BossRegistry hook is live");
    }
}
//?}
