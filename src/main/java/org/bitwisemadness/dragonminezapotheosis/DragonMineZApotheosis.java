package org.bitwisemadness.dragonminezapotheosis;

import com.mojang.logging.LogUtils;
//? if neoforge {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
*///?} elif forge {
import net.minecraftforge.fml.common.Mod;
 //?} else {
/*import net.fabricmc.api.ModInitializer;
 *///?}
import org.slf4j.Logger;

/**
 * Template mod entry point.
 *
 * <p>The loader differences live in the versioned comments above and below:
 * NeoForge injects the mod event bus into the constructor, Forge takes none,
 * and Fabric uses a {@code ModInitializer} entrypoint declared in
 * {@code fabric.mod.json} (the per-loader templates in
 * {@code src/main/templates/<loader>} carry each loader's metadata file).
 * Rename {@link #MOD_ID} to match {@code mod_id} in {@code gradle.properties}
 * as part of the rename checklist in the README.</p>
 */
//? if neoforge {
/*@Mod(DragonMineZApotheosis.MOD_ID)
public final class DragonMineZApotheosis {
*///?} elif forge {
@Mod(DragonMineZApotheosis.MOD_ID)
public final class DragonMineZApotheosis {
//?} else {
/*public final class DragonMineZApotheosis implements ModInitializer {
 *///?}

    public static final String MOD_ID = "dragonminez_apotheosis";
    public static final Logger LOGGER = LogUtils.getLogger();

    //? if neoforge {
    /*public DragonMineZApotheosis(IEventBus modBus) {
        LOGGER.info("DragonMine Z: Apotheosis Support initialized");
    }
    *///?} elif forge {
    public DragonMineZApotheosis() {
        LOGGER.info("DragonMine Z: Apotheosis Support initialized");
    }
     //?} else {
    /*@Override
    public void onInitialize() {
        LOGGER.info("DragonMine Z: Apotheosis Support initialized");
    }
     *///?}
}
