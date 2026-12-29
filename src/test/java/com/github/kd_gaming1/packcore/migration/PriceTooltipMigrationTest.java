package com.github.kd_gaming1.packcore.migration;

import com.github.kd_gaming1.packcore.migration.PriceTooltipMigration.SkyblockerPrices;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PriceTooltipMigrationTest {

    /** Same field names as Skyblocker's {@code GeneralConfig.ItemTooltip}. */
    @SuppressWarnings("unused")
    private static class ItemTooltip {
        public boolean enableNPCPrice;
        public boolean enableGeorgePrice;
        public boolean enableMotesPrice;
        public boolean enableAvgBIN;
        public boolean enableLowestBIN;
        public boolean enableBazaarPrice;
        public String enableCraftingCost = "BUY_ORDER";
        public boolean enableEstimatedItemValue = true;

        ItemTooltip(String... on) throws Exception {
            for (String name : on) ItemTooltip.class.getDeclaredField(name).setBoolean(this, true);
        }

        void assertPricesOffAndRestKept() throws Exception {
            for (String name : PriceTooltipMigration.SKYBLOCKER_PRICES) {
                assertFalse(ItemTooltip.class.getDeclaredField(name).getBoolean(this), name);
            }
            assertEquals("BUY_ORDER", enableCraftingCost);
            assertTrue(enableEstimatedItemValue);
        }
    }

    /** A Skyblocker version that renamed the last price setting. */
    @SuppressWarnings("unused")
    private static class ChangedItemTooltip {
        public boolean enableNPCPrice = true;
        public boolean enableGeorgePrice = true;
        public boolean enableMotesPrice = true;
        public boolean enableAvgBIN = true;
        public boolean enableLowestBIN = true;
    }

    private static class FakeMods implements PriceTooltipMigration.Mods {
        boolean sbeCanShowPrices = true;
        boolean sbePrices;
        SkyblockerPrices skyblocker = SkyblockerPrices.SOME_ON;
        boolean skyblockerFails;
        boolean skyblockerTouched;
        boolean motesTurnedOff;

        FakeMods(boolean sbePrices) {
            this.sbePrices = sbePrices;
        }

        @Override
        public boolean sbeCanShowPrices() {
            return sbeCanShowPrices;
        }

        @Override
        public boolean sbePrices() {
            return sbePrices;
        }

        @Override
        public void setSbePrices(boolean on) {
            sbePrices = on;
        }

        @Override
        public SkyblockerPrices turnOffSkyblockerPrices() {
            if (skyblockerFails) throw new IllegalStateException("changed");
            skyblockerTouched = true;
            return skyblocker;
        }

        @Override
        public void turnOffSkyHanniMotesPrice() {
            motesTurnedOff = true;
        }
    }

    @Test
    void turnsOffEachPriceOnItsOwn() throws Exception {
        for (String name : PriceTooltipMigration.SKYBLOCKER_PRICES) {
            ItemTooltip tooltip = new ItemTooltip(name);
            assertTrue(PriceTooltipMigration.turnOffPrices(tooltip), name);
            tooltip.assertPricesOffAndRestKept();
        }
    }

    @Test
    void turnsOffSomeOrAllPrices() throws Exception {
        for (String[] on : List.of(
                new String[]{"enableGeorgePrice", "enableMotesPrice"},
                PriceTooltipMigration.SKYBLOCKER_PRICES.toArray(String[]::new))) {
            ItemTooltip tooltip = new ItemTooltip(on);
            assertTrue(PriceTooltipMigration.turnOffPrices(tooltip));
            tooltip.assertPricesOffAndRestKept();
        }
    }

    @Test
    void reportsAllPricesOff() throws Exception {
        ItemTooltip tooltip = new ItemTooltip();
        assertFalse(PriceTooltipMigration.turnOffPrices(tooltip));
        tooltip.assertPricesOffAndRestKept();
    }

    @Test
    void missingSettingChangesNothing() {
        ChangedItemTooltip tooltip = new ChangedItemTooltip();
        assertThrows(NoSuchFieldException.class, () -> PriceTooltipMigration.turnOffPrices(tooltip));
        assertTrue(tooltip.enableNPCPrice && tooltip.enableGeorgePrice && tooltip.enableMotesPrice
                && tooltip.enableAvgBIN && tooltip.enableLowestBIN);
    }

    @Test
    void skyblockerPricesOnMoveToSbe() throws Exception {
        for (boolean hadOldMigration : new boolean[]{true, false}) {
            FakeMods mods = new FakeMods(false);
            PriceTooltipMigration.migrate(mods, hadOldMigration);
            assertTrue(mods.sbePrices);
            assertTrue(mods.motesTurnedOff);
        }
    }

    @Test
    void allOffInSkyblockerTurnsSbeOff() throws Exception {
        FakeMods mods = new FakeMods(true);
        mods.skyblocker = SkyblockerPrices.ALL_OFF;
        PriceTooltipMigration.migrate(mods, true);
        assertFalse(mods.sbePrices);
        assertFalse(mods.motesTurnedOff);
    }

    @Test
    void allOffBeforeTheOldMigrationKeepsSbeAsItWas() throws Exception {
        for (boolean sbePrices : new boolean[]{true, false}) {
            FakeMods mods = new FakeMods(sbePrices);
            mods.skyblocker = SkyblockerPrices.ALL_OFF;
            PriceTooltipMigration.migrate(mods, false);
            assertEquals(sbePrices, mods.sbePrices);
            assertEquals(sbePrices, mods.motesTurnedOff);
        }
    }

    @Test
    void missingSkyblockerTurnsSbeOn() throws Exception {
        FakeMods mods = new FakeMods(false);
        mods.skyblocker = SkyblockerPrices.NOT_INSTALLED;
        PriceTooltipMigration.migrate(mods, true);
        assertTrue(mods.sbePrices);
    }

    @Test
    void sbeWithoutPricesChangesNothing() throws Exception {
        FakeMods mods = new FakeMods(false);
        mods.sbeCanShowPrices = false;
        PriceTooltipMigration.migrate(mods, true);
        assertFalse(mods.sbePrices);
        assertFalse(mods.skyblockerTouched);
        assertFalse(mods.motesTurnedOff);
    }

    @Test
    void skyblockerFailureTurnsSbeOffAndThrows() {
        FakeMods mods = new FakeMods(true);
        mods.skyblockerFails = true;
        assertThrows(IllegalStateException.class, () -> PriceTooltipMigration.migrate(mods, true));
        assertFalse(mods.sbePrices);
        assertFalse(mods.motesTurnedOff);
    }
}
