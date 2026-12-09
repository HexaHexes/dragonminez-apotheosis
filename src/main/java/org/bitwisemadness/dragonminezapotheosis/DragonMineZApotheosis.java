package org.bitwisemadness.dragonminezapotheosis;

import com.mojang.logging.LogUtils;
//? if neoforge {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
*///?} elif forge {
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.bitwisemadness.dragonminezapotheosis.config.ServerConfig;
 //?} else {
/*import net.fabricmc.api.ModInitializer;
 *///?}
import org.slf4j.Logger;

/**
 * Mod entry point.
 *
 * <p>The loader differences live in the versioned comments above and below:
 * NeoForge injects the mod event bus into the constructor, Forge takes none,
 * and Fabric uses a {@code ModInitializer} entrypoint declared in
 * {@code fabric.mod.json} (the per-loader templates in
 * {@code src/main/templates/<loader>} carry each loader's metadata file).
 * The Forge constructor registers the SERVER config - the patcher's knobs
 * (issue #14). NeoForge only runs this tree's GameTest harness and Fabric
 * keeps template parity; the patcher itself is Forge-line code, exactly as
 * in the twin dragonminez-lore tree.</p>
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
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER,
                ServerConfig.SPEC, "dragonminez_apotheosis-server.toml");
    }
     //?} else {
    /*@Override
    public void onInitialize() {
        LOGGER.info("DragonMine Z: Apotheosis Support initialized");
    }
     *///?}
}
