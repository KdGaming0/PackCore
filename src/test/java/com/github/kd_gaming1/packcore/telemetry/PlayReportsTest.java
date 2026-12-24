package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayReportsTest {

    private static final String ID = "11111111-2222-4333-8444-555555555555";

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    void presenceHoldsTheAccountIdAndNothingElse() {
        String account = ActiveUserId.derive(UUID.randomUUID(), ActiveUserId.DEFAULT_SALT);
        JsonObject json = parse(PlayReports.presence(account));
        assertEquals(Set.of("type", "account_id"), json.keySet());
        assertEquals("presence", json.get("type").getAsString());
        assertEquals(account, json.get("account_id").getAsString());
    }

    @Test
    void sessionNeverHoldsAnAccountId() {
        JsonObject json = parse(PlayReports.session(ID, ID, false, "6.0.2", "6.0.2"));
        assertEquals(Set.of("type", "install_id", "session_id", "state", "modpack_version", "packcore_version"), json.keySet());
        assertEquals("open", json.get("state").getAsString());
        assertEquals("end", parse(PlayReports.session(ID, ID, true, "6.0.2", "6.0.2")).get("state").getAsString());
    }

    /** Changing the salt would count every existing player a second time. */
    @Test
    void theAccountIdStaysTheSameAsInVersionOne() {
        assertEquals("packcore-skyblock-enhanced-v1", ActiveUserId.DEFAULT_SALT);
    }
}
