package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import java.util.List;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
import org.bitwisemadness.dragonminezapotheosis.config.PatchMode;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;

/**
 * The patcher engine's hook and module registry (charter: the
 * absorbed-content path) behind its run-mode gate (issue #14): one
 * {@code ServerStartedEvent} pass runs every correction category, each
 * behind its own config toggle, after the source mods have written
 * their configs for the boot.
 *
 * <p>The {@code patchMode} master picks the stance - byte-for-byte the
 * twin of dragonminez-lore's engine: {@code always} runs the pass every
 * boot (idempotent, see {@link JsonFilePatch}); {@code once} runs a
 * single time and then rewrites the config key to {@code off}, so the
 * config file itself is the state; {@code off} runs nothing and the
 * source mods' configs stay stock. The flip happens only after the
 * whole pass completed without throwing - a failing module leaves
 * {@code once} in place to retry next boot. A module that finds no
 * files (fresh install, feature unused) is a no-op - corrections only
 * ever touch files the source mods already created.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZApotheosis.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ApotheosisPatcher {

    /** Every correction category, in application order. */
    private static final List<PatchModule> MODULES = List.of(
            new StaleEnchantingEntriesPatch(), new OrphanConfigsPatch());

    private ApotheosisPatcher() {
    }

    /**
     * Runs the enabled categories once the server has started, under
     * the current run mode.
     *
     * @param event the server, fully started
     */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        runPatchPass(MODULES);
    }

    /**
     * The mode gate and the once-flip (issue #14): {@code off} returns
     * before any module; otherwise every module runs in order, and
     * {@code once} rewrites the mode to {@code off} only after the
     * whole pass completed - a module that throws propagates and skips
     * the flip, leaving {@code once} to retry next boot. Package-private
     * so tests can drive the gate with stub modules.
     *
     * @param modules the correction categories to run, in order
     */
    static void runPatchPass(List<PatchModule> modules) {
        String mode = ServerConfig.patchMode();
        if (PatchMode.OFF.equals(mode)) {
            return;
        }
        for (PatchModule module : modules) {
            module.apply();
        }
        if (PatchMode.ONCE.equals(mode)) {
            ServerConfig.setPatchModeOff();
            DragonMineZApotheosis.LOGGER.info("patchMode: once pass "
                    + "complete - set to off; re-set to 'once' to run "
                    + "again");
        }
    }
}
//?}
