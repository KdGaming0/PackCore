package com.github.kd_gaming1.packcore.telemetry;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * v2 setup report: how this install is set up right now.
 *
 * <p>Never holds anything derived from the Minecraft account. The only ID is the random install ID,
 * and it is left out completely when Active User Count is off.
 */
public record ProfileReport(
        String minecraftVersion,
        String modpackName,
        String modpackVersion,
        String packcoreVersion,
        boolean baseListFound,
        String configPreset,
        Map<String, List<String>> lists,
        Map<String, String> settings
) {
    public static final String DISABLED_MODS = "disabled_base_mods";
    public static final String ADDED_MODS = "added_mods";
    public static final String DISABLED_RESOURCE_PACKS = "disabled_base_resource_packs";
    public static final String ADDED_RESOURCE_PACKS = "added_resource_packs";
    public static final String DISABLED_SHADERS = "disabled_base_shaders";
    public static final String ADDED_SHADERS = "added_shaders";
    public static final String ENABLED_RESOURCE_PACKS = "enabled_resource_packs";

    /** The server refuses anything over 16 KB, so stay clearly below it. */
    static final int MAX_BYTES = 15_000;

    private static final Gson GSON = new Gson();
    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public ProfileReport {
        lists = new TreeMap<>(lists);
        settings = new TreeMap<>(settings);
    }

    /** The exact text that is sent. Very long lists are shortened to fit the server's size limit. */
    public String toJson(@Nullable String installId, List<String> failedActions) {
        Map<String, List<String>> fitted = new LinkedHashMap<>(lists);
        while (true) {
            String json = GSON.toJson(build(installId, failedActions, fitted));
            if (json.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES) return json;
            Map.Entry<String, List<String>> longest = null;
            for (Map.Entry<String, List<String>> entry : fitted.entrySet()) {
                if (longest == null || entry.getValue().size() > longest.getValue().size()) longest = entry;
            }
            if (longest == null || longest.getValue().isEmpty()) return json;
            longest.setValue(new ArrayList<>(longest.getValue().subList(0, longest.getValue().size() / 2)));
        }
    }

    public static String pretty(String json) {
        return PRETTY.toJson(GSON.fromJson(json, JsonObject.class));
    }

    /** Fingerprint of the setup itself, used to tell whether anything changed since the last report. */
    public String hash() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(GSON.toJson(build(null, List.of(), lists)).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private JsonObject build(@Nullable String installId, List<String> failedActions, Map<String, List<String>> content) {
        JsonObject root = new JsonObject();
        root.addProperty("type", "profile");
        if (installId != null) root.addProperty("install_id", installId);
        root.addProperty("minecraft_version", minecraftVersion);
        root.addProperty("modpack_name", modpackName);
        root.addProperty("modpack_version", modpackVersion);
        root.addProperty("packcore_version", packcoreVersion);
        root.addProperty("base_status", baseListFound ? "ok" : "missing");
        root.addProperty("config_preset", configPreset);
        content.forEach((key, values) -> root.add(key, array(values)));
        root.add("failed_actions", array(failedActions));
        JsonObject settingsObject = new JsonObject();
        settings.forEach(settingsObject::addProperty);
        root.add("settings", settingsObject);
        return root;
    }

    private static JsonArray array(List<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }
}
