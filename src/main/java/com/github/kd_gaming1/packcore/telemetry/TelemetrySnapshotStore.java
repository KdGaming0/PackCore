package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/**
 * Persists the SHA-256 hash of the last successfully sent telemetry snapshot so PackCore only
 * sends {@code content_update} events when versions or mod/pack/shader diffs actually change.
 */
public final class TelemetrySnapshotStore {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/Telemetry");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FIELD_SNAPSHOT_HASH = "snapshot_hash";
    private static final String FIELD_MINECRAFT_VERSION = "minecraft_version";
    private static final String FIELD_MODPACK_VERSION = "modpack_version";
    private static final String FIELD_PACKCORE_VERSION = "packcore_version";

    /** Last successfully sent snapshot hash and versions. */
    public record SnapshotState(
            String snapshotHash,
            @Nullable String minecraftVersion,
            @Nullable String modpackVersion,
            @Nullable String packcoreVersion
    ) {
        public static SnapshotState fromPayload(TelemetryPayload payload) {
            return new SnapshotState(
                    computeHash(payload),
                    payload.minecraftVersion(),
                    payload.modpackVersion(),
                    payload.packcoreVersion()
            );
        }
    }

    private TelemetrySnapshotStore() {}

    /** Computes a deterministic SHA-256 hex digest over versions and all diff lists in a payload. */
    public static String computeHash(TelemetryPayload payload) {
        return computeHash(
                payload.minecraftVersion(),
                payload.modpackVersion(),
                payload.packcoreVersion(),
                payload.disabledBaseMods(),
                payload.addedMods(),
                payload.disabledBaseResourcePacks(),
                payload.addedResourcePacks(),
                payload.disabledBaseShaders(),
                payload.addedShaders()
        );
    }

    /** Computes a deterministic SHA-256 hex digest over versions and all six diff lists. */
    public static String computeHash(
            String minecraftVersion,
            String modpackVersion,
            String packcoreVersion,
            List<String> disabledBaseMods,
            List<String> addedMods,
            List<String> disabledBaseResourcePacks,
            List<String> addedResourcePacks,
            List<String> disabledBaseShaders,
            List<String> addedShaders
    ) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            updateString(digest, minecraftVersion);
            updateString(digest, modpackVersion);
            updateString(digest, packcoreVersion);
            updateList(digest, disabledBaseMods);
            updateList(digest, addedMods);
            updateList(digest, disabledBaseResourcePacks);
            updateList(digest, addedResourcePacks);
            updateList(digest, disabledBaseShaders);
            updateList(digest, addedShaders);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /** Returns {@code true} when {@code currentHash} differs from {@code previousHash}. */
    public static boolean hasChanged(@Nullable String previousHash, String currentHash) {
        return previousHash == null || previousHash.isBlank() || !previousHash.equals(currentHash);
    }

    /** Reads the last sent snapshot state from {@code file}, or {@code null} if missing or unreadable. */
    public static @Nullable SnapshotState load(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            String hash = readOptionalString(obj, FIELD_SNAPSHOT_HASH);
            if (hash == null) {
                return null;
            }
            return new SnapshotState(
                    hash,
                    readOptionalString(obj, FIELD_MINECRAFT_VERSION),
                    readOptionalString(obj, FIELD_MODPACK_VERSION),
                    readOptionalString(obj, FIELD_PACKCORE_VERSION)
            );
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read telemetry snapshot state from {}", file, e);
            return null;
        }
    }

    /** Reads the last sent snapshot hash from {@code file}, or {@code null} if missing or unreadable. */
    public static @Nullable String loadHash(Path file) {
        SnapshotState state = load(file);
        return state != null ? state.snapshotHash() : null;
    }

    /** Saves {@code state} to {@code file}, creating parent directories if needed. */
    public static void save(Path file, SnapshotState state) {
        if (file == null || state == null || state.snapshotHash() == null || state.snapshotHash().isBlank()) {
            return;
        }
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            JsonObject obj = new JsonObject();
            obj.addProperty(FIELD_SNAPSHOT_HASH, state.snapshotHash());
            putIfPresent(obj, FIELD_MINECRAFT_VERSION, state.minecraftVersion());
            putIfPresent(obj, FIELD_MODPACK_VERSION, state.modpackVersion());
            putIfPresent(obj, FIELD_PACKCORE_VERSION, state.packcoreVersion());
            Files.writeString(file, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.warn("Failed to write telemetry snapshot state to {}", file, e);
        }
    }

    /** Saves {@code snapshotHash} to {@code file}, creating parent directories if needed. */
    public static void saveHash(Path file, String snapshotHash) {
        save(file, new SnapshotState(snapshotHash, null, null, null));
    }

    private static @Nullable String readOptionalString(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive()) {
            return null;
        }
        String value = obj.get(key).getAsString();
        return value.isBlank() ? null : value;
    }

    private static void putIfPresent(JsonObject obj, String key, @Nullable String value) {
        if (value != null && !value.isBlank()) {
            obj.addProperty(key, value);
        }
    }

    private static void updateList(MessageDigest digest, @Nullable List<String> values) {
        if (values == null) {
            updateString(digest, "0");
            return;
        }
        updateString(digest, Integer.toString(values.size()));
        for (String value : values) {
            updateString(digest, value);
        }
    }

    private static void updateString(MessageDigest digest, @Nullable String value) {
        String normalized = value == null ? "" : value;
        byte[] bytes = normalized.getBytes(StandardCharsets.UTF_8);
        digest.update((Integer.toString(bytes.length) + ":").getBytes(StandardCharsets.UTF_8));
        digest.update(bytes);
        digest.update((byte) '\n');
    }
}
