package com.github.kd_gaming1.packcore.migration;

import com.github.kd_gaming1.packcore.PackCore;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Enables SkyHanni's dropped-item glow for updating players. SkyHanni is an optional dependency, so
 * its config is reached reflectively and saved through its own config manager.
 */
final class GlowingDroppedItemsMigration {

    private GlowingDroppedItemsMigration() {}

    static void apply() throws Exception {
        if (!FabricLoader.getInstance().isModLoaded(SkyHanniConfig.MOD_ID)) {
            PackCore.LOGGER.info("[Migration] SkyHanni not loaded, skipping dropped-item glow enable");
            return;
        }

        Object misc = SkyHanniConfig.getField(SkyHanniConfig.features(), "misc");
        misc.getClass().getMethod("setGlowingDroppedItems", boolean.class).invoke(misc, true);
        SkyHanniConfig.save();

        PackCore.LOGGER.info("[Migration] SkyHanni: glowingDroppedItems enabled");
    }
}
