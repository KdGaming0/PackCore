package com.github.kd_gaming1.packcore.config;

import eu.midnightdust.lib.config.MidnightConfig;

public class PackCoreConfig extends MidnightConfig {

    public static final String GENERAL = "general";
    public static final String PERFORMANCE = "performance";
    public static final String TELEMETRY = "telemetry";
    public static final String META = "meta";

    // ── General: Notifications ────────────────────────────────────────────────

    @Entry(category = GENERAL)
    public static boolean showRamWarningToast = true;

    @Entry(category = GENERAL)
    public static boolean showUpdateToast = true;

    @Entry(category = GENERAL)
    public static boolean showBetaUpdateNotifications = false;

    @Entry(category = GENERAL)
    public static boolean showBackupToast = true;

    // ── General: Main Menu ────────────────────────────────────────────────────

    @Entry(category = GENERAL)
    public static MenuStyle menuStyle = MenuStyle.MODERN_MINIMAL;

    @Entry(category = GENERAL)
    public static String serverAddressForQuickJoinButton = "mc.hypixel.net";

    public enum MenuStyle {
        MODERN,
        MODERN_MINIMAL,
        MINIMAL
    }

    // ── General: Backups ──────────────────────────────────────────────────────

    @Entry(category = GENERAL)
    public static boolean autoBackupEnabled = true;

    @Entry(category = GENERAL, min = 1, max = 90)
    public static int autoBackupIntervalDays = 3;

    // ── General: Resource Packs ───────────────────────────────────────────────

    @Entry(category = GENERAL)
    public static KeepAboveServerPack keepPacksAboveServerPackv2 = KeepAboveServerPack.ON_APPLY_ONLY;

    /**
     * Controls when PackCore forces its applied packs above a server's own resource pack
     * (see {@code PackRepositoryMixin}).
     */
    public enum KeepAboveServerPack {
        /** Re-assert the order on every reload/join. Self-contained; survives rejoins on its own. */
        ALWAYS,
        /** Only reorder when applying from PackCore. */
        ON_APPLY_ONLY,
        /** Never reorder; behave like vanilla. */
        OFF
    }

    /**
     * Comma-separated ids of the packs PackCore last applied, in priority order (highest priority
     * last). {@code PackRepositoryMixin} moves these above the server pack.
     */
    @Hidden
    @Entry(category = META)
    public static String packsAboveServer = "";

    // ── Performance & Network ─────────────────────────────────────────────────

    @Entry(category = PERFORMANCE)
    public static boolean cacheComponentStrings = true;

    @Entry(category = PERFORMANCE)
    public static boolean cacheUserProperties = true;

    @Entry(category = PERFORMANCE)
    public static boolean skipCommandAmbiguityScan = true;

    @Entry(category = PERFORMANCE)
    public static boolean preventNetworkProtocolDisconnect = true;

    @Entry(category = PERFORMANCE)
    public static boolean logSuppressedPacketErrors = true;

    @Entry(category = PERFORMANCE)
    public static boolean enableDebugCommands = false;

    // ── Telemetry & Privacy ───────────────────────────────────────────────────

    @Entry(category = TELEMETRY)
    public static boolean telemetryEnabled = true;

    @Entry(category = TELEMETRY)
    public static boolean activeUserCountEnabled = true;

    // ── Meta (hidden) ─────────────────────────────────────────────────────────

    @Hidden
    @Entry(category = META)
    public static String lastAppliedVersion = "";

    @Hidden
    @Entry(category = META)
    public static String lastAppliedPackFile = "";

    @Hidden
    @Entry(category = META)
    public static String pendingConfigPack = "";

    @Hidden
    @Entry(category = META)
    public static String pendingRestoreBackup = "";

    @Hidden
    @Entry(category = META)
    public static String pendingConfigPackFiles = "";

    @Hidden
    @Entry(category = META)
    public static String pendingRestoreBackupFiles = "";

    @Hidden
    @Entry(category = META)
    public static String lastSeenModpackVersion = "";

    /** Comma-separated ids of one-shot config migrations already applied (see ConfigMigrationRunner). */
    @Hidden
    @Entry(category = META)
    public static String appliedConfigMigrations = "";

    /** Whether {@link #separateTelemetryToggles()} has run. */
    @Hidden
    @Entry(category = META)
    public static boolean telemetryTogglesSeparated = false;

    /**
     * Up to 6.0.1, turning off Usage &amp; Setup Telemetry also stopped the active user count while its
     * own toggle stayed on. Carries that choice over once, so nobody who opted out starts being counted.
     */
    public static void separateTelemetryToggles() {
        if (telemetryTogglesSeparated) return;
        if (!telemetryEnabled) activeUserCountEnabled = false;
        telemetryTogglesSeparated = true;
        MidnightConfig.write("packcore");
    }

    @Hidden
    @Entry(category = META)
    public static long lastBackupEpochMs = 0L;

    @Hidden
    @Entry(category = META)
    public static long lastSeenEpochMs = 0L;

    @Hidden
    @Entry(category = META)
    public static boolean isFirstStartup = true;

    @Hidden
    @Entry(category = META)
    public static String lastAppliedOverwriteMode = "";

    /** Run-once guard for the Sound Controller volume import (see SoundControllerImport). */
    @Hidden
    @Entry(category = META)
    public static boolean soundControllerImported = false;
}
