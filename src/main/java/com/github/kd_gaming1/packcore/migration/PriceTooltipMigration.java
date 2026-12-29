package com.github.kd_gaming1.packcore.migration;

import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import eu.midnightdust.lib.config.MidnightConfig;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Moves item prices in tooltips from Skyblocker to SkyBlock Enhancements (SBE), which has them again
 * since 2.1.0, so each price shows once. A player who had all of Skyblocker's prices off gets none
 * from SBE either.
 *
 * <p>Skyblocker's crafting cost and estimated item value stay as they are: SBE has nothing like them.
 */
final class PriceTooltipMigration {

    /**
     * The opposite migration, shipped from 5.0.6 to 6.0.4. A player without it comes from an older
     * version, where SBE showed the prices.
     */
    private static final String OLD_MIGRATION_ID = "prices-skyblocker-over-sbe";

    private static final String SKYBLOCKER_MOD_ID = "skyblocker";
    private static final String SBE_MOD_ID = "skyblock_enhancements";
    private static final String SBE_CONFIG_CLASS =
            "com.github.kd_gaming1.skyblockenhancements.config.SkyblockEnhancementsConfig";

    /** Every price line in Skyblocker's {@code general.itemTooltip} that SBE also shows. */
    static final List<String> SKYBLOCKER_PRICES = List.of(
            "enableNPCPrice",
            "enableGeorgePrice",
            "enableMotesPrice",
            "enableAvgBIN",
            "enableLowestBIN",
            "enableBazaarPrice"
    );

    /** What Skyblocker's price settings were before they were turned off. */
    enum SkyblockerPrices { NOT_INSTALLED, ALL_OFF, SOME_ON }

    /** The settings of the other mods, so {@link #migrate} can be tested without them. */
    interface Mods {
        /** False if SBE is missing, too old to have prices, or switched off as a whole. */
        boolean sbeCanShowPrices() throws Exception;

        boolean sbePrices() throws Exception;

        void setSbePrices(boolean on) throws Exception;

        SkyblockerPrices turnOffSkyblockerPrices() throws Exception;

        void turnOffSkyHanniMotesPrice() throws Exception;
    }

    private PriceTooltipMigration() {}

    static void apply() throws Exception {
        boolean hadOldMigration = ConfigMigrationRunner.parse(PackCoreConfig.appliedConfigMigrations)
                .contains(OLD_MIGRATION_ID);
        migrate(new InstalledMods(), hadOldMigration);
    }

    static void migrate(Mods mods, boolean hadOldMigration) throws Exception {
        if (!mods.sbeCanShowPrices()) return;

        SkyblockerPrices before;
        try {
            before = mods.turnOffSkyblockerPrices();
        } catch (Exception e) {
            // Skyblocker still shows its prices, so SBE must not add a second set.
            try {
                mods.setSbePrices(false);
            } catch (Exception sbeFailure) {
                e.addSuppressed(sbeFailure);
            }
            throw e;
        }

        if (before != SkyblockerPrices.ALL_OFF) {
            mods.setSbePrices(true);
        } else if (hadOldMigration) {
            mods.setSbePrices(false);
        }
        // Otherwise the prices came from SBE all along, so its setting is already the player's choice.

        if (mods.sbePrices()) mods.turnOffSkyHanniMotesPrice();
    }

    /**
     * Turns all of {@link #SKYBLOCKER_PRICES} off and returns whether any was on. Finds every field
     * first, so a missing one throws before anything has changed.
     */
    static boolean turnOffPrices(Object itemTooltip) throws Exception {
        List<Field> fields = new ArrayList<>();
        boolean anyOn = false;
        for (String name : SKYBLOCKER_PRICES) {
            Field field = itemTooltip.getClass().getDeclaredField(name);
            field.setAccessible(true);
            anyOn |= field.getBoolean(itemTooltip);
            fields.add(field);
        }
        for (Field field : fields) field.setBoolean(itemTooltip, false);
        return anyOn;
    }

    private static Object getField(Object instance, String name) throws Exception {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    /** The real mods, all optional and reached by reflection. Each one saves its own config. */
    private static final class InstalledMods implements Mods {

        @Override
        public boolean sbeCanShowPrices() throws Exception {
            if (!FabricLoader.getInstance().isModLoaded(SBE_MOD_ID)) {
                PackCore.LOGGER.info("[Migration] SkyBlock Enhancements not loaded, leaving item prices as they are");
                return false;
            }
            try {
                sbeField("enablePriceTooltips");
            } catch (NoSuchFieldException e) {
                PackCore.LOGGER.warn("[Migration] This SkyBlock Enhancements version has no item prices, leaving them as they are");
                return false;
            }
            if (!sbeField("modEnabled").getBoolean(null)) {
                PackCore.LOGGER.info("[Migration] SkyBlock Enhancements is switched off, leaving item prices as they are");
                return false;
            }
            return true;
        }

        @Override
        public boolean sbePrices() throws Exception {
            return sbeField("enablePriceTooltips").getBoolean(null);
        }

        @Override
        public void setSbePrices(boolean on) throws Exception {
            sbeField("enablePriceTooltips").setBoolean(null, on);
            MidnightConfig.write(SBE_MOD_ID);
            PackCore.LOGGER.info("[Migration] SkyBlock Enhancements: item prices turned {}", on ? "on" : "off");
        }

        @Override
        public SkyblockerPrices turnOffSkyblockerPrices() throws Exception {
            if (!FabricLoader.getInstance().isModLoaded(SKYBLOCKER_MOD_ID)) {
                PackCore.LOGGER.info("[Migration] Skyblocker not loaded, no item prices to turn off there");
                return SkyblockerPrices.NOT_INSTALLED;
            }
            AtomicBoolean anyOn = new AtomicBoolean();
            Class<?> configManager = Class.forName("de.hysky.skyblocker.config.SkyblockerConfigManager");
            Method update = configManager.getDeclaredMethod("update", Consumer.class);
            update.setAccessible(true);
            update.invoke(null, (Consumer<Object>) config -> {
                try {
                    anyOn.set(turnOffPrices(getField(getField(config, "general"), "itemTooltip")));
                } catch (Exception e) {
                    // Skyblocker saves only after this returns, so throwing also skips the save.
                    throw new IllegalStateException("Could not turn off Skyblocker's item prices", e);
                }
            });
            PackCore.LOGGER.info("[Migration] Skyblocker: item prices are off (before: {})",
                    anyOn.get() ? "at least one on" : "all off");
            return anyOn.get() ? SkyblockerPrices.SOME_ON : SkyblockerPrices.ALL_OFF;
        }

        @Override
        public void turnOffSkyHanniMotesPrice() throws Exception {
            if (!FabricLoader.getInstance().isModLoaded(SkyHanniConfig.MOD_ID)) return;
            Object rift = SkyHanniConfig.getField(SkyHanniConfig.features(), "rift");
            Object motes = SkyHanniConfig.getField(rift, "motes");
            motes.getClass().getMethod("setShowPrice", boolean.class).invoke(motes, false);
            SkyHanniConfig.save();
            PackCore.LOGGER.info("[Migration] SkyHanni: Motes price turned off");
        }

        private static Field sbeField(String name) throws Exception {
            Field field = Class.forName(SBE_CONFIG_CLASS).getDeclaredField(name);
            field.setAccessible(true);
            return field;
        }
    }
}
