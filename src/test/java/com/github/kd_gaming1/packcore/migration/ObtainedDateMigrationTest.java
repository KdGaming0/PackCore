package com.github.kd_gaming1.packcore.migration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ObtainedDateMigrationTest {

    /** Same field names as Skyblocker's {@code GeneralConfig.ItemTooltip}. */
    @SuppressWarnings("unused")
    private static class ItemTooltip {
        public boolean enableObtainedDate;
        public boolean enableMuseumInfo = true;
        public boolean enableEstimatedItemValue = true;

        ItemTooltip(boolean obtainedDate) {
            this.enableObtainedDate = obtainedDate;
        }
    }

    /** A Skyblocker version that removed or renamed {@code enableObtainedDate}. */
    @SuppressWarnings("unused")
    private static class ChangedItemTooltip {
        public boolean enableMuseumInfo = true;
    }

    private static class FakeMods implements ObtainedDateMigration.Mods {
        boolean sbeShowsPriceTooltips;
        boolean skyblockerTurnedOff;

        FakeMods(boolean sbeShowsPriceTooltips) {
            this.sbeShowsPriceTooltips = sbeShowsPriceTooltips;
        }

        @Override
        public boolean sbeShowsPriceTooltips() {
            return sbeShowsPriceTooltips;
        }

        @Override
        public void turnOffSkyblockerObtainedDate() {
            skyblockerTurnedOff = true;
        }
    }

    @Test
    void turnsOffObtainedDateAndKeepsOtherSettings() throws Exception {
        ItemTooltip tooltip = new ItemTooltip(true);
        ObtainedDateMigration.turnOffObtainedDate(tooltip);
        assertFalse(tooltip.enableObtainedDate);
        assertTrue(tooltip.enableMuseumInfo);
        assertTrue(tooltip.enableEstimatedItemValue);
    }

    @Test
    void missingFieldThrowsAndChangesNothing() {
        ChangedItemTooltip tooltip = new ChangedItemTooltip();
        assertThrows(NoSuchFieldException.class, () -> ObtainedDateMigration.turnOffObtainedDate(tooltip));
        assertTrue(tooltip.enableMuseumInfo);
    }

    @Test
    void sbePricesOnTurnsOffSkyblockerObtainedDate() throws Exception {
        FakeMods mods = new FakeMods(true);
        ObtainedDateMigration.migrate(mods);
        assertTrue(mods.skyblockerTurnedOff);
    }

    @Test
    void sbePricesOffLeavesSkyblockerUntouched() throws Exception {
        FakeMods mods = new FakeMods(false);
        ObtainedDateMigration.migrate(mods);
        assertFalse(mods.skyblockerTurnedOff);
    }
}
