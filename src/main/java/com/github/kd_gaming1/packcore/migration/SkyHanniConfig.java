package com.github.kd_gaming1.packcore.migration;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Reflective access to SkyHanni's live config. Only use it when SkyHanni is loaded. */
final class SkyHanniConfig {

    static final String MOD_ID = "skyhanni";

    private static final String MOD_CLASS = "at.hannibal2.skyhanni.SkyHanniMod";
    private static final String FILE_TYPE_CLASS = "at.hannibal2.skyhanni.config.ConfigFileType";

    private SkyHanniConfig() {}

    /** The root config object, {@code SkyHanniMod.feature}. */
    static Object features() throws Exception {
        return getStaticField(Class.forName(MOD_CLASS), "feature");
    }

    /** Saves through SkyHanni's own manager. 9.4+ has {@code saveConfig(type, reason, immediate)}; older versions lack the last argument. */
    static void save() throws Exception {
        Object configManager = getStaticField(Class.forName(MOD_CLASS), "configManager");
        Class<?> fileTypeClass = Class.forName(FILE_TYPE_CLASS);
        Object features = fileTypeClass.getField("FEATURES").get(null);

        Class<?> type = configManager.getClass();
        Method save;
        try {
            save = type.getMethod("saveConfig", fileTypeClass, String.class, boolean.class);
        } catch (NoSuchMethodException e) {
            type.getMethod("saveConfig", fileTypeClass, String.class).invoke(configManager, features, "packcore");
            return;
        }
        save.invoke(configManager, features, "packcore", true);
    }

    static Object getField(Object instance, String name) throws Exception {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static Object getStaticField(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(null);
    }
}
