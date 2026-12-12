package com.github.kd_gaming1.packcore.configpack;

import com.github.kd_gaming1.packcore.PackCore;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.List;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ConfigPackBuilder {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ConfigPackBuilder");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int BUFFER_SIZE = 64 * 1024;

    private ConfigPackBuilder() {}

    private static Path defaultOutputDir() {
        return PackCore.PACKCORE_DIR.resolve("user_configs");
    }

    public static void zipFolder(Path sourceFolder, String outputZipName, ConfigPackMeta meta) throws IOException {
        zipFolder(sourceFolder, defaultOutputDir(), outputZipName, meta);
    }

    public static void zipFolder(Path sourceFolder, Path outputDir, String outputZipName, ConfigPackMeta meta) throws IOException {
        if (!Files.isDirectory(sourceFolder)) {
            throw new IllegalArgumentException("Expected a directory: " + sourceFolder);
        }

        List<Path> files;
        try (var stream = Files.walk(sourceFolder)) {
            files = stream.filter(Files::isRegularFile).toList();
        }

        Files.createDirectories(outputDir);
        Path outputZip = outputDir.resolve(outputZipName);
        Path tempZip = outputDir.resolve(outputZipName + ".tmp");
        byte[] buffer = new byte[BUFFER_SIZE];
        int written = 0;

        try {
            try (ZipOutputStream zip = openZip(tempZip)) {
                writeMetaEntry(zip, meta);
                for (Path file : files) {
                    if (writeEntrySafe(zip, file, sourceFolder.relativize(file).toString(), buffer)) {
                        written++;
                    }
                }
            }
            moveAtomically(tempZip, outputZip);
        } catch (IOException | RuntimeException e) {
            deleteQuietly(tempZip);
            throw e;
        }

        LOGGER.info("Created zip '{}' from folder '{}' ({} file(s))", outputZip.getFileName(), sourceFolder.getFileName(), written);
    }

    public static void zipFiles(Path root, Collection<String> relativePaths, String outputZipName, ConfigPackMeta meta) throws IOException {
        zipFiles(root, relativePaths, defaultOutputDir(), outputZipName, meta);
    }

    public static void zipFiles(Path root, Collection<String> relativePaths, Path outputDir, String outputZipName, ConfigPackMeta meta) throws IOException {
        Files.createDirectories(outputDir);
        Path outputZip = outputDir.resolve(outputZipName);
        Path tempZip = outputDir.resolve(outputZipName + ".tmp");
        byte[] buffer = new byte[BUFFER_SIZE];
        int written = 0;

        try {
            try (ZipOutputStream zip = openZip(tempZip)) {
                writeMetaEntry(zip, meta);
                for (String relative : relativePaths) {
                    Path file = root.resolve(relative);
                    if (!Files.isRegularFile(file)) {
                        LOGGER.warn("Skipping '{}' — not a regular file or does not exist", relative);
                        continue;
                    }
                    if (writeEntrySafe(zip, file, relative, buffer)) {
                        written++;
                    }
                }
            }
            moveAtomically(tempZip, outputZip);
        } catch (IOException | RuntimeException e) {
            deleteQuietly(tempZip);
            throw e;
        }

        LOGGER.info("Created zip '{}' with {} file(s)", outputZip.getFileName(), written);
    }

    private static void writeMetaEntry(ZipOutputStream zip, ConfigPackMeta meta) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("version", meta.version());
        json.addProperty("targetWidth", meta.targetWidth());
        json.addProperty("targetHeight", meta.targetHeight());
        json.addProperty("guiScale", meta.guiScale());
        json.addProperty("createdDate", meta.createdDate());

        if (meta.name() != null) json.addProperty("name", meta.name());
        if (meta.description() != null) json.addProperty("description", meta.description());
        if (meta.author() != null) json.addProperty("author", meta.author());

        if (meta.mods() != null && !meta.mods().isEmpty()) {
            JsonArray modsArray = new JsonArray();
            meta.mods().forEach(modsArray::add);
            json.add("mods", modsArray);
        }

        byte[] bytes = GSON.toJson(json).getBytes(StandardCharsets.UTF_8);
        zip.putNextEntry(new ZipEntry("pack.json"));
        zip.write(bytes);
        zip.closeEntry();
    }

    private static ZipOutputStream openZip(Path zipPath) throws IOException {
        OutputStream fileOut = new BufferedOutputStream(Files.newOutputStream(zipPath), BUFFER_SIZE);
        ZipOutputStream zip = new ZipOutputStream(fileOut);
        // BEST_SPEED (level 1) is 3-4x faster on CPU than default level 6 while still compressing JSON/text ~75-85%.
        zip.setLevel(Deflater.BEST_SPEED);
        return zip;
    }

    /**
     * Opens the input file BEFORE starting the zip entry so a vanished/locked file can be
     * skipped cleanly without leaving a corrupt entry in the zip stream.
     */
    private static boolean writeEntrySafe(ZipOutputStream zip, Path file, String entryName, byte[] buffer) throws IOException {
        InputStream in;
        try {
            in = Files.newInputStream(file);
        } catch (IOException e) {
            LOGGER.warn("Skipping unreadable file '{}': {}", entryName, e.getMessage());
            return false;
        }

        try (InputStream stream = in) {
            zip.putNextEntry(new ZipEntry(entryName.replace('\\', '/')));
            int read;
            while ((read = stream.read(buffer)) != -1) {
                zip.write(buffer, 0, read);
            }
            zip.closeEntry();
            return true;
        }
    }

    private static void moveAtomically(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {}
    }
}