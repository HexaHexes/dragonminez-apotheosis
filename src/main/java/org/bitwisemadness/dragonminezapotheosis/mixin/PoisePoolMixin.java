package org.bitwisemadness.dragonminezapotheosis.mixin;

//? if forge {
import com.dragonminez.common.init.MainAttributes;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezapotheosis.stats.PoisePool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}

/**
 * The D5 poise carrier (apotheosis#12 comment 7526181695, mechanism
 * carried to #15): the whole-pool ruling needs a seam inside DMZ's
 * {@code getMaxPoise}, which returns the {@code MAX_POISE} attribute
 * slice plus the defense legacy units - so Apotheosis's modifier grows
 * only the slice, worth ~2 % of the endgame pool, and the ruling's
 * target (~22 % at ancient over a mid pool of 125) is unreachable
 * without completing the percent across the defense part.
 *
 * <p>This injects at the tail and rescales rather than overwrites: the
 * handler recovers the defense part as {@code old - slice} and applies
 * the bridge percent to it, which is share-preserving whole-pool
 * growth (see {@link PoisePool} for the arithmetic and why it cannot
 * double-dip). The slice the attribute already grew is left exactly as
 * DMZ computed it.</p>
 *
 * <p>Mixin rules (docs/mixin-rules.md): no {@code @Shadow} at all -
 * the owning player comes from {@code StatsData}'s own public
 * {@code getPlayer()}, plain bytecode per rule 2 - the anchor
 * {@code getMaxPoise} is declared by the target itself (rule 5), the
 * callback is {@code CallbackInfoReturnable} because the target
 * returns a float (rule 6), and {@code remap = false} marks the anchor
 * as the mod method it is, with no MC types in the {@code ()F}
 * descriptor.</p>
 */
//? if forge {
@Mixin(value = StatsData.class)
public final class PoisePoolMixin {

    private PoisePoolMixin() {
    }

    /**
     * Completes the attribute's percent across the whole poise pool. The
     * inject is cancellable - the handler rewrites the stock pool through
     * {@code setReturnValue}, and Mixin hands a non-cancellable callback
     * without the flag, which crashes the first caller (apotheosis#33).
     *
     * @param callback carries the stock pool, rewritten on return
     */
    @Inject(method = "getMaxPoise", at = @At("RETURN"), remap = false,
            cancellable = true)
    private void dragonminezapotheosis$extendWholePool(
            CallbackInfoReturnable<Float> callback) {
        Player player = ((StatsData) (Object) this).getPlayer();
        if (player == null) {
            return;
        }
        AttributeInstance instance = player.getAttribute(
                MainAttributes.MAX_POISE.get());
        if (instance == null) {
            return;
        }
        double percent = 0.0D;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.getOperation()
                    == AttributeModifier.Operation.MULTIPLY_BASE) {
                percent += modifier.getAmount();
            }
        }
        if (percent == 0.0D) {
            return;
        }
        callback.setReturnValue(PoisePool.wholePool(
                callback.getReturnValueF(), instance.getValue(), percent));
    }
}
//?}
