package com.github.kd_gaming1.packcore.update;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class ModrinthClient {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ModrinthClient");
    private static final String API_BASE = "https://api.modrinth.com/v2";
    private static final String USER_AGENT = "PackCore/1.0";
    private static final int TIMEOUT_MS = 5000;

    private ModrinthClient() {}

    public record VersionInfo(String versionNumber, String changelog) {}

    public static Optional<VersionInfo> fetchLatestVersion(String projectId, boolean includeBeta) {
        String url = API_BASE + "/project/" + projectId + "/version";
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);

            int status = connection.getResponseCode();
            if (status == 404) {
                LOGGER.warn("Modrinth returned 404 for: {}", url);
                return Optional.empty();
            }
            if (status != 200) {
                LOGGER.warn("Modrinth API returned status {} for: {}", status, url);
                return Optional.empty();
            }

            try (InputStreamReader reader = new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8)) {
                Optional<VersionInfo> found = parseFirstMatchingVersion(reader, includeBeta);
                if (found.isEmpty()) {
                    LOGGER.warn("Modrinth project '{}' has no matching versions.", projectId);
                }
                return found;
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to reach Modrinth API: {}", e.getMessage());
            return Optional.empty();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Streams Modrinth's version array and returns as soon as the first matching version is read,
     * avoiding parsing the entire version history into an in-memory JSON DOM.
     */
    static Optional<VersionInfo> parseFirstMatchingVersion(Reader input, boolean includeBeta) throws IOException {
        JsonReader reader = new JsonReader(input);
        reader.beginArray();
        while (reader.hasNext()) {
            String type = "release";
            String versionNumber = null;
            String changelog = null;

            reader.beginObject();
            while (reader.hasNext()) {
                String name = reader.nextName();
                switch (name) {
                    case "version_type" -> type = nextNullableString(reader, "release");
                    case "version_number" -> versionNumber = nextNullableString(reader, null);
                    case "changelog" -> changelog = nextNullableString(reader, null);
                    default -> reader.skipValue();
                }
            }
            reader.endObject();

            if (!includeBeta && !"release".equals(type)) {
                continue;
            }
            if (versionNumber != null) {
                return Optional.of(new VersionInfo(versionNumber, changelog));
            }
        }
        reader.endArray();
        return Optional.empty();
    }

    private static String nextNullableString(JsonReader reader, String fallback) throws IOException {
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull();
            return fallback;
        }
        return reader.nextString();
    }
}