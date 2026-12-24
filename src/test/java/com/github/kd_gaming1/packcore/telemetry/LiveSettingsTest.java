package com.github.kd_gaming1.packcore.telemetry;

import org.junit.jupiter.api.Test;

import com.github.kd_gaming1.packcore.telemetry.LiveSettings.PresetSource;

import java.util.Map;

import static com.github.kd_gaming1.packcore.telemetry.LiveSettings.Reading.NOT_INSTALLED;
import static com.github.kd_gaming1.packcore.telemetry.LiveSettings.Reading.OFF;
import static com.github.kd_gaming1.packcore.telemetry.LiveSettings.Reading.ON;
import static com.github.kd_gaming1.packcore.telemetry.LiveSettings.Reading.UNREADABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LiveSettingsTest {

    @Test
    void namesMatchTheWizardOptions() {
        assertEquals("compact", LiveSettings.tabDesign(ON, OFF));
        assertEquals("fancy", LiveSettings.tabDesign(OFF, ON));
        assertEquals("skyblocker_waypoints", LiveSettings.dungeonRoutes(ON, OFF));
        assertEquals("stella", LiveSettings.dungeonRoutes(OFF, ON));
        assertEquals("circle", LiveSettings.itemBackground(true, "CIRCULAR"));
        assertEquals("square", LiveSettings.itemBackground(true, "SQUARE"));
        assertEquals("none", LiveSettings.itemBackground(false, "SQUARE"));
        assertEquals("overlay", LiveSettings.storageDesign(true));
        assertEquals("vanilla", LiveSettings.storageDesign(false));
    }

    @Test
    void combinationsTheWizardNeverSetsAreStillNamed() {
        assertEquals("both", LiveSettings.tabDesign(ON, ON));
        assertEquals("vanilla", LiveSettings.tabDesign(OFF, OFF));
        assertEquals("none", LiveSettings.dungeonRoutes(OFF, OFF));
    }

    @Test
    void aMissingModCountsAsOffButTwoMissingModsAreUnknown() {
        assertEquals("fancy", LiveSettings.tabDesign(NOT_INSTALLED, ON));
        assertEquals("vanilla", LiveSettings.tabDesign(NOT_INSTALLED, OFF));
        assertNull(LiveSettings.tabDesign(NOT_INSTALLED, NOT_INSTALLED));
    }

    @Test
    void anInstalledModThatCannotBeReadMakesTheSettingUnknown() {
        assertNull(LiveSettings.tabDesign(UNREADABLE, OFF));
        assertNull(LiveSettings.tabDesign(UNREADABLE, ON));
        assertNull(LiveSettings.dungeonRoutes(OFF, UNREADABLE));
        assertNull(LiveSettings.dungeonRoutes(NOT_INSTALLED, UNREADABLE));
    }

    @Test
    void unreadableSettingsAreLeftOutInsteadOfGuessed() {
        assertNull(LiveSettings.itemBackground(true, null));
        assertEquals(Map.of("sword_block", "enabled"), new LiveSettings()
                .put("sword_block", LiveSettings.onOff(true))
                .put("iconographic", LiveSettings.onOff(null))
                .asMap());
    }

    @Test
    void aPlayersOwnPresetNameIsNeverReported() {
        assertEquals("own", LiveSettings.configPreset("Karls secret setup.zip", PresetSource.OWN));
        assertEquals("1440p_default_configs", LiveSettings.configPreset("1440p_default_configs.zip", PresetSource.SHIPPED));
        assertEquals("none", LiveSettings.configPreset("", PresetSource.GONE));
    }

    @Test
    void aPresetFileThatIsGoneIsNotCountedAsOwn() {
        assertEquals("removed", LiveSettings.configPreset("old_shipped_preset.zip", PresetSource.GONE));
    }
}
