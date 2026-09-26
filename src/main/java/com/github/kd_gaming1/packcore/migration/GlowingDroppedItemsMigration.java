package com.github.kd_gaming1.packcore.migration;

import com.github.kd_gaming1.packcore.PackCore;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Enables SkyHanni's dropped-item glow for updating players. SkyHanni is an optional dependency, so
 * its config is reached reflectively and saved through its own config manager.
 */
final class GlowingDroppedItemsMigration {

    private static final String MOD_ID = "skyhanni";
    private static final String MOD_CLASS = "at.hannibal2.skyhanni.SkyHanniMod";
    private static final String FILE_TYPE_CLASS = "at.hannibal2.skyhanni.config.ConfigFileType";

    private GlowingDroppedItemsMigration() {}

    static void apply() {
        if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
            PackCore.LOGGER.info("[Migration] SkyHanni not loaded, skipping dropped-item glow enable");
            return;
        }

        try {
            Class<?> skyHanniModClass = Class.forName(MOD_CLASS);
            Object feature = getStaticField(skyHanniModClass, "feature");
            Object misc = getField(feature, "misc");
            misc.getClass().getMethod("setGlowingDroppedItems", boolean.class).invoke(misc, true);

            Object configManager = getStaticField(skyHanniModClass, "configManager");
            Class<?> fileTypeClass = Class.forName(FILE_TYPE_CLASS);
            Object features = fileTypeClass.getField("FEATURES").get(null);
            Method saveConfig = configManager.getClass().getMethod("saveConfig", fileTypeClass, String.class);
            saveConfig.invoke(configManager, features, "packcore");

            PackCore.LOGGER.info("[Migration] SkyHanni: glowingDroppedItems enabled");
        } catch (Exception e) {
            PackCore.LOGGER.warn("[Migration] SkyHanni: failed to enable glowingDroppedItems", e);
        }
    }

    private static Object getStaticField(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(null);
    }

    private static Object getField(Object instance, String name) throws Exception {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }
}
