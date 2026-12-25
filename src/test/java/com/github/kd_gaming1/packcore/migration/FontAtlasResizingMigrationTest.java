package com.github.kd_gaming1.packcore.migration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class FontAtlasResizingMigrationTest {

    /** Same layout as the file ImmediatelyFast 1.17.2 writes, with one value the player changed. */
    private static final String CONFIG = """
            {
              "REGULAR_INFO": "----- Regular config values below -----",
              "enhanced_batching": true,
              "font_atlas_resizing": true,
              "font_atlas_size": 1024,
              "map_atlas_generation": false,
              "experimental_sign_atlas_size": 4096
            }""";

    @TempDir
    Path dir;

    private Path write(String content) throws IOException {
        return Files.writeString(dir.resolve("immediatelyfast.json"), content);
    }

    private void assertOnlyConfigFileLeft() throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            assertEquals(List.of("immediatelyfast.json"), files.map(f -> f.getFileName().toString()).toList());
        }
    }

    @Test
    void changesOnlyTheOneValue() throws IOException {
        Path file = write(CONFIG);
        assertTrue(FontAtlasResizingMigration.disableIn(file));
        assertEquals(CONFIG.replace("\"font_atlas_resizing\": true", "\"font_atlas_resizing\": false"),
                Files.readString(file));
        assertOnlyConfigFileLeft();
    }

    @Test
    void keepsUnusualFormatting() throws IOException {
        assertEquals("{\"a\":true,\r\n\t\"font_atlas_resizing\" :false}",
                FontAtlasResizingMigration.disable("{\"a\":true,\r\n\t\"font_atlas_resizing\" :true}"));
    }

    @Test
    void leavesAnAlreadyDisabledFileAlone() throws IOException {
        String off = CONFIG.replace("\"font_atlas_resizing\": true", "\"font_atlas_resizing\": false");
        Path file = write(off);
        assertFalse(FontAtlasResizingMigration.disableIn(file));
        assertEquals(off, Files.readString(file));
    }

    @Test
    void refusesFilesItCannotEditSafely() throws IOException {
        for (String bad : List.of(
                "", "[]", "{ \"font_atlas_resizing\": true", "{ \"enhanced_batching\": true }",
                "{ \"font_atlas_resizing\": \"true\" }",
                // The first match is a nested setting with the same name, not the real one.
                "{ \"other\": { \"font_atlas_resizing\": true }, \"font_atlas_resizing\": true }")) {
            Path file = write(bad);
            assertThrows(IOException.class, () -> FontAtlasResizingMigration.disableIn(file), bad);
            assertEquals(bad, Files.readString(file));
            assertOnlyConfigFileLeft();
        }
    }

    @Test
    void failsOnAMissingFileWithoutCreatingIt() {
        Path file = dir.resolve("immediatelyfast.json");
        assertThrows(IOException.class, () -> FontAtlasResizingMigration.disableIn(file));
        assertFalse(Files.exists(file));
    }
}
