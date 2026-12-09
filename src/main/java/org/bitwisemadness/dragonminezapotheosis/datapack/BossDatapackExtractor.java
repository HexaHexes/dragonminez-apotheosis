package org.bitwisemadness.dragonminezapotheosis.datapack;

//? if forge {
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;

/**
 * The boss datapack extractor (issues #3 and #9): before the world loads
 * its datapacks, the ZIP embedded in this jar (built from {@code
 * src/bosspack} by the {@code bossPackZip} task) is copied to
 * {@code <world>/datapacks/dragonminez_apotheosis.zip}, where it carries
 * its own datapack id and can be {@code /datapack disable}d on its own -
 * the mod's own resources cannot be disabled individually, and a
 * world-level pack deterministically overrides same-path files any other
 * mod might ship (the #3 rarity pins must beat the source jars if they
 * ever return to the pack).
 *
 * <p>Idempotent and honest about its toggle: identical bytes are left
 * alone, updated content overwrites (a retune ships on the next start),
 * and the toggle's off state removes the extracted file so stock
 * datapack behaviour returns.</p>
 *
 * <p>Timing (the family's documented first-boot quirk, same as the twin
 * lore pack): 1.20.1 reads the world's datapacks while creating the
 * world stem - before this event fires - so the first boot writes the
 * file and the pack loads from the <em>next</em> restart on. The
 * extracted file then appears in the world's enabled pack list and stays
 * byte-stable across boots.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZApotheosis.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BossDatapackExtractor {

    /** Where the built zip rides inside this mod's jar. */
    public static final String RESOURCE =
            "bosspack/dragonminez_apotheosis_datapack.zip";

    /** The extracted file; the datapack id is this name without {@code .zip}. */
    public static final String PACK_FILE = "dragonminez_apotheosis.zip";

    private BossDatapackExtractor() {
    }

    /**
     * Extracts (or removes) the pack just before the world loads.
     *
     * @param event the server, about to start
     */
    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Path worldRoot = event.getServer().getWorldPath(LevelResource.ROOT);
        try {
            if (!ServerConfig.extractBossDatapack()) {
                if (remove(worldRoot)) {
                    DragonMineZApotheosis.LOGGER.info(
                            "Boss datapack extraction is off; removed {}",
                            packPath(worldRoot));
                }
                return;
            }
            InputStream packed = BossDatapackExtractor.class.getClassLoader()
                    .getResourceAsStream(RESOURCE);
            if (packed == null) {
                DragonMineZApotheosis.LOGGER.warn(
                        "Boss datapack missing from the jar ({}); "
                                + "nothing extracted", RESOURCE);
                return;
            }
            try (packed) {
                if (extract(worldRoot, packed.readAllBytes())) {
                    DragonMineZApotheosis.LOGGER.info(
                            "Extracted the boss datapack to {}",
                            packPath(worldRoot));
                }
            }
        } catch (IOException exception) {
            DragonMineZApotheosis.LOGGER.warn(
                    "Could not extract the boss datapack: {}",
                    exception.toString());
        }
    }

    /**
     * The extraction target: {@code <world>/datapacks/<file>}.
     *
     * @param worldRoot the world directory (the level.dat directory)
     * @return where the pack file lives
     */
    static Path packPath(Path worldRoot) {
        return worldRoot.resolve("datapacks").resolve(PACK_FILE);
    }

    /**
     * Writes the pack if needed - absent or stale bytes are written,
     * current bytes are left alone (no churn on every start).
     *
     * @param worldRoot the world directory
     * @param packed    the embedded zip's bytes
     * @return true when the file was written
     * @throws IOException write failure
     */
    static boolean extract(Path worldRoot, byte[] packed) throws IOException {
        Path directory = worldRoot.resolve("datapacks");
        Files.createDirectories(directory);
        Path target = directory.resolve(PACK_FILE);
        if (Files.exists(target)
                && Arrays.equals(Files.readAllBytes(target), packed)) {
            return false;
        }
        Files.write(target, packed);
        return true;
    }

    /**
     * Removes this mod's extracted file - and nothing else, so a foreign
     * pack in the same directory survives the toggle's off state.
     *
     * @param worldRoot the world directory
     * @return true when the file existed and was removed
     * @throws IOException delete failure
     */
    static boolean remove(Path worldRoot) throws IOException {
        return Files.deleteIfExists(packPath(worldRoot));
    }
}
//?}
