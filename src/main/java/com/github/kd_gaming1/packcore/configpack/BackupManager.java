package com.github.kd_gaming1.packcore.configpack;

import com.github.kd_gaming1.packcore.PackCore;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class BackupManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/BackupManager");
    private static final DateTimeFormatter FILE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final Pattern MODPACK_UPDATE_PATTERN =
            Pattern.compile("modpack_update_(.+)_to_(.+)_\\d{8}_\\d{6}(?:_\\d+)?\\.zip");

    private static final Map<BackupEntry.BackupType, Integer> MAX_PER_TYPE =
            new EnumMap<>(Map.of(
                    BackupEntry.BackupType.MANUAL,         10,
                    BackupEntry.BackupType.AUTO,            5,
                    BackupEntry.BackupType.MODPACK_UPDATE, 10,
                    BackupEntry.BackupType.CONFIG_SWITCH,   5,
                    BackupEntry.BackupType.PRE_RESTORE,     5
            ));

    private static final Set<String> BACKUP_ROOTS = Set.of(
            "config", "options.txt", "servers.dat"
    );

    /** Lowercase directory paths skipped outright during walking (O(1) lookup). */
    private static final Set<String> BACKUP_EXCLUDED_DIRS = Set.of(
            "config/skyhanni/repo",
            "config/skyhanni/logs",
            "config/skyhanni/backup",
            "config/skyblocker/item-repo",
            "config/skyblocker/config_backups",
            "config/skyblocker/backpack-preview",
            "config/skyblock_enhancements/repo",
            "config/skyblockapi",
            "config/stella/assets",
            "config/sbo",
            "config/notenoughupdates",
            "config/firmament/profiles",
            "config/skyocean/data"
    );

    /** Lowercase file paths skipped so PackCore's own state and large generated caches/DBs are never backed up. */
    private static final Set<String> BACKUP_EXCLUDED_FILES = Set.of(
            "config/packcore.json",
            "config/scamscreener_marketguard/encounters.db",
            "config/btrbz/conversion-index.json"
    );

    private BackupManager() {}

    private record BackupFile(Path path, Instant modifiedAt) {}

    private static Path defaultBackupDir() {
        return PackCore.PACKCORE_DIR.resolve("backups");
    }

    public static List<BackupEntry> listBackups() throws IOException {
        return listBackups(defaultBackupDir());
    }

    static List<BackupEntry> listBackups(Path backupDir) throws IOException {
        if (!Files.exists(backupDir)) {
            return List.of();
        }

        List<BackupFile> backupFiles = new ArrayList<>();
        try (Stream<Path> stream = Files.list(backupDir)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".zip"))
                    .forEach(p -> {
                        try {
                            backupFiles.add(new BackupFile(p, Files.getLastModifiedTime(p).toInstant()));
                        } catch (IOException ignored) {}
                    });
        }

        backupFiles.sort(Comparator.comparing(BackupFile::modifiedAt).reversed());

        List<BackupEntry> result = new ArrayList<>(backupFiles.size());
        for (BackupFile bf : backupFiles) {
            String name = bf.path().getFileName().toString();
            BackupEntry.BackupType type = parseType(name);
            result.add(new BackupEntry(bf.path(), resolveDisplayName(name, bf.modifiedAt()), bf.modifiedAt(), type));
        }
        return result;
    }

    /** Manual backup — triggered by the user from the UI. Pass guiScale captured on the main thread. */
    public static void createBackup(Path gameDir, int guiScale) throws IOException {
        createBackup(gameDir, defaultBackupDir(), guiScale);
    }

    static void createBackup(Path gameDir, Path backupDir, int guiScale) throws IOException {
        createTypedBackup(gameDir, backupDir, "manual", "Manual", guiScale, BackupEntry.BackupType.MANUAL);
    }

    /** Automatic timer-based backup. Pass guiScale captured on the main thread. */
    public static void createAutoBackup(Path gameDir, int guiScale) throws IOException {
        createAutoBackup(gameDir, defaultBackupDir(), guiScale);
    }

    static void createAutoBackup(Path gameDir, Path backupDir, int guiScale) throws IOException {
        createTypedBackup(gameDir, backupDir, "auto", "Auto backup", guiScale, BackupEntry.BackupType.AUTO);
    }

    /**
     * Pre-update backup when the modpack version changes.
     * Safe to call from PreLaunch — does not require Minecraft to be initialized.
     */
    public static void createModpackUpdateBackup(Path gameDir, String fromVersion, String toVersion) throws IOException {
        createModpackUpdateBackup(gameDir, defaultBackupDir(), fromVersion, toVersion);
    }

    static void createModpackUpdateBackup(Path gameDir, Path backupDir, String fromVersion, String toVersion) throws IOException {
        String prefix = "modpack_update_" + sanitizeVersionToken(fromVersion) + "_to_" + sanitizeVersionToken(toVersion);
        String name = "Modpack update: v" + fromVersion + " → v" + toVersion;
        createTypedBackup(gameDir, backupDir, prefix, name, 0, BackupEntry.BackupType.MODPACK_UPDATE);
    }

    /**
     * Pre-switch backup when the user applies a different config pack.
     * Safe to call from PreLaunch — does not require Minecraft to be initialized.
     */
    public static void createConfigSwitchBackup(Path gameDir) throws IOException {
        createConfigSwitchBackup(gameDir, defaultBackupDir());
    }

    static void createConfigSwitchBackup(Path gameDir, Path backupDir) throws IOException {
        createTypedBackup(gameDir, backupDir, "config_switch", "Config switch", 0, BackupEntry.BackupType.CONFIG_SWITCH);
    }

    /**
     * Pre-restore safety backup created right before restoring another backup.
     * Safe to call from PreLaunch — does not require Minecraft to be initialized.
     */
    public static void createPreRestoreBackup(Path gameDir) throws IOException {
        createPreRestoreBackup(gameDir, defaultBackupDir());
    }

    static void createPreRestoreBackup(Path gameDir, Path backupDir) throws IOException {
        createTypedBackup(gameDir, backupDir, "pre_restore", "Pre-restore", 0, BackupEntry.BackupType.PRE_RESTORE);
    }

    /** Deletes a backup zip, ensuring the path is strictly inside the backups directory. */
    public static boolean deleteBackup(Path zipPath) throws IOException {
        return deleteBackup(zipPath, defaultBackupDir());
    }

    static boolean deleteBackup(Path zipPath, Path backupDir) throws IOException {
        Path normalizedDir = backupDir.toAbsolutePath().normalize();
        Path normalizedTarget = zipPath.toAbsolutePath().normalize();
        if (!normalizedTarget.startsWith(normalizedDir)
                || normalizedTarget.equals(normalizedDir)
                || !normalizedTarget.getFileName().toString().endsWith(".zip")) {
            throw new IOException("Refusing to delete path outside backups directory: " + zipPath);
        }
        return Files.deleteIfExists(normalizedTarget);
    }

    private static void createTypedBackup(
            Path gameDir,
            Path backupDir,
            String filePrefix,
            String metaName,
            int guiScale,
            BackupEntry.BackupType type
    ) throws IOException {
        List<String> paths = collectBackupPaths(gameDir);
        if (paths.isEmpty()) {
            LOGGER.warn("No files found to back up.");
            return;
        }
        Files.createDirectories(backupDir);
        String timestamp = FILE_FORMAT.format(Instant.now());
        String zipName = uniqueZipName(backupDir, filePrefix + "_" + timestamp);
        ConfigPackMeta meta = ConfigPackMeta.builder("backup", 0, 0, guiScale)
                .name(metaName)
                .build();
        ConfigPackBuilder.zipFiles(gameDir, paths, backupDir, zipName, meta);
        pruneOldBackups(backupDir, type);
        LOGGER.info("{} backup created: {}", type, zipName);
    }

    /** Avoids overwriting an existing zip when two backups are created in the same second. */
    static String uniqueZipName(Path backupDir, String baseName) {
        String candidate = baseName + ".zip";
        if (!Files.exists(backupDir.resolve(candidate))) {
            return candidate;
        }
        for (int suffix = 2; suffix < 10_000; suffix++) {
            candidate = baseName + "_" + suffix + ".zip";
            if (!Files.exists(backupDir.resolve(candidate))) {
                return candidate;
            }
        }
        return baseName + "_" + System.nanoTime() + ".zip";
    }

    private static String sanitizeVersionToken(String version) {
        return version.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    static BackupEntry.BackupType parseType(String fileName) {
        if (fileName.startsWith("auto_")) return BackupEntry.BackupType.AUTO;
        if (fileName.startsWith("modpack_update_")) return BackupEntry.BackupType.MODPACK_UPDATE;
        if (fileName.startsWith("config_switch_")) return BackupEntry.BackupType.CONFIG_SWITCH;
        if (fileName.startsWith("pre_restore_")) return BackupEntry.BackupType.PRE_RESTORE;
        return BackupEntry.BackupType.MANUAL; // "manual_*" and legacy "backup_*"
    }

    private static String resolveDisplayName(String fileName, Instant modifiedAt) {
        String date = DISPLAY_FORMAT.format(modifiedAt);
        if (fileName.startsWith("auto_")) return "Auto backup  ·  " + date;
        if (fileName.startsWith("config_switch_")) return "Config switch  ·  " + date;
        if (fileName.startsWith("pre_restore_")) return "Pre-restore  ·  " + date;
        Matcher m = MODPACK_UPDATE_PATTERN.matcher(fileName);
        if (m.matches()) return "Modpack update: v" + m.group(1) + " → v" + m.group(2) + "  ·  " + date;
        return "Manual  ·  " + date; // "manual_*" and legacy "backup_*"
    }

    /** Deletes the oldest backups of {@code type} beyond its configured cap. */
    static void pruneOldBackups(Path backupDir, BackupEntry.BackupType type) {
        int max = MAX_PER_TYPE.getOrDefault(type, Integer.MAX_VALUE);
        try (Stream<Path> stream = Files.list(backupDir)) {
            List<Path> typed = stream
                    .filter(p -> p.getFileName().toString().endsWith(".zip")
                            && parseType(p.getFileName().toString()) == type)
                    .sorted(Comparator.comparingLong((Path p) -> {
                        try { return Files.getLastModifiedTime(p).toMillis(); }
                        catch (IOException e) { return 0L; }
                    }).thenComparing(p -> p.getFileName().toString()))
                    .toList();

            for (int i = 0; i < typed.size() - max; i++) {
                Files.deleteIfExists(typed.get(i));
                LOGGER.info("Pruned old {} backup: {}", type, typed.get(i).getFileName());
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to prune old {} backups: {}", type, e.getMessage());
        }
    }

    static List<String> collectBackupPaths(Path gameDir) throws IOException {
        List<String> paths = new ArrayList<>();

        for (String root : BACKUP_ROOTS) {
            Path rootPath = gameDir.resolve(root);
            if (!Files.exists(rootPath)) continue;

            if (Files.isRegularFile(rootPath)) {
                paths.add(root);
                continue;
            }

            Files.walkFileTree(rootPath, new SimpleFileVisitor<>() {
                @Override
                public @NonNull FileVisitResult preVisitDirectory(@NonNull Path dir, @NonNull BasicFileAttributes attrs) {
                    String rel = gameDir.relativize(dir).toString().replace('\\', '/');
                    if (BACKUP_EXCLUDED_DIRS.contains(rel.toLowerCase(Locale.ROOT))) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public @NonNull FileVisitResult visitFile(@NonNull Path file, @NonNull BasicFileAttributes attrs) {
                    String rel = gameDir.relativize(file).toString().replace('\\', '/');
                    if (!BACKUP_EXCLUDED_FILES.contains(rel.toLowerCase(Locale.ROOT))) {
                        paths.add(rel);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public @NonNull FileVisitResult visitFileFailed(@NonNull Path file, @NonNull IOException e) {
                    LOGGER.warn("Could not read file during backup: {}", file);
                    return FileVisitResult.CONTINUE;
                }
            });
        }

        return paths;
    }
}