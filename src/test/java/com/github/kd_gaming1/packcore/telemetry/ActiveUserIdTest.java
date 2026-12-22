package com.github.kd_gaming1.packcore.telemetry;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActiveUserIdTest {

    @Test
    void deriveIsDeterministicAcrossReinstalls() {
        UUID uuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        String first = ActiveUserId.derive(uuid, "pack-salt");
        String second = ActiveUserId.derive(uuid.toString().toUpperCase(), "pack-salt");
        assertEquals(first, second);
        assertEquals(64, first.length());
        assertTrue(first.matches("[0-9a-f]{64}"));
    }

    @Test
    void deriveDiffersAcrossSaltAndUuid() {
        UUID uuid1 = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        UUID uuid2 = UUID.fromString("123e4567-e89b-12d3-a456-426614174001");
        assertNotEquals(
                ActiveUserId.derive(uuid1, "salt-a"),
                ActiveUserId.derive(uuid1, "salt-b")
        );
        assertNotEquals(
                ActiveUserId.derive(uuid1, "salt-a"),
                ActiveUserId.derive(uuid2, "salt-a")
        );
    }

    @Test
    void deriveRejectsBlankInput() {
        assertThrows(IllegalArgumentException.class, () -> ActiveUserId.derive("  ", "salt"));
    }
}
