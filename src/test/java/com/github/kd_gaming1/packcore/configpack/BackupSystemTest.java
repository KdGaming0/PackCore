package com.github.kd_gaming1.packcore.configpack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class BackupSystemTest {

    @TempDir
    Path tempDir;

    @Test
    void collectBackupPathsExcludesPackcoreConfigAndCaseInsensitiveDirs() throws IOException {
        Path gameDir = tempDir.resolve("game");
        writeFile(gameDir.resolve("options.txt"), "guiScale:3\n");
        writeFile(gameDir.resolve("servers.dat"), "servers");
        writeFile(gameDir.resolve("config/skyhanni/config.json"), "{}");
        writeFile(gameDir.resolve("config/packcore.json"), "{\"pendingRestoreBackup\":\"x\"}");
        writeFile(gameDir.resolve("config/SBO/big.json"), "skip");
        writeFile(gameDir.resolve("config/sbo/big2.json"), "skip");
        writeFile(gameDir.resolve("config/SkyHanni/Repo/items.json"), "skip");
        writeFile(gameDir.resolve("config/skyblocker/item-repo/data.json"), "skip");
        writeFile(gameDir.resolve("config/skyblock_enhancements/repo/items.json"), "skip");
        writeFile(gameDir.resolve("config/skyblockapi/player_storage.json"), "skip");
        writeFile(gameDir.resolve("config/stella/assets/tex.png"), "skip");
        writeFile(gameDir.resolve("config/stella/settings.json"), "{}");
        writeFile(gameDir.resolve("config/scamscreener_marketguard/encounters.db"), "skip");
        writeFile(gameDir.resolve("config/scamscreener_marketguard/config.json"), "{}");
        writeFile(gameDir.resolve("config/btrbz/conversion-index.json"), "skip");

        List<String> paths = BackupManager.collectBackupPaths(gameDir);

        assertTrue(paths.contains("options.txt"));
        assertTrue(paths.contains("servers.dat"));
        assertTrue(paths.contains("config/skyhanni/config.json"));
        assertTrue(paths.contains("config/stella/settings.json"));
        assertTrue(paths.contains("config/scamscreener_marketguard/config.json"));
        assertFalse(paths.contains("config/packcore.json"), "packcore.json must be excluded");
        assertFalse(paths.contains("config/scamscreener_marketguard/encounters.db"));
        assertFalse(paths.contains("config/btrbz/conversion-index.json"));
        assertTrue(paths.stream().noneMatch(p -> p.toLowerCase().startsWith("config/sbo/")), "SBO dir must be excluded case-insensitively");
        assertTrue(paths.stream().noneMatch(p -> p.toLowerCase().startsWith("config/skyhanni/repo/")), "SkyHanni repo must be excluded case-insensitively");
        assertTrue(paths.stream().noneMatch(p -> p.toLowerCase().startsWith("config/skyblocker/item-repo/")));
        assertTrue(paths.stream().noneMatch(p -> p.toLowerCase().startsWith("config/skyblock_enhancements/repo/")));
        assertTrue(paths.stream().noneMatch(p -> p.toLowerCase().startsWith("config/skyblockapi/")));
        assertTrue(paths.stream().noneMatch(p -> p.toLowerCase().startsWith("config/stella/assets/")));
    }

    @Test
    void backupAndExtractSkipsPackJsonAndLeavesNoTmpFiles() throws IOException {
        Path gameDir = tempDir.resolve("game");
        Path backupDir = tempDir.resolve("backups");
        Path restoreDir = tempDir.resolve("restore");

        writeFile(gameDir.resolve("options.txt"), "guiScale:2\n");
        writeFile(gameDir.resolve("config/mod_a/settings.json"), "{\"enabled\":true}");
        writeFile(gameDir.resolve("config/mod_b/settings.json"), "{\"count\":42}");

        BackupManager.createBackup(gameDir, backupDir, 2);

        // No leftover .tmp files
        try (var stream = Files.list(backupDir)) {
            List<Path> files = stream.toList();
            assertEquals(1, files.size());
            assertTrue(files.get(0).getFileName().toString().endsWith(".zip"));
        }

        List<BackupEntry> entries = BackupManager.listBackups(backupDir);
        assertEquals(1, entries.size());
        assertEquals(BackupEntry.BackupType.MANUAL, entries.get(0).type());

        // Zip itself contains pack.json metadata, but extraction must NOT dump pack.json into game root
        Path zipPath = entries.get(0).zipPath();
        try (ZipFile zf = new ZipFile(zipPath.toFile())) {
            assertNotNull(zf.getEntry("pack.json"));
        }

        ConfigPackExtractor.extractAll(zipPath, restoreDir, ConfigPackExtractor.OverwriteMode.REPLACE_EXISTING);

        assertFalse(Files.exists(restoreDir.resolve("pack.json")), "pack.json must not be extracted into game root");
        assertEquals("guiScale:2\n", Files.readString(restoreDir.resolve("options.txt")));
        assertEquals("{\"enabled\":true}", Files.readString(restoreDir.resolve("config/mod_a/settings.json")));
        assertEquals("{\"count\":42}", Files.readString(restoreDir.resolve("config/mod_b/settings.json")));
    }

    @Test
    void selectiveExtractMatchesExactFilesAndDirectoryPrefixes() throws IOException {
        Path gameDir = tempDir.resolve("game");
        Path backupDir = tempDir.resolve("backups");
        Path restoreDir = tempDir.resolve("restore");

        writeFile(gameDir.resolve("options.txt"), "guiScale:3\n");
        writeFile(gameDir.resolve("config/mod_a/a.json"), "A");
        writeFile(gameDir.resolve("config/mod_a/sub/b.json"), "B");
        writeFile(gameDir.resolve("config/mod_b/c.json"), "C");

        BackupManager.createBackup(gameDir, backupDir, 3);
        Path zipPath = BackupManager.listBackups(backupDir).get(0).zipPath();

        ConfigPackExtractor.extractSelective(
                zipPath,
                restoreDir,
                ConfigPackExtractor.OverwriteMode.REPLACE_EXISTING,
                List.of("options.txt", "config/mod_a")
        );

        assertTrue(Files.exists(restoreDir.resolve("options.txt")));
        assertTrue(Files.exists(restoreDir.resolve("config/mod_a/a.json")));
        assertTrue(Files.exists(restoreDir.resolve("config/mod_a/sub/b.json")));
        assertFalse(Files.exists(restoreDir.resolve("config/mod_b/c.json")));
        assertFalse(Files.exists(restoreDir.resolve("pack.json")));
    }

    @Test
    void zipSlipEntryIsRejected() throws IOException {
        Path badZip = tempDir.resolve("evil.zip");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(badZip))) {
            zos.putNextEntry(new ZipEntry("../escaped.txt"));
            zos.write("nope".getBytes());
            zos.closeEntry();
        }

        Path target = tempDir.resolve("out");
        assertThrows(IOException.class, () ->
                ConfigPackExtractor.extractAll(badZip, target, ConfigPackExtractor.OverwriteMode.REPLACE_EXISTING));
        assertFalse(Files.exists(tempDir.resolve("escaped.txt")));
    }

    @Test
    void uniqueZipNameAvoidsSameSecondCollision() throws IOException {
        Path backupDir = tempDir.resolve("backups");
        Files.createDirectories(backupDir);

        String first = BackupManager.uniqueZipName(backupDir, "manual_20261212_120000");
        assertEquals("manual_20261212_120000.zip", first);
        Files.createFile(backupDir.resolve(first));

        String second = BackupManager.uniqueZipName(backupDir, "manual_20261212_120000");
        assertEquals("manual_20261212_120000_2.zip", second);
    }

    @Test
    void pruneOldBackupsEnforcesTypeCapAndKeepsNewest() throws IOException {
        Path backupDir = tempDir.resolve("backups");
        Files.createDirectories(backupDir);

        Instant base = Instant.parse("2026-12-01T00:00:00Z");
        for (int i = 0; i < 7; i++) {
            Path p = backupDir.resolve("pre_restore_2026120" + (i + 1) + "_000000.zip");
            Files.createFile(p);
            Files.setLastModifiedTime(p, FileTime.from(base.plusSeconds(i * 60L)));
        }

        BackupManager.pruneOldBackups(backupDir, BackupEntry.BackupType.PRE_RESTORE);

        List<BackupEntry> remaining = BackupManager.listBackups(backupDir);
        assertEquals(5, remaining.size());
        assertTrue(remaining.stream().noneMatch(e -> e.zipPath().getFileName().toString().contains("20261201")));
        assertTrue(remaining.stream().noneMatch(e -> e.zipPath().getFileName().toString().contains("20261202")));
    }

    @Test
    void preRestoreBackupHasPreRestoreType() throws IOException {
        Path gameDir = tempDir.resolve("game");
        Path backupDir = tempDir.resolve("backups");
        writeFile(gameDir.resolve("options.txt"), "guiScale:3\n");

        BackupManager.createPreRestoreBackup(gameDir, backupDir);

        List<BackupEntry> entries = BackupManager.listBackups(backupDir);
        assertEquals(1, entries.size());
        assertEquals(BackupEntry.BackupType.PRE_RESTORE, entries.get(0).type());
        assertTrue(entries.get(0).displayName().startsWith("Pre-restore"));
    }

    @Test
    void deleteBackupRejectsOutsidePathAndDeletesValidZip() throws IOException {
        Path backupDir = tempDir.resolve("backups");
        Files.createDirectories(backupDir);
        Path validZip = backupDir.resolve("manual_20261212_120000.zip");
        Files.createFile(validZip);
        Path outside = tempDir.resolve("outside.zip");
        Files.createFile(outside);

        assertThrows(IOException.class, () -> BackupManager.deleteBackup(outside, backupDir));
        assertTrue(Files.exists(outside));

        assertTrue(BackupManager.deleteBackup(validZip, backupDir));
        assertFalse(Files.exists(validZip));
    }

    private static void writeFile(Path path, String content) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, content);
    }
}
