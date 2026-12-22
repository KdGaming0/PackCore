package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelemetryPayloadTest {

    @Test
    void omitsUserIdWhenNullOrBlank() {
        TelemetryPayload payload = new TelemetryPayload(
                TelemetryPayload.EVENT_WIZARD,
                "26.3",
                "6.0.0",
                "6.0.0",
                null,
                Map.of("main_menu_design", "MODERN", "sword_block", true),
                List.of("iris"),
                List.of("lithium"),
                List.of("DefaultPack.zip"),
                List.of("CustomPack.zip"),
                List.of("BaseShader.zip"),
                List.of("MyShader.zip"),
                1700000000000L
        );
        JsonObject obj = JsonParser.parseString(payload.toJson()).getAsJsonObject();
        assertEquals("wizard", obj.get("event").getAsString());
        assertFalse(obj.has("user_id"));
        assertEquals("26.3", obj.get("minecraft_version").getAsString());
        assertEquals("MODERN", obj.getAsJsonObject("wizard_choices").get("main_menu_design").getAsString());
        assertTrue(obj.getAsJsonObject("wizard_choices").get("sword_block").getAsBoolean());
        assertEquals("iris", obj.getAsJsonArray("disabled_base_mods").get(0).getAsString());
        assertEquals("lithium", obj.getAsJsonArray("added_mods").get(0).getAsString());
        assertEquals("DefaultPack.zip", obj.getAsJsonArray("disabled_base_resource_packs").get(0).getAsString());
        assertEquals("CustomPack.zip", obj.getAsJsonArray("added_resource_packs").get(0).getAsString());
        assertEquals("BaseShader.zip", obj.getAsJsonArray("disabled_base_shaders").get(0).getAsString());
        assertEquals("MyShader.zip", obj.getAsJsonArray("added_shaders").get(0).getAsString());
    }

    @Test
    void includesUserIdWhenProvided() {
        TelemetryPayload payload = new TelemetryPayload(
                TelemetryPayload.EVENT_SESSION_START,
                "26.3",
                "6.0.0",
                "6.0.0",
                "abc123",
                Map.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                1700000000000L
        );
        JsonObject obj = JsonParser.parseString(payload.toJson()).getAsJsonObject();
        assertEquals("session_start", obj.get("event").getAsString());
        assertEquals("abc123", obj.get("user_id").getAsString());
    }
}
