package com.github.kd_gaming1.packcore.telemetry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelemetrySnapshotStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void hashIgnoresEventAndUserIdAndChangesWithVersionsOrDiffs() {
        TelemetryPayload wizard = new TelemetryPayload(
                TelemetryPayload.EVENT_WIZARD,
                "26.3",
                "6.0.0",
                "6.0.0",
                "user-1",
                Map.of("main_menu_design", "MODERN"),
                List.of("iris"),
                List.of("lithium"),
                List.of("DefaultPack.zip"),
                List.of("CustomPack.zip"),
                List.of("BaseShader.zip"),
                List.of("MyShader.zip"),
                1700000000000L
        );
        TelemetryPayload contentUpdate = new TelemetryPayload(
                TelemetryPayload.EVENT_CONTENT_UPDATE,
                "26.3",
                "6.0.0",
                "6.0.0",
                null,
                Map.of(),
                List.of("iris"),
                List.of("lithium"),
                List.of("DefaultPack.zip"),
                List.of("CustomPack.zip"),
                List.of("BaseShader.zip"),
                List.of("MyShader.zip"),
                1700000999999L
        );
        TelemetryPayload changedMod = new TelemetryPayload(
                TelemetryPayload.EVENT_CONTENT_UPDATE,
                "26.3",
                "6.0.0",
                "6.0.0",
                null,
                Map.of(),
                List.of("iris"),
                List.of("lithium", "sodium"),
                List.of("DefaultPack.zip"),
                List.of("CustomPack.zip"),
                List.of("BaseShader.zip"),
                List.of("MyShader.zip"),
                1700000999999L
        );
        TelemetryPayload changedVersion = new TelemetryPayload(
                TelemetryPayload.EVENT_CONTENT_UPDATE,
                "26.3",
                "6.0.1",
                "6.0.0",
                null,
                Map.of(),
                List.of("iris"),
                List.of("lithium"),
                List.of("DefaultPack.zip"),
                List.of("CustomPack.zip"),
                List.of("BaseShader.zip"),
                List.of("MyShader.zip"),
                1700000999999L
        );

        String wizardHash = TelemetrySnapshotStore.computeHash(wizard);
        assertEquals(64, wizardHash.length());
        assertEquals(wizardHash, TelemetrySnapshotStore.computeHash(contentUpdate));
        assertNotEquals(wizardHash, TelemetrySnapshotStore.computeHash(changedMod));
        assertNotEquals(wizardHash, TelemetrySnapshotStore.computeHash(changedVersion));
    }

    @Test
    void hasChangedHandlesNullBlankAndMatchingHashes() {
        assertTrue(TelemetrySnapshotStore.hasChanged(null, "abc"));
        assertTrue(TelemetrySnapshotStore.hasChanged("   ", "abc"));
        assertTrue(TelemetrySnapshotStore.hasChanged("xyz", "abc"));
        assertFalse(TelemetrySnapshotStore.hasChanged("abc", "abc"));
    }

    @Test
    void roundTripsSnapshotStateAndTreatsMissingOrCorruptFileAsNull() throws Exception {
        Path file = tempDir.resolve("nested/telemetry_state.json");
        assertNull(TelemetrySnapshotStore.load(file));
        assertNull(TelemetrySnapshotStore.loadHash(file));

        TelemetrySnapshotStore.SnapshotState saved = new TelemetrySnapshotStore.SnapshotState(
                "deadbeef",
                "26.3",
                "6.0.0",
                "6.0.0"
        );
        TelemetrySnapshotStore.save(file, saved);
        assertEquals(saved, TelemetrySnapshotStore.load(file));
        assertEquals("deadbeef", TelemetrySnapshotStore.loadHash(file));

        Files.writeString(file, "{ not valid json");
        assertNull(TelemetrySnapshotStore.load(file));
    }
}
