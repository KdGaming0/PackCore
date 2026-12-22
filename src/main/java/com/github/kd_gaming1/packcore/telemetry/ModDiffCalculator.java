package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Computes added and disabled entries relative to a base modpack list for top-level mods,
 * resource packs, and shader packs.
 *
 * <p>Built-in Fabric/Minecraft entries are ignored for mods. If any base list is missing or empty,
 * its diff lists are returned empty.
 */
public final class ModDiffCalculator {

    public static final Set<String> BUILT_IN_MODS = Set.of("minecraft", "java", "fabricloader");

    private ModDiffCalculator() {}

    public record ModDiff(List<String> disabledBaseMods, List<String> addedMods) {
        public static ModDiff empty() {
            return new ModDiff(List.of(), List.of());
        }
    }

    public record BaseContent(
            List<String> baseMods,
            List<String> baseResourcePacks,
            List<String> baseShaders
    ) {
        public static BaseContent empty() {
            return new BaseContent(List.of(), List.of(), List.of());
        }
    }

    public static ModDiff compute(Collection<String> baseMods, Collection<String> installedTopLevelMods) {
        return computeDiff(baseMods, installedTopLevelMods, true);
    }

    /** Computes a diff for non-mod entries (resource packs, shaders) without filtering built-in mod IDs. */
    public static ModDiff computePackDiff(Collection<String> basePacks, Collection<String> installedPacks) {
        return computeDiff(basePacks, installedPacks, false);
    }

    private static ModDiff computeDiff(
            Collection<String> baseEntries,
            Collection<String> installedEntries,
            boolean filterBuiltIns
    ) {
        if (baseEntries == null || baseEntries.isEmpty()) {
            return ModDiff.empty();
        }
        Set<String> base = normalize(baseEntries, filterBuiltIns);
        if (base.isEmpty()) {
            return ModDiff.empty();
        }
        Set<String> installed = installedEntries == null ? Set.of() : normalize(installedEntries, filterBuiltIns);

        Set<String> disabled = new TreeSet<>(base);
        disabled.removeAll(installed);

        Set<String> added = new TreeSet<>(installed);
        added.removeAll(base);

        return new ModDiff(List.copyOf(disabled), List.copyOf(added));
    }

    /**
     * Loads base mod IDs from a JSON file accepting either a top-level array ({@code ["modid"]})
     * or an object with a {@code baseMods} array. Returns an empty list if the file does not exist
     * or cannot be parsed.
     */
    public static List<String> loadBaseMods(Path file) {
        return loadBaseContent(file).baseMods();
    }

    /**
     * Loads base mods, resource packs, and shaders from a JSON file. Accepts either a top-level
     * array (treated as {@code baseMods} for backwards compatibility) or an object with optional
     * {@code baseMods}, {@code baseResourcePacks}, and {@code baseShaders} string arrays.
     */
    public static BaseContent loadBaseContent(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            return BaseContent.empty();
        }
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            return parseBaseContentJson(raw);
        } catch (IOException | RuntimeException e) {
            return BaseContent.empty();
        }
    }

    /**
     * Lists installed resource pack or shader pack entry names in the given directory.
     * Includes non-hidden subdirectories and {@code .zip} files, ignoring sidecar files such as
     * Iris's {@code *.zip.txt} configs or {@code .disabled} files.
     */
    public static List<String> listInstalledPacks(Path directory) {
        if (directory == null || !Files.isDirectory(directory)) {
            return List.of();
        }
        Set<String> entries = new TreeSet<>();
        try (Stream<Path> stream = Files.list(directory)) {
            stream.forEach(path -> {
                Path fileName = path.getFileName();
                if (fileName == null) return;
                String name = fileName.toString();
                if (name.startsWith(".")) return;
                if (Files.isDirectory(path)) {
                    entries.add(name);
                } else if (Files.isRegularFile(path) && name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
                    entries.add(name);
                }
            });
        } catch (IOException | RuntimeException e) {
            return List.of();
        }
        return List.copyOf(entries);
    }

    static List<String> parseBaseModsJson(String json) {
        return parseBaseContentJson(json).baseMods();
    }

    static BaseContent parseBaseContentJson(String json) {
        if (json == null || json.isBlank()) {
            return BaseContent.empty();
        }
        JsonElement root = JsonParser.parseString(json);
        if (root.isJsonArray()) {
            return new BaseContent(readStringArray(root.getAsJsonArray(), true), List.of(), List.of());
        }
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            return new BaseContent(
                    readFieldArray(obj, "baseMods", true),
                    readFieldArray(obj, "baseResourcePacks", false),
                    readFieldArray(obj, "baseShaders", false)
            );
        }
        return BaseContent.empty();
    }

    private static List<String> readFieldArray(JsonObject obj, String fieldName, boolean filterBuiltIns) {
        JsonElement field = obj.get(fieldName);
        if (field == null || !field.isJsonArray()) {
            return List.of();
        }
        return readStringArray(field.getAsJsonArray(), filterBuiltIns);
    }

    private static List<String> readStringArray(JsonArray arr, boolean filterBuiltIns) {
        Set<String> result = new TreeSet<>();
        for (JsonElement el : arr) {
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
                String id = el.getAsString().trim();
                if (!id.isEmpty() && (!filterBuiltIns || !BUILT_IN_MODS.contains(id))) {
                    result.add(id);
                }
            }
        }
        return List.copyOf(result);
    }

    private static Set<String> normalize(Collection<String> ids, boolean filterBuiltIns) {
        Set<String> out = new TreeSet<>();
        for (String id : ids) {
            if (id == null) continue;
            String trimmed = id.trim();
            if (!trimmed.isEmpty() && (!filterBuiltIns || !BUILT_IN_MODS.contains(trimmed))) {
                out.add(trimmed);
            }
        }
        return Collections.unmodifiableSet(out);
    }
}
