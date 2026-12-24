package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileReportTest {

    private static final String ID = "11111111-2222-4333-8444-555555555555";

    private static ProfileReport report(boolean baseFound, List<String> added, Map<String, String> settings) {
        return new ProfileReport("26.3", "SkyBlock Enhanced", "6.0.2", "6.0.1", baseFound, "none",
                Map.of(ProfileReport.ADDED_MODS, added), settings);
    }

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    void containsWhatTheServerRequires() {
        JsonObject json = parse(report(true, List.of("nofrills"), Map.of("tab_design", "fancy")).toJson(ID, List.of("restore")));
        assertEquals("profile", json.get("type").getAsString());
        assertEquals(ID, json.get("install_id").getAsString());
        assertEquals("ok", json.get("base_status").getAsString());
        assertEquals("nofrills", json.getAsJsonArray("added_mods").get(0).getAsString());
        assertEquals("restore", json.getAsJsonArray("failed_actions").get(0).getAsString());
        assertEquals("fancy", json.getAsJsonObject("settings").get("tab_design").getAsString());
    }

    @Test
    void neverCarriesAnAccountIdAndDropsTheInstallIdWhenOptedOut() {
        JsonObject json = parse(report(true, List.of(), Map.of()).toJson(null, List.of()));
        assertFalse(json.has("install_id"));
        assertFalse(json.has("account_id"));
        assertFalse(json.has("user_id"));
    }

    @Test
    void missingBaseListIsNotTheSameAsNoChanges() {
        assertEquals("missing", parse(report(false, List.of(), Map.of()).toJson(null, List.of())).get("base_status").getAsString());
        assertNotEquals(report(false, List.of(), Map.of()).hash(), report(true, List.of(), Map.of()).hash());
    }

    @Test
    void hashChangesOnlyWithTheSetup() {
        ProfileReport a = report(true, List.of("x"), Map.of("a", "1", "b", "2"));
        assertEquals(a.hash(), report(true, List.of("x"), Map.of("b", "2", "a", "1")).hash());
        assertNotEquals(a.hash(), report(true, List.of("x"), Map.of("a", "1", "b", "3")).hash());
    }

    @Test
    void hugeListsAreShortenedToFitTheServerLimit() {
        List<String> many = IntStream.range(0, 2000).mapToObj(i -> "§lpack-number-" + i).toList();
        String json = report(true, many, Map.of("tab_design", "fancy")).toJson(ID, List.of());
        assertTrue(json.getBytes(StandardCharsets.UTF_8).length <= ProfileReport.MAX_BYTES);
        assertFalse(parse(json).getAsJsonArray("added_mods").isEmpty());
        assertEquals("fancy", parse(json).getAsJsonObject("settings").get("tab_design").getAsString());
    }
}
