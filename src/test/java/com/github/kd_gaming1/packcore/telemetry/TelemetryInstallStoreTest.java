package com.github.kd_gaming1.packcore.telemetry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelemetryInstallStoreTest {

    private static final long NOW = 1_800_000_000_000L;
    private static final long DAY = 24L * 60 * 60 * 1000;

    @TempDir
    Path dir;

    private TelemetryInstallStore store() {
        return new TelemetryInstallStore(dir.resolve("packcore/telemetry_install.json"));
    }

    @Test
    void idIsOnlyCreatedWhenAskedForAndThenStays() {
        assertNull(store().existingInstallId());
        String id = store().installId();
        assertEquals(id, store().installId());
        assertEquals(id, store().existingInstallId());
    }

    @Test
    void sendsOnChangeAndAfterNinetyDaysButNotInBetween() {
        assertTrue(store().shouldSend("a", NOW, true));
        store().markSent("a", NOW, List.of(), true);
        assertFalse(store().shouldSend("a", NOW + 89 * DAY, true));
        assertTrue(store().shouldSend("a", NOW + 90 * DAY, true));
        assertTrue(store().shouldSend("b", NOW + 1, true));
        assertTrue(store().shouldSend("a", NOW - DAY, true), "a clock set back must not block reports");
    }

    @Test
    void withoutAnIdAnUnchangedSetupIsNeverRepeated() {
        store().markSent("a", NOW, List.of(), false);
        assertFalse(store().shouldSend("a", NOW + 400 * DAY, false));
        assertTrue(store().shouldSend("b", NOW + 1, false));
    }

    @Test
    void turningTheCountOnSendsTheSetupAgainWithAnId() {
        store().markSent("a", NOW, List.of(), false);
        assertTrue(store().shouldSend("a", NOW + 1, true));
        store().markSent("a", NOW + 1, List.of(), true);
        assertFalse(store().shouldSend("a", NOW + 2, true));
    }

    @Test
    void failuresAreSentOnceAndNewOnesKept() {
        String id = store().installId();
        store().markSent("a", NOW, List.of(), true);
        store().recordFailure("wizard_tab_design");
        store().recordFailure("wizard_tab_design");
        assertEquals(List.of("wizard_tab_design"), store().pendingFailures());
        assertTrue(store().shouldSend("a", NOW + 1, true));

        store().recordFailure("restore");
        store().markSent("a", NOW + 1, List.of("wizard_tab_design"), true);
        assertEquals(List.of("restore"), store().pendingFailures());
        assertEquals(id, store().installId());
    }

    @Test
    void onlyFixedNamesAreAcceptedAsFailures() {
        store().recordFailure("Could not open /home/someone/file");
        assertEquals(List.of(), store().pendingFailures());
    }

    @Test
    void aBrokenFileStartsFresh() throws IOException {
        String id = store().installId();
        Files.writeString(dir.resolve("packcore/telemetry_install.json"), "{not json");
        assertNotEquals(id, store().installId());
    }
}
