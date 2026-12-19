package com.github.kd_gaming1.packcore.playtime;

import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.configpack.BackupManager;
import com.github.kd_gaming1.packcore.gui.util.ToastHelper;
import eu.midnightdust.lib.config.MidnightConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

public final class PlaytimeTracker {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/PlaytimeTracker");
    private static final long MILLIS_PER_DAY = 24L * 60 * 60 * 1_000L;

    private static final Executor BACKUP_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    enum ScheduleAction {
        NONE,
        SEED_TIMESTAMP,
        RUN_BACKUP
    }

    private PlaytimeTracker() {}

    public static void onSessionStart() {
        long now = System.currentTimeMillis();
        ScheduleAction action = evaluateSchedule(
                PackCoreConfig.autoBackupEnabled,
                PackCoreConfig.autoBackupIntervalDays,
                PackCoreConfig.lastBackupEpochMs,
                PackCoreConfig.lastSeenEpochMs,
                now
        );

        boolean needsImmediateWrite = action == ScheduleAction.SEED_TIMESTAMP
                || PackCoreConfig.lastSeenEpochMs <= 0L;

        PackCoreConfig.lastSeenEpochMs = now;
        if (action == ScheduleAction.SEED_TIMESTAMP) {
            PackCoreConfig.lastBackupEpochMs = now;
        }
        if (needsImmediateWrite) {
            MidnightConfig.write(MOD_ID);
        }

        if (action == ScheduleAction.RUN_BACKUP) {
            int guiScale = Minecraft.getInstance().options.guiScale().get();
            triggerAutoBackupAsync(guiScale);
        }
    }

    static ScheduleAction evaluateSchedule(
            boolean enabled,
            int intervalDays,
            long lastBackupEpochMs,
            long lastSeenEpochMs,
            long nowEpochMs
    ) {
        if (!enabled) {
            return ScheduleAction.NONE;
        }
        if (lastBackupEpochMs <= 0L) {
            // Brand-new install: start the clock. Existing install migrating from 5.x (lastSeen > 0): back up now.
            return lastSeenEpochMs > 0L ? ScheduleAction.RUN_BACKUP : ScheduleAction.SEED_TIMESTAMP;
        }
        long intervalMs = Math.max(1, intervalDays) * MILLIS_PER_DAY;
        return (nowEpochMs - lastBackupEpochMs) >= intervalMs
                ? ScheduleAction.RUN_BACKUP
                : ScheduleAction.NONE;
    }

    public static void onSessionEnd() {
        PackCoreConfig.lastSeenEpochMs = System.currentTimeMillis();
        MidnightConfig.write(MOD_ID);
    }

    private static void triggerAutoBackupAsync(int guiScale) {
        LOGGER.info("Scheduling automatic backup.");
        BACKUP_EXECUTOR.execute(() -> {
            try {
                BackupManager.createAutoBackup(FabricLoader.getInstance().getGameDir(), guiScale);
                Minecraft.getInstance().execute(() -> {
                    PackCoreConfig.lastBackupEpochMs = System.currentTimeMillis();
                    MidnightConfig.write(MOD_ID);
                    ToastHelper.showBackupCreated("Auto backup");
                });
            } catch (IOException e) {
                LOGGER.error("Automatic backup failed: {}", e.getMessage());
            }
        });
    }
}