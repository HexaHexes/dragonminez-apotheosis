package org.bitwisemadness.dragonminezapotheosis.patch;

//? if forge {
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.fml.loading.FMLPaths;
import org.bitwisemadness.dragonminezapotheosis.DragonMineZApotheosis;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;

/**
 * The enchanting cleanup (issue #5, ruling C): deletes the 21 entries in
 * Apotheosis's {@code enchantments.cfg} that name uninstalled mods -
 * {@code create}, {@code biomancy}, {@code supplementaries},
 * {@code mynethersdelight}, {@code tacz_eo} and
 * {@code apotheosis_modern_ragnarok} - leaving the other 79 entries
 * (including the pack's single tuned value, sweeping 8/3) byte-for-byte
 * as they are.
 *
 * <p>The file is Forge's flat {@code "id" { key = value }} config
 * format, not JSON or TOML, so the correction is a line splice: find a
 * target entry's opening line, delete through its closing brace (the
 * format is flat - a bare {@code }} line always closes the entry) plus
 * one trailing blank line, leave every other line untouched. A file the
 * source mod never wrote is a no-op, a second pass finds no target and
 * writes nothing, and the pristine bytes are backed up once through
 * {@link JsonFilePatch#backupOnce} before the first write.</p>
 *
 * <p>Gates: the engine's {@code patchMode} and this category's own
 * {@code patchStaleEnchantEntries}.</p>
 */
public final class StaleEnchantingEntriesPatch implements PatchModule {

    /** The enchanting cap table, relative to the game dir. */
    static final String CFG_PATH = "config/apotheosis/enchantments.cfg";

    /**
     * The 21 stale registry ids the ruling ordered deleted (mods not in
     * the loaded list; exact ids only - every other entry stands).
     */
    static final Set<String> STALE = Set.of(
            "create:potato_recovery",
            "create:capacity",
            "biomancy:despoil",
            "biomancy:anesthetic",
            "biomancy:surgical_precision",
            "biomancy:parasitic_metabolism",
            "biomancy:self_feeding",
            "supplementaries:stasis",
            "mynethersdelight:poaching",
            "tacz_eo:firepower",
            "tacz_eo:deep_impact",
            "tacz_eo:bullseye",
            "tacz_eo:punch_through",
            "tacz_eo:precision",
            "apotheosis_modern_ragnarok:stability",
            "apotheosis_modern_ragnarok:emergency_protector",
            "apotheosis_modern_ragnarok:riptide_warhead",
            "apotheosis_modern_ragnarok:survival_instinct",
            "apotheosis_modern_ragnarok:last_stand",
            "apotheosis_modern_ragnarok:projection_magic",
            "apotheosis_modern_ragnarok:perfect_block");

    /** An entry's opening line: {@code "registry:id" { }. */
    private static final Pattern ENTRY = Pattern.compile("^\"([^\"]+)\"\\s*\\{$");

    StaleEnchantingEntriesPatch() {
    }

    @Override
    public void apply() {
        if (!shouldApply()) {
            return;
        }
        Path file = FMLPaths.GAMEDIR.get().resolve(CFG_PATH);
        if (!Files.isRegularFile(file)) {
            DragonMineZApotheosis.LOGGER.info("Enchanting cleanup not "
                    + "run: {} is not present yet", file);
            return;
        }
        patchFile(file);
    }

    /**
     * Cleans one cap table through the patcher contract (package-private
     * for the unit suite).
     *
     * @param file the enchantments.cfg to correct
     * @return true when the file was rewritten
     */
    static boolean patchFile(Path file) {
        try {
            List<String> lines = new ArrayList<>(
                    Files.readAllLines(file, StandardCharsets.UTF_8));
            if (!correct(lines)) {
                return false;
            }
            JsonFilePatch.backupOnce(file);
            Files.writeString(file, String.join("\n", lines) + "\n",
                    StandardCharsets.UTF_8);
            DragonMineZApotheosis.LOGGER.info("Enchanting cleanup: "
                    + "removed the stale entries for uninstalled mods "
                    + "from enchantments.cfg (79 entries stand)");
            return true;
        } catch (IOException exception) {
            DragonMineZApotheosis.LOGGER.warn("Could not clean {} : {}",
                    file, exception.toString());
        } catch (RuntimeException exception) {
            DragonMineZApotheosis.LOGGER.warn("Enchanting cleanup skipped "
                    + "for {} - not a config we understand: {}", file,
                    exception.toString());
        }
        return false;
    }

    /**
     * The category toggle (issue #5, ruling C): off means the stock
     * file keeps its stale entries.
     *
     * @return whether this category should touch the filesystem
     */
    boolean shouldApply() {
        return ServerConfig.patchStaleEnchantEntries();
    }

    /**
     * The correction: delete every target entry's line range
     * (package-private for the unit suite).
     *
     * @param lines the file's lines, mutated in place
     * @return whether anything changed
     */
    static boolean correct(List<String> lines) {
        boolean changed = false;
        int index = 0;
        while (index < lines.size()) {
            Matcher entry = ENTRY.matcher(lines.get(index).trim());
            if (!entry.matches() || !STALE.contains(entry.group(1))) {
                index++;
                continue;
            }
            int closing = closingLine(lines, index);
            if (closing < 0) {
                index++;
                continue;
            }
            int deleteTo = closing;
            if (deleteTo + 1 < lines.size()
                    && lines.get(deleteTo + 1).trim().isEmpty()) {
                deleteTo++;
            }
            for (int remove = deleteTo; remove >= index; remove--) {
                lines.remove(remove);
            }
            changed = true;
        }
        return changed;
    }

    /**
     * The entry's closing line: the first bare {@code }} after the
     * open - the format is flat, so no nesting can occur.
     *
     * @param lines the file's lines
     * @param open  the entry's opening line index
     * @return the closing line index, or -1 when the entry never closes
     */
    private static int closingLine(List<String> lines, int open) {
        for (int i = open + 1; i < lines.size(); i++) {
            if ("}".equals(lines.get(i).trim())) {
                return i;
            }
        }
        return -1;
    }
}
//?}
