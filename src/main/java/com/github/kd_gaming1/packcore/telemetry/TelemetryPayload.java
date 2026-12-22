package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Immutable telemetry payload sent to PackCore's self-hosted ingestion endpoint.
 *
 * <p>When {@link #userId()} is {@code null} or blank, the {@code user_id} property is completely
 * omitted from the serialized JSON.
 */
public record TelemetryPayload(
        String event,
        String minecraftVersion,
        String modpackVersion,
        String packcoreVersion,
        @Nullable String userId,
        Map<String, Object> wizardChoices,
        List<String> disabledBaseMods,
        List<String> addedMods,
        List<String> disabledBaseResourcePacks,
        List<String> addedResourcePacks,
        List<String> disabledBaseShaders,
        List<String> addedShaders,
        long timestampEpochMs,
        @Nullable String previousMinecraftVersion,
        @Nullable String previousModpackVersion,
        @Nullable String previousPackcoreVersion
) {
    public TelemetryPayload(
            String event,
            String minecraftVersion,
            String modpackVersion,
            String packcoreVersion,
            @Nullable String userId,
            Map<String, Object> wizardChoices,
            List<String> disabledBaseMods,
            List<String> addedMods,
            List<String> disabledBaseResourcePacks,
            List<String> addedResourcePacks,
            List<String> disabledBaseShaders,
            List<String> addedShaders,
            long timestampEpochMs
    ) {
        this(
                event,
                minecraftVersion,
                modpackVersion,
                packcoreVersion,
                userId,
                wizardChoices,
                disabledBaseMods,
                addedMods,
                disabledBaseResourcePacks,
                addedResourcePacks,
                disabledBaseShaders,
                addedShaders,
                timestampEpochMs,
                null,
                null,
                null
        );
    }
    public static final String EVENT_WIZARD = "wizard";
    public static final String EVENT_CONTENT_UPDATE = "content_update";
    public static final String EVENT_SESSION_START = "session_start";
    public static final String EVENT_SESSION_END = "session_end";

    private static final Gson GSON = new Gson();

    public TelemetryPayload {
        event = (event == null || event.isBlank()) ? EVENT_WIZARD : event;
        wizardChoices = wizardChoices == null ? Map.of() : Map.copyOf(wizardChoices);
        disabledBaseMods = disabledBaseMods == null ? List.of() : List.copyOf(disabledBaseMods);
        addedMods = addedMods == null ? List.of() : List.copyOf(addedMods);
        disabledBaseResourcePacks = disabledBaseResourcePacks == null ? List.of() : List.copyOf(disabledBaseResourcePacks);
        addedResourcePacks = addedResourcePacks == null ? List.of() : List.copyOf(addedResourcePacks);
        disabledBaseShaders = disabledBaseShaders == null ? List.of() : List.copyOf(disabledBaseShaders);
        addedShaders = addedShaders == null ? List.of() : List.copyOf(addedShaders);
    }

    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("event", event);
        root.addProperty("minecraft_version", minecraftVersion);
        root.addProperty("modpack_version", modpackVersion);
        root.addProperty("packcore_version", packcoreVersion);
        root.addProperty("timestamp_epoch_ms", timestampEpochMs);

        if (userId != null && !userId.isBlank()) {
            root.addProperty("user_id", userId);
        }
        putIfPresent(root, "previous_minecraft_version", previousMinecraftVersion);
        putIfPresent(root, "previous_modpack_version", previousModpackVersion);
        putIfPresent(root, "previous_packcore_version", previousPackcoreVersion);

        JsonObject choicesObj = new JsonObject();
        for (Map.Entry<String, Object> entry : wizardChoices.entrySet()) {
            Object val = entry.getValue();
            if (val == null) continue;
            if (val instanceof Boolean b) {
                choicesObj.addProperty(entry.getKey(), b);
            } else if (val instanceof Number n) {
                choicesObj.addProperty(entry.getKey(), n);
            } else if (val instanceof List<?> list) {
                JsonArray arr = new JsonArray();
                for (Object item : list) {
                    if (item != null) arr.add(item.toString());
                }
                choicesObj.add(entry.getKey(), arr);
            } else {
                choicesObj.addProperty(entry.getKey(), val.toString());
            }
        }
        root.add("wizard_choices", choicesObj);

        root.add("disabled_base_mods", toJsonArray(disabledBaseMods));
        root.add("added_mods", toJsonArray(addedMods));
        root.add("disabled_base_resource_packs", toJsonArray(disabledBaseResourcePacks));
        root.add("added_resource_packs", toJsonArray(addedResourcePacks));
        root.add("disabled_base_shaders", toJsonArray(disabledBaseShaders));
        root.add("added_shaders", toJsonArray(addedShaders));

        return GSON.toJson(root);
    }

    private static void putIfPresent(JsonObject root, String key, @Nullable String value) {
        if (value != null && !value.isBlank()) {
            root.addProperty(key, value);
        }
    }

    private static JsonArray toJsonArray(List<String> values) {
        JsonArray arr = new JsonArray();
        for (String value : values) arr.add(value);
        return arr;
    }
}
