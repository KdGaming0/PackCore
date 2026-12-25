package com.github.kd_gaming1.packcore.migration;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

/**
 * Turns off ImmediatelyFast's {@code font_atlas_resizing} for updating players, matching the value the
 * modpack ships to new ones.
 *
 * <p>ImmediatelyFast has no way to save its config, and only touches the file once, before mods
 * initialize. Editing the file here is therefore safe, and takes effect on the next launch.
 */
final class FontAtlasResizingMigration {

    private static final Logger LOGGER = LoggerFactory.getLogger("packcore");
    private static final String MOD_ID = "immediatelyfast";
    private static final String KEY = "font_atlas_resizing";
    private static final Pattern ENABLED = Pattern.compile("(\"" + KEY + "\"\\s*:\\s*)true\\b");

    private FontAtlasResizingMigration() {}

    static void apply() throws IOException {
        if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
            LOGGER.info("[Migration] ImmediatelyFast not loaded, skipping font atlas resizing");
            return;
        }
        boolean changed = disableIn(FabricLoader.getInstance().getConfigDir().resolve("immediatelyfast.json"));
        LOGGER.info("[Migration] ImmediatelyFast: {} {}", KEY,
                changed ? "disabled, active from the next launch" : "already off");
    }

    /**
     * @return whether the file was changed
     * @throws IOException if the file could not be read, edited safely or written; it is then left as it was
     */
    static boolean disableIn(Path file) throws IOException {
        // Resolved so that a symlinked config stays a symlink.
        Path target = file.toRealPath();
        String original = Files.readString(target);
        String edited = disable(original);
        if (edited.equals(original)) return false;

        // Not createTempFile, whose owner-only permissions would carry over to the config.
        Path temp = target.resolveSibling(target.getFileName() + ".packcore.tmp");
        try {
            Files.writeString(temp, edited);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
        return true;
    }

    /** Changes only the value's own text, then checks that nothing else in the document changed. */
    static String disable(String json) throws IOException {
        JsonObject expected = parse(json);
        if (!expected.has(KEY)) throw new IOException("No " + KEY + " setting found");
        if (expected.get(KEY).equals(new JsonPrimitive(false))) return json;

        String edited = ENABLED.matcher(json).replaceFirst("$1false");
        expected.addProperty(KEY, false);
        if (!parse(edited).equals(expected)) throw new IOException("Could not change only " + KEY);
        return edited;
    }

    private static JsonObject parse(String json) throws IOException {
        try {
            return JsonParser.parseString(json).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw new IOException("Not a valid JSON object", e);
        }
    }
}
