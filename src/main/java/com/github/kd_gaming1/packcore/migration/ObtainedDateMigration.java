package com.github.kd_gaming1.packcore.migration;

import com.github.kd_gaming1.packcore.PackCore;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Turns off Skyblocker's obtained-date tooltip line when SkyBlock Enhancements (SBE) has price
 * tooltips enabled, since SBE now shows the obtained date by default and both mods would otherwise
 * display it.
 */
final class ObtainedDateMigration {

    private static final String SKYBLOCKER_MOD_ID = "skyblocker";
    private static final String SBE_MOD_ID = "skyblock_enhancements";
    private static final String SBE_CONFIG_CLASS =
            "com.github.kd_gaming1.skyblockenhancements.config.SkyblockEnhancementsConfig";
    static final String SKYBLOCKER_FIELD = "enableObtainedDate";

    /** The settings of the other mods, so {@link #migrate} can be tested without them. */
    interface Mods {
        /** True if SBE is loaded, enabled, and has price tooltips turned on. */
        boolean sbeShowsPriceTooltips() throws Exception;

        void turnOffSkyblockerObtainedDate() throws Exception;
    }

    private ObtainedDateMigration() {}

    static void apply() throws Exception {
        migrate(new InstalledMods());
    }

    static void migrate(Mods mods) throws Exception {
        if (!mods.sbeShowsPriceTooltips()) return;
        mods.turnOffSkyblockerObtainedDate();
    }

    /** Turns off {@link #SKYBLOCKER_FIELD} on Skyblocker's {@code general.itemTooltip}. */
    static void turnOffObtainedDate(Object itemTooltip) throws Exception {
        Field field = itemTooltip.getClass().getDeclaredField(SKYBLOCKER_FIELD);
        field.setAccessible(true);
        field.setBoolean(itemTooltip, false);
    }

    private static Object getField(Object instance, String name) throws Exception {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    /** The real mods, both optional and reached by reflection. Skyblocker saves its own config. */
    private static final class InstalledMods implements Mods {

        @Override
        public boolean sbeShowsPriceTooltips() throws Exception {
            if (!FabricLoader.getInstance().isModLoaded(SBE_MOD_ID)) {
                PackCore.LOGGER.info("[Migration] SkyBlock Enhancements not loaded, leaving Skyblocker obtained date as is");
                return false;
            }
            Field enablePriceTooltips;
            try {
                enablePriceTooltips = sbeField("enablePriceTooltips");
            } catch (NoSuchFieldException e) {
                PackCore.LOGGER.warn("[Migration] This SkyBlock Enhancements version has no price tooltips, leaving Skyblocker obtained date as is");
                return false;
            }
            if (!sbeField("modEnabled").getBoolean(null)) {
                PackCore.LOGGER.info("[Migration] SkyBlock Enhancements is switched off, leaving Skyblocker obtained date as is");
                return false;
            }
            if (!enablePriceTooltips.getBoolean(null)) {
                PackCore.LOGGER.info("[Migration] SkyBlock Enhancements price tooltips are off, leaving Skyblocker obtained date as is");
                return false;
            }
            return true;
        }

        @Override
        public void turnOffSkyblockerObtainedDate() throws Exception {
            if (!FabricLoader.getInstance().isModLoaded(SKYBLOCKER_MOD_ID)) {
                PackCore.LOGGER.info("[Migration] Skyblocker not loaded, no obtained date to turn off there");
                return;
            }
            Class<?> configManager = Class.forName("de.hysky.skyblocker.config.SkyblockerConfigManager");
            Method update = configManager.getDeclaredMethod("update", Consumer.class);
            update.setAccessible(true);
            update.invoke(null, (Consumer<Object>) config -> {
                try {
                    turnOffObtainedDate(getField(getField(config, "general"), "itemTooltip"));
                } catch (Exception e) {
                    // Skyblocker saves only after this returns, so throwing also skips the save.
                    throw new IllegalStateException("Could not turn off Skyblocker's obtained date", e);
                }
            });
            PackCore.LOGGER.info("[Migration] Skyblocker: obtained date tooltip turned off");
        }

        private static Field sbeField(String name) throws Exception {
            Field field = Class.forName(SBE_CONFIG_CLASS).getDeclaredField(name);
            field.setAccessible(true);
            return field;
        }
    }
}
