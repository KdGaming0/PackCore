package com.github.kd_gaming1.packcore.configpack;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ConfigPackExtractor {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ConfigPackExtractor");
    private static final String PACK_META_FILE = "pack.json";
    private static final int BUFFER_SIZE = 64 * 1024;

    private ConfigPackExtractor() {}

    public static void extractAll(Path zipPath, Path extractionRoot, OverwriteMode overwriteMode) throws IOException {
        extractFromZip(zipPath, extractionRoot, overwriteMode, null);
    }

    public static void extractSelective(Path zipPath, Path extractionRoot, OverwriteMode overwriteMode, Collection<String> targets) throws IOException {
        extractFromZip(zipPath, extractionRoot, overwriteMode, targets);
    }

    private static void extractFromZip(Path zipPath, Path extractionRoot, OverwriteMode overwriteMode, Collection<String> targetPaths) throws IOException {
        Path absoluteRoot = extractionRoot.toAbsolutePath().normalize();
        Files.createDirectories(absoluteRoot);

        Set<String> exactTargets = null;
        List<String> prefixTargets = null;
        if (targetPaths != null) {
            exactTargets = new HashSet<>(targetPaths.size() * 2);
            prefixTargets = new ArrayList<>();
            for (String raw : targetPaths) {
                if (raw == null || raw.isBlank()) continue;
                String normalized = normalizeEntryName(raw);
                exactTargets.add(normalized);
                prefixTargets.add(normalized + "/");
            }
        }

        Set<Path> createdDirs = new HashSet<>();
        createdDirs.add(absoluteRoot);
        byte[] buffer = new byte[BUFFER_SIZE];

        try (ZipFile zipFile = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();

            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String entryName = normalizeEntryName(entry.getName());

                // Never extract internal pack/backup metadata into the game directory
                if (entryName.equals(PACK_META_FILE)) {
                    continue;
                }

                if (exactTargets != null && !isTargetedEntry(entryName, exactTargets, prefixTargets)) {
                    continue;
                }

                extractEntry(zipFile, entry, entryName, absoluteRoot, overwriteMode, createdDirs, buffer);
            }
        }

        LOGGER.info("Finished extraction from '{}'", zipPath.getFileName());
    }

    private static String normalizeEntryName(String name) {
        String s = name.replace('\\', '/');
        while (s.startsWith("/")) {
            s = s.substring(1);
        }
        while (s.endsWith("/") && s.length() > 1) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    private static boolean isTargetedEntry(String entryName, Set<String> exactTargets, List<String> prefixTargets) {
        if (exactTargets.contains(entryName)) {
            return true;
        }
        for (String prefix : prefixTargets) {
            if (entryName.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static void extractEntry(
            ZipFile zipFile,
            ZipEntry entry,
            String entryName,
            Path extractionRoot,
            OverwriteMode overwriteMode,
            Set<Path> createdDirs,
            byte[] buffer
    ) throws IOException {
        Path targetPath = extractionRoot.resolve(entryName).normalize();

        // Prevent zip slip attacks
        if (!targetPath.startsWith(extractionRoot)) {
            throw new IOException("Zip slip detected: " + entry.getName());
        }

        if (entry.isDirectory()) {
            if (createdDirs.add(targetPath)) {
                Files.createDirectories(targetPath);
            }
        } else {
            Path parent = targetPath.getParent();
            if (parent != null && createdDirs.add(parent)) {
                Files.createDirectories(parent);
            }
            writeEntry(zipFile, entry, targetPath, overwriteMode, buffer);
        }
    }

    private static void writeEntry(
            ZipFile zipFile,
            ZipEntry entry,
            Path targetPath,
            OverwriteMode overwriteMode,
            byte[] buffer
    ) throws IOException {
        if (overwriteMode == OverwriteMode.SKIP_EXISTING && Files.exists(targetPath)) return;

        if (overwriteMode == OverwriteMode.FAIL_IF_EXISTS && Files.exists(targetPath)) {
            throw new FileAlreadyExistsException(targetPath.toString());
        }

        try (InputStream in = zipFile.getInputStream(entry);
             OutputStream out = Files.newOutputStream(
                     targetPath,
                     StandardOpenOption.CREATE,
                     StandardOpenOption.TRUNCATE_EXISTING,
                     StandardOpenOption.WRITE)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        }
    }

    public enum OverwriteMode {
        /** Skip extraction if the target file already exists. */
        SKIP_EXISTING,
        /** Replace the target file if it already exists. */
        REPLACE_EXISTING,
        /** Fail with FileAlreadyExistsException if the target file already exists. */
        FAIL_IF_EXISTS
    }
}