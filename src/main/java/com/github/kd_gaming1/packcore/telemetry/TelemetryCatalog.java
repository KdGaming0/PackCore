package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Data-driven catalog describing telemetry behavior of third-party mods.
 *
 * <p>Loaded from {@code packcore/telemetry_mods.json} when present, otherwise from the bundled
 * default resource {@code assets/packcore/telemetry_mods.json}.
 */
public final class TelemetryCatalog {

    private final List<Entry> entries;

    public TelemetryCatalog(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public List<Entry> entries() {
        return entries;
    }

    /** Returns entries whose {@code modId} is present in {@code installedModIds}, preserving order. */
    public List<Entry> filterInstalled(Set<String> installedModIds) {
        if (installedModIds == null || installedModIds.isEmpty()) {
            return List.of();
        }
        List<Entry> result = new ArrayList<>();
        for (Entry entry : entries) {
            if (installedModIds.contains(entry.modId())) {
                result.add(entry);
            }
        }
        return List.copyOf(result);
    }

    public static TelemetryCatalog empty() {
        return new TelemetryCatalog(List.of());
    }

    public static TelemetryCatalog loadWithFallback(Path overridePath, Supplier<@Nullable InputStream> bundledSupplier) {
        if (overridePath != null && Files.isRegularFile(overridePath)) {
            try {
                return parse(Files.readString(overridePath, StandardCharsets.UTF_8));
            } catch (IOException | RuntimeException ignored) {
                // Fall through to bundled default.
            }
        }
        try (InputStream in = bundledSupplier.get()) {
            if (in == null) {
                return empty();
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return parse(reader);
            }
        } catch (IOException | RuntimeException e) {
            return empty();
        }
    }

    public static TelemetryCatalog parse(String json) {
        if (json == null || json.isBlank()) {
            return empty();
        }
        return parseElement(JsonParser.parseString(json));
    }

    public static TelemetryCatalog parse(Reader reader) {
        return parseElement(JsonParser.parseReader(reader));
    }

    private static TelemetryCatalog parseElement(JsonElement root) {
        JsonArray array;
        if (root.isJsonArray()) {
            array = root.getAsJsonArray();
        } else if (root.isJsonObject() && root.getAsJsonObject().has("mods")
                && root.getAsJsonObject().get("mods").isJsonArray()) {
            array = root.getAsJsonObject().getAsJsonArray("mods");
        } else {
            return empty();
        }

        List<Entry> parsed = new ArrayList<>();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) continue;
            JsonObject obj = element.getAsJsonObject();
            String modId = stringOrNull(obj, "modId");
            String name = stringOrNull(obj, "name");
            if (modId == null || modId.isBlank() || name == null || name.isBlank()) {
                continue;
            }
            Status status = parseStatus(stringOrNull(obj, "status"));
            Method method = parseMethod(stringOrNull(obj, "method"));
            String summary = stringOrNull(obj, "summary");
            String configPath = stringOrNull(obj, "configPath");
            String key = stringOrNull(obj, "key");
            String instructions = stringOrNull(obj, "instructions");
            String url = stringOrNull(obj, "url");
            Object disabledValue = null;
            if (obj.has("disabledValue") && obj.get("disabledValue").isJsonPrimitive()) {
                var prim = obj.getAsJsonPrimitive("disabledValue");
                if (prim.isBoolean()) disabledValue = prim.getAsBoolean();
                else if (prim.isNumber()) disabledValue = prim.getAsNumber();
                else disabledValue = prim.getAsString();
            }
            parsed.add(new Entry(
                    modId.trim(),
                    name.trim(),
                    status,
                    summary == null ? "" : summary.trim(),
                    method,
                    configPath,
                    key,
                    disabledValue,
                    instructions,
                    url
            ));
        }
        return new TelemetryCatalog(parsed);
    }

    private static Status parseStatus(@Nullable String raw) {
        if (raw == null) return Status.NO_OPT_OUT;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "opt_out" -> Status.OPT_OUT;
            case "opt_in" -> Status.OPT_IN;
            default -> Status.NO_OPT_OUT;
        };
    }

    private static Method parseMethod(@Nullable String raw) {
        if (raw == null) return Method.NONE;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "config_edit" -> Method.CONFIG_EDIT;
            case "manual" -> Method.MANUAL;
            default -> Method.NONE;
        };
    }

    private static @Nullable String stringOrNull(JsonObject obj, String field) {
        JsonElement el = obj.get(field);
        if (el == null || el.isJsonNull() || !el.isJsonPrimitive()) {
            return null;
        }
        String value = el.getAsString();
        return value.isBlank() ? null : value;
    }

    public enum Status {
        OPT_OUT,
        OPT_IN,
        NO_OPT_OUT
    }

    public enum Method {
        CONFIG_EDIT,
        MANUAL,
        NONE
    }

    public record Entry(
            String modId,
            String name,
            Status status,
            String summary,
            Method method,
            @Nullable String configPath,
            @Nullable String key,
            @Nullable Object disabledValue,
            @Nullable String instructions,
            @Nullable String url
    ) {
        public boolean canAutoToggle() {
            return status == Status.OPT_OUT
                    && method == Method.CONFIG_EDIT
                    && configPath != null
                    && key != null
                    && disabledValue != null;
        }
    }
}
