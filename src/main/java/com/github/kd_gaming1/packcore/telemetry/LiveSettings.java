package com.github.kd_gaming1.packcore.telemetry;

import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Turns raw values read from other mods into the fixed names used in telemetry reports.
 *
 * <p>The names match the wizard's own option ids, so v1 wizard answers and v2 live settings end up
 * in the same dashboard charts. A {@code null} input means "could not be read" and the setting is
 * left out of the report instead of being guessed.
 */
public final class LiveSettings {

    /** An on/off setting in another mod, where "not installed" and "could not be read" mean different things. */
    public enum Reading { NOT_INSTALLED, UNREADABLE, OFF, ON }

    /** Where the applied config preset file is now. */
    public enum PresetSource { SHIPPED, OWN, GONE }

    private final Map<String, String> values = new LinkedHashMap<>();

    public LiveSettings put(String key, @Nullable String value) {
        if (value != null && !value.isBlank()) {
            values.put(key, value);
        }
        return this;
    }

    public Map<String, String> asMap() {
        return Map.copyOf(values);
    }

    public static @Nullable String onOff(@Nullable Boolean enabled) {
        return enabled == null ? null : enabled ? "enabled" : "disabled";
    }

    /** @param compact SkyHanni's compact tab list; @param fancy Skyblocker's tab shown by default */
    public static @Nullable String tabDesign(Reading compact, Reading fancy) {
        return either(compact, fancy, "compact", "fancy", "vanilla");
    }

    public static @Nullable String dungeonRoutes(Reading skyblocker, Reading stella) {
        return either(skyblocker, stella, "skyblocker_waypoints", "stella", "none");
    }

    public static @Nullable String storageDesign(@Nullable Boolean overlay) {
        return overlay == null ? null : overlay ? "overlay" : "vanilla";
    }

    /** @param style Skyblocker's style constant, e.g. {@code CIRCULAR} */
    public static @Nullable String itemBackground(@Nullable Boolean enabled, @Nullable String style) {
        if (enabled == null) return null;
        if (!enabled) return "none";
        if (style == null) return null;
        return style.equals("CIRCULAR") ? "circle" : style.toLowerCase(Locale.ROOT);
    }

    /**
     * Preset files the modpack ships are named as-is. A player's own preset can have any file name,
     * so it is only ever reported as {@code own}. A file that no longer exists could have been either,
     * for example a preset the modpack stopped shipping, and is reported as {@code removed}.
     */
    public static String configPreset(@Nullable String appliedFile, PresetSource source) {
        if (appliedFile == null || appliedFile.isBlank()) return "none";
        if (source == PresetSource.GONE) return "removed";
        if (source == PresetSource.OWN) return "own";
        return appliedFile.endsWith(".zip") ? appliedFile.substring(0, appliedFile.length() - 4) : appliedFile;
    }

    /** A mod that is not installed counts as off. Unknown if either can't be read or neither is installed. */
    private static @Nullable String either(
            Reading first, Reading second, String firstName, String secondName, String neither) {
        if (first == Reading.UNREADABLE || second == Reading.UNREADABLE) return null;
        if (first == Reading.NOT_INSTALLED && second == Reading.NOT_INSTALLED) return null;
        boolean a = first == Reading.ON;
        boolean b = second == Reading.ON;
        if (a && b) return "both";
        return a ? firstName : b ? secondName : neither;
    }
}
