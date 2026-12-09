package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;

/**
 * The orphan-config cleanup (issue #6, ruling D): deletes
 * {@code config/apothic_extensions-client.toml} and
 * {@code config/apothic_filter_compat-common.toml} - no jar declares
 * those mod ids and neither appears in the log. Each file is backed up
 * once beside itself before removal (the family's backup-first rule,
 * preserved for audit; a returning mod recreates its config anyway),
 * an absent file is a no-op, and a second pass finds nothing to do.
 *
 * <p>Gates: the engine's {@code patchMode} and this category's own
 * {@code patchOrphanConfigs}.</p>
 */
public final class OrphanConfigsPatch implements PatchModule {

    /** The orphan configs, relative to the game dir. */
    static final String[] ORPHANS = {
            "config/apothic_extensions-client.toml",
            "config/apothic_filter_compat-common.toml"};

    OrphanConfigsPatch() {
    }

    @Override
    public void apply() {
        if (!shouldApply()) {
            return;
        }
        Path gameDir = FMLPaths.GAMEDIR.get();
        for (String orphan : ORPHANS) {
            remove(gameDir.resolve(orphan));
        }
    }

    /**
     * The category toggle (issue #6, ruling D): off means the orphan
     * files stay where they are.
     *
     * @return whether this category should touch the filesystem
     */
    boolean shouldApply() {
        return ServerConfig.patchOrphanConfigs();
    }

    /**
     * Removes one orphan file through the patcher contract
     * (package-private for the unit suite).
     *
     * @param file the config file to remove
     * @return true when the file was removed
     */
    static boolean remove(Path file) {
        if (!Files.isRegularFile(file)) {
            return false;
        }
        try {
            JsonFilePatch.backupOnce(file);
            Files.delete(file);
            DragonMineZApotheosis.LOGGER.info("Orphan config removed: {} "
                    + "(no jar declares it; kept as {} for audit)",
                    file.getFileName(), file.getFileName() + ".bak");
            return true;
        } catch (IOException exception) {
            DragonMineZApotheosis.LOGGER.warn("Could not remove the "
                    + "orphan config {}: {}", file, exception.toString());
            return false;
        }
    }
}
//?}
