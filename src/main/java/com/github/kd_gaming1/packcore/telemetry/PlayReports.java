package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

/**
 * The two small v2 reports sent while playing.
 *
 * <p>They are kept strictly apart: {@code presence} holds only the scrambled account ID, and
 * {@code session} holds only the random install ID. The server refuses a report with both, and
 * neither method takes the other's ID, so the two can't be joined by accident.
 */
public final class PlayReports {

    private static final Gson GSON = new Gson();

    private PlayReports() {}

    /** "This account played today." The server stores the date and nothing else. */
    public static String presence(String accountId) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "presence");
        json.addProperty("account_id", accountId);
        return GSON.toJson(json);
    }

    /** @param ended {@code false} for the start and every later signal, {@code true} on exit */
    public static String session(String installId, String sessionId, boolean ended, String modpackVersion, String packcoreVersion) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "session");
        json.addProperty("install_id", installId);
        json.addProperty("session_id", sessionId);
        json.addProperty("state", ended ? "end" : "open");
        json.addProperty("modpack_version", modpackVersion);
        json.addProperty("packcore_version", packcoreVersion);
        return GSON.toJson(json);
    }
}
